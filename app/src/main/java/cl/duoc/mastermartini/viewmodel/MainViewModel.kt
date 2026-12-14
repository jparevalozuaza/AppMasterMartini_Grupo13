package cl.duoc.mastermartini.viewmodel

import android.app.Application
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.mastermartini.data.database.AppDatabase
import cl.duoc.mastermartini.data.repository.FavoritoRepository
import cl.duoc.mastermartini.data.repository.PreferenciasRepository
import cl.duoc.mastermartini.navigation.NavigationEvent
import cl.duoc.mastermartini.navigation.Screen
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import cl.duoc.mastermartini.data.repository.ProgresoRepository

// ViewModel: administra el estado y las acciones de las pantallas.
// Los repositorios de favoritos y progreso (Room) y las preferencias (DataStore)
// llegan por el constructor con un valor por defecto: la app usa los reales y las
// pruebas unitarias entregan repositorios simulados. @JvmOverloads mantiene el
// constructor con solo (Application) que Android usa en viewModel().
// @OptIn: flatMapLatest todavía está marcado como experimental en Kotlin Coroutines.
@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel @JvmOverloads constructor(
    application: Application,
    // Repositorio que permite guardar y consultar favoritos con Room.
    private val favoritoRepository: FavoritoRepository =
        FavoritoRepository(AppDatabase.getDatabase(application).favoritoDao()),
    // Repositorio que guarda las lecciones completadas con Room.
    private val progresoRepository: ProgresoRepository =
        ProgresoRepository(AppDatabase.getDatabase(application).progresoDao()),
    // Preferencias (DataStore): de aquí se lee el correo de la sesión activa.
    private val preferencias: PreferenciasRepository = PreferenciasRepository(application)
) : AndroidViewModel(application) {

    private val _progreso =
        mutableStateOf<Set<Int>>(emptySet())

    val progreso: State<Set<Int>> = _progreso

    // Canal de eventos para la navegación.
    private val _navigationEvents = MutableSharedFlow<NavigationEvent>()

    val navigationEvents: SharedFlow<NavigationEvent> =
        _navigationEvents.asSharedFlow()

    // Estado de los identificadores de contenidos favoritos.
    private val _favoritos = mutableStateOf(setOf<Int>())

    val favoritos: State<Set<Int>> = _favoritos

    // Carga los favoritos y el progreso de la cuenta con sesión activa.
    // flatMapLatest: cada vez que cambia la sesión (iniciar o cerrar sesión), deja
    // de observar los datos de la cuenta anterior y empieza a observar los de la nueva.
    // Sin sesión (Invitado) se usa una lista vacía.
    init {
        viewModelScope.launch {
            preferencias.emailSesion
                .flatMapLatest { email ->
                    if (email == null) flowOf(emptyList())
                    else favoritoRepository.obtenerPorUsuario(email)
                }
                .collect { lista ->
                    _favoritos.value = lista.map { it.contenidoId }.toSet()
                }
        }

        viewModelScope.launch {
            preferencias.emailSesion
                .flatMapLatest { email ->
                    if (email == null) flowOf(emptyList())
                    else progresoRepository.obtenerPorUsuario(email)
                }
                .collect { lista ->
                    _progreso.value = lista
                        .filter { it.completado }
                        .map { it.contenidoId }
                        .toSet()
                }
        }
    }

    // Comprueba si un contenido está marcado como favorito.
    fun esFavorito(contenidoId: Int): Boolean {
        return _favoritos.value.contains(contenidoId)
    }

    // Guarda o elimina un favorito en Room, a nombre de la cuenta con sesión activa.
    // Sin sesión (Invitado) no se guarda nada: un favorito necesita un dueño.
    fun alternarFavorito(contenidoId: Int) {
        viewModelScope.launch {
            val email = preferencias.emailSesion.first() ?: return@launch

            val esFavoritoActual =
                _favoritos.value.contains(contenidoId)

            if (esFavoritoActual) {
                favoritoRepository.eliminar(email, contenidoId)
            } else {
                favoritoRepository.insertar(email, contenidoId)
            }
        }
    }

    fun estaCompletado(contenidoId: Int): Boolean {
        return _progreso.value.contains(contenidoId)
    }

    // Marca una lección como completada o pendiente para la cuenta con sesión activa.
    // Sin sesión (Invitado) no se guarda nada.
    fun alternarProgreso(contenidoId: Int) {
        viewModelScope.launch {
            val email = preferencias.emailSesion.first() ?: return@launch

            if (_progreso.value.contains(contenidoId)) {
                progresoRepository.marcarPendiente(email, contenidoId)
            } else {
                progresoRepository.marcarCompletado(email, contenidoId)
            }
        }
    }

    // Navega a una pantalla y mantiene Inicio como base del historial.
    fun navigateTo(screen: Screen) {
        viewModelScope.launch {
            _navigationEvents.emit(
                NavigationEvent.NavigateTo(
                    route = screen,
                    popUpToRoute = Screen.Home,
                    singleTop = true
                )
            )
        }
    }

    // Vuelve a la pantalla anterior.
    fun navigateBack() {
        viewModelScope.launch {
            _navigationEvents.emit(
                NavigationEvent.PopBackStack
            )
        }
    }

    // Sube un nivel en la jerarquía de navegación.
    fun navigateUp() {
        viewModelScope.launch {
            _navigationEvents.emit(
                NavigationEvent.NavigateUp
            )
        }
    }

    // Navega a una pantalla eliminando del historial la pantalla indicada.
    // Se utiliza al iniciar y cerrar sesión.
    fun navegarLimpiando(destino: Screen, limpiarHasta: Screen) {
        viewModelScope.launch {
            _navigationEvents.emit(
                NavigationEvent.NavigateTo(
                    route = destino,
                    popUpToRoute = limpiarHasta,
                    inclusive = true,
                    singleTop = true
                )
            )
        }
    }

    // Navega directamente a una ruta.
    fun navigateToRoute(route: String) {
        viewModelScope.launch {
            _navigationEvents.emit(
                NavigationEvent.NavigateToRoute(route)
            )
        }
    }
}
