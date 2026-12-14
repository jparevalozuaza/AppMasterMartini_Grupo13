package cl.duoc.mastermartini.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.mastermartini.data.database.AppDatabase
import cl.duoc.mastermartini.data.entity.UsuarioEntity
import cl.duoc.mastermartini.data.repository.PreferenciasRepository
import cl.duoc.mastermartini.data.repository.UsuarioRepository
import cl.duoc.mastermartini.model.Rol
import cl.duoc.mastermartini.ui.state.LoginUiState
import cl.duoc.mastermartini.ui.state.RegistroErrores
import cl.duoc.mastermartini.ui.state.RegistroUiState
import cl.duoc.mastermartini.utils.validarClaveLogin
import cl.duoc.mastermartini.utils.validarClaveNueva
import cl.duoc.mastermartini.utils.validarEmail
import cl.duoc.mastermartini.utils.validarIntereses
import cl.duoc.mastermartini.utils.validarNombre
import cl.duoc.mastermartini.utils.validarRut
import cl.duoc.mastermartini.utils.validarSeleccion
import cl.duoc.mastermartini.utils.validarTelefono
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// ─────────────────────────────────────────────────────────────
// AUTHVIEWMODEL: lógica de Login y Registro (guía sección 8.2)
// Flujo: evento de la UI → ViewModel → validación/repositorio → nuevo UiState
// AndroidViewModel = ViewModel que recibe "application" para crear Room y DataStore.
//
// INYECCIÓN DE DEPENDENCIAS (mismo esquema que RecetaViewModel):
// los repositorios llegan por el constructor y tienen un valor por defecto.
//   - La app usa los valores por defecto: Room y DataStore reales.
//   - Las pruebas unitarias entregan repositorios simulados (mocks de MockK).
// @JvmOverloads crea también el constructor con solo (Application),
// que es el que Android usa para fabricar el ViewModel con viewModel().
// ─────────────────────────────────────────────────────────────
class AuthViewModel @JvmOverloads constructor(
    application: Application,
    private val usuarioRepository: UsuarioRepository =
        UsuarioRepository(AppDatabase.getDatabase(application).usuarioDao()),
    private val preferencias: PreferenciasRepository = PreferenciasRepository(application)
) : AndroidViewModel(application) {

    // Estado del Login
    private val _login = MutableStateFlow(LoginUiState())
    val login: StateFlow<LoginUiState> = _login.asStateFlow()

    // Estado del Registro
    private val _registro = MutableStateFlow(RegistroUiState())
    val registro: StateFlow<RegistroUiState> = _registro.asStateFlow()

    init {
        // Asegura que existan las cuentas demo, una por rol (clave: martini123):
        // demo@martini.cl (Administrador), chef@martini.cl (Chef instructor)
        // y emprendedor@martini.cl (Emprendedor)
        viewModelScope.launch { usuarioRepository.crearCuentasDemoSiNoExisten() }
    }

    // ===================== LOGIN =====================

    fun onLoginEmailChange(valor: String) {
        _login.update { it.copy(email = valor, emailError = null, loginError = null) }
    }

    fun onLoginClaveChange(valor: String) {
        _login.update { it.copy(clave = valor, claveError = null, loginError = null) }
    }

    // onExito: lo que la pantalla quiere hacer si el login funciona (navegar a Inicio)
    fun iniciarSesion(onExito: () -> Unit) {
        val actual = _login.value
        val emailError = validarEmail(actual.email)
        val claveError = validarClaveLogin(actual.clave)

        if (emailError != null || claveError != null) {
            _login.update { it.copy(emailError = emailError, claveError = claveError) }
            return
        }

        viewModelScope.launch {
            _login.update { it.copy(cargando = true, loginError = null) }
            val usuario = usuarioRepository.validarCredenciales(actual.email, actual.clave)
            if (usuario != null) {
                preferencias.guardarSesion(usuario.email)
                // ANIMACIÓN: se muestra la barra de carga y, tras un momento, se pasa a Inicio
                _login.update { it.copy(cargando = false, ingresando = true) }
                delay(1500)
                _login.value = LoginUiState()   // limpia el formulario
                onExito()
            } else {
                _login.update {
                    it.copy(
                        cargando = false,
                        loginError = "Correo o contraseña incorrectos. Revisa los datos e inténtalo de nuevo."
                    )
                }
            }
        }
    }

    // ===================== INVITADO =====================
    // Entra sin cuenta: se borra cualquier sesión anterior para que el rol
    // calculado sea Invitado (sin sesión = Invitado) y no el de la última persona.
    fun entrarComoInvitado(onListo: () -> Unit) {
        viewModelScope.launch {
            preferencias.cerrarSesion()
            _login.value = LoginUiState()   // limpia lo que se haya escrito en el Login
            onListo()
        }
    }

    // ===================== REGISTRO =====================
    // Cada función actualiza un campo y borra el error de ese campo

    fun onNombreChange(valor: String) {
        _registro.update { it.copy(nombre = valor, errores = it.errores.copy(nombre = null)) }
    }

    fun onEmailChange(valor: String) {
        _registro.update { it.copy(email = valor, errores = it.errores.copy(email = null)) }
    }

    fun onTelefonoChange(valor: String) {
        _registro.update { it.copy(telefono = valor, errores = it.errores.copy(telefono = null)) }
    }

    fun onRutChange(valor: String) {
        _registro.update { it.copy(rut = valor, errores = it.errores.copy(rut = null)) }
    }

    fun onClaveChange(valor: String) {
        _registro.update { it.copy(clave = valor, errores = it.errores.copy(clave = null)) }
    }

    fun onTipoNegocioChange(valor: String) {
        _registro.update { it.copy(tipoNegocio = valor, errores = it.errores.copy(tipoNegocio = null)) }
    }

    fun onTamanoNegocioChange(valor: String) {
        _registro.update { it.copy(tamanoNegocio = valor, errores = it.errores.copy(tamanoNegocio = null)) }
    }

    fun onDireccionChange(valor: String) {
        _registro.update { it.copy(direccion = valor) }
    }

    // Selección múltiple: si el interés ya estaba, se quita; si no, se agrega
    fun onInteresClick(interes: String) {
        _registro.update {
            val nuevos = if (interes in it.intereses) it.intereses - interes else it.intereses + interes
            it.copy(intereses = nuevos, errores = it.errores.copy(intereses = null))
        }
    }

    fun consumirMensajeRegistro() {
        _registro.update { it.copy(mensaje = null) }
    }

    fun registrar(onExito: () -> Unit) {
        val actual = _registro.value
        val errores = RegistroErrores(
            nombre = validarNombre(actual.nombre),
            email = validarEmail(actual.email),
            telefono = validarTelefono(actual.telefono),
            rut = validarRut(actual.rut),
            clave = validarClaveNueva(actual.clave),
            tipoNegocio = validarSeleccion(actual.tipoNegocio, "el tipo de negocio"),
            tamanoNegocio = validarSeleccion(actual.tamanoNegocio, "el tamaño del negocio"),
            intereses = validarIntereses(actual.intereses)
        )

        if (errores.hayErrores()) {
            _registro.update { it.copy(errores = errores, mensaje = "Revisa los campos marcados en rojo") }
            return
        }

        viewModelScope.launch {
            _registro.update { it.copy(guardando = true) }

            if (usuarioRepository.existeEmail(actual.email)) {
                _registro.update {
                    it.copy(guardando = false, errores = it.errores.copy(email = "Este correo ya está registrado"))
                }
                return@launch
            }

            val nuevoUsuario = UsuarioEntity(
                nombre = actual.nombre.trim(),
                email = actual.email.trim().lowercase(),
                telefono = actual.telefono.trim(),
                rut = actual.rut.trim(),
                tipoNegocio = actual.tipoNegocio,
                tamanoNegocio = actual.tamanoNegocio,
                direccion = actual.direccion.trim(),
                intereses = actual.intereses.joinToString(","),
                claveHash = UsuarioRepository.hashClave(actual.clave),
                rol = Rol.Emprendedor.codigo   // nadie puede registrarse como administrador
            )
            usuarioRepository.registrar(nuevoUsuario)
            preferencias.guardarSesion(nuevoUsuario.email)
            _registro.value = RegistroUiState()   // limpia el formulario
            onExito()
        }
    }

    fun recuperarContrasena(
        email: String,
        nuevaClave: String,
        onResultado: (String) -> Unit
    ) {
        val emailError = validarEmail(email)

        if (emailError != null) {
            onResultado(emailError)
            return
        }

        val claveError = validarClaveNueva(nuevaClave)

        if (claveError != null) {
            onResultado(claveError)
            return
        }

        viewModelScope.launch {
            val actualizado =
                usuarioRepository.actualizarClave(
                    email.trim(),
                    nuevaClave
                )

            if (actualizado) {
                onResultado("Contraseña actualizada correctamente")
            } else {
                onResultado("No existe una cuenta asociada a ese correo")
            }
        }
    }
}
