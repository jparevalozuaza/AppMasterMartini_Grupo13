package cl.duoc.mastermartini.data.repository

import cl.duoc.mastermartini.data.dao.UsuarioDao
import cl.duoc.mastermartini.data.entity.UsuarioEntity
import cl.duoc.mastermartini.model.Rol
import java.security.MessageDigest

// ─────────────────────────────────────────────────────────────
// REPOSITORIO DE USUARIOS
// Es el único lugar que conversa con UsuarioDao (Room).
// Los ViewModels piden datos aquí; nunca tocan Room directamente.
// ─────────────────────────────────────────────────────────────
class UsuarioRepository(
    private val usuarioDao: UsuarioDao
) {

    // Los correos se guardan y buscan siempre en minúsculas y sin espacios
    suspend fun buscarPorEmail(email: String): UsuarioEntity? =
        usuarioDao.buscarPorEmail(email.trim().lowercase())

    suspend fun existeEmail(email: String): Boolean =
        buscarPorEmail(email) != null

    suspend fun registrar(usuario: UsuarioEntity) {
        usuarioDao.insertar(usuario)
    }

    suspend fun actualizar(usuario: UsuarioEntity) {
        usuarioDao.actualizar(usuario)
    }

    // Devuelve el usuario si el correo existe y la contraseña coincide; si no, null
    suspend fun validarCredenciales(email: String, clave: String): UsuarioEntity? {
        val usuario = buscarPorEmail(email) ?: return null
        return if (usuario.claveHash == hashClave(clave)) usuario else null
    }

    // Rol de quien tiene la sesión iniciada.
    // Sin sesión (o si la cuenta ya no existe) se trata como Invitado: sin privilegios.
    suspend fun obtenerRol(email: String?): Rol {
        if (email == null) return Rol.Invitado
        val usuario = buscarPorEmail(email) ?: return Rol.Invitado
        return Rol.desdeCodigo(usuario.rol)
    }

    // Crea las cuentas de demostración la primera vez que se abre la app:
    // una por cada rol que necesita cuenta (el Invitado no tiene cuenta).
    // Si una cuenta ya existe, no se toca.
    suspend fun crearCuentasDemoSiNoExisten() {
        cuentasDemo().forEach { cuenta ->
            if (buscarPorEmail(cuenta.email) == null) {
                usuarioDao.insertar(cuenta)
            }
        }
    }

    // Datos ficticios para la demostración académica (todas con la clave CLAVE_DEMO)
    private fun cuentasDemo(): List<UsuarioEntity> = listOf(
        UsuarioEntity(
            nombre = "Camila Soto",
            email = EMAIL_DEMO,
            telefono = "+56 9 5555 1234",
            rut = "12.345.678-5",
            tipoNegocio = "Pastelería",
            tamanoNegocio = "Pequeño",
            direccion = "Av. Ejemplo 123, Santiago",
            intereses = "Panadería,Pastelería",
            claveHash = hashClave(CLAVE_DEMO),
            rol = Rol.Administrador.codigo
        ),
        UsuarioEntity(
            nombre = "Matías Rojas",
            email = EMAIL_CHEF,
            telefono = "+56 9 6666 2345",
            rut = "13.579.246-2",
            tipoNegocio = "Chocolatería",
            tamanoNegocio = "Mediano",
            direccion = "Av. Providencia 456, Santiago",
            intereses = "Chocolatería,Pastelería",
            claveHash = hashClave(CLAVE_DEMO),
            rol = Rol.ChefInstructor.codigo
        ),
        UsuarioEntity(
            nombre = "Valentina Muñoz",
            email = EMAIL_EMPRENDEDOR,
            telefono = "+56 9 7777 3456",
            rut = "17.654.321-3",
            tipoNegocio = "Panadería",
            tamanoNegocio = "Pequeño",
            direccion = "Calle Los Aromos 789, Valparaíso",
            intereses = "Panadería,Galletas",
            claveHash = hashClave(CLAVE_DEMO),
            rol = Rol.Emprendedor.codigo
        )
    )

    companion object {
        // Datos ficticios para la demostración académica
        const val EMAIL_DEMO = "demo@martini.cl"                // Administrador
        const val EMAIL_CHEF = "chef@martini.cl"                // Chef instructor
        const val EMAIL_EMPRENDEDOR = "emprendedor@martini.cl"  // Emprendedor
        const val CLAVE_DEMO = "martini123"                     // misma clave para las 3 cuentas

        // SEGURIDAD: se guarda un "hash" SHA-256 de la contraseña, no la contraseña.
        // Un hash es una huella irreversible: sirve para comparar, pero no para leer la clave.
        fun hashClave(clave: String): String {
            val bytes = MessageDigest.getInstance("SHA-256").digest(clave.toByteArray())
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }

    suspend fun actualizarClave(email: String, nuevaClave: String): Boolean {
        val usuario = buscarPorEmail(email) ?: return false

        actualizar(
            usuario.copy(
                claveHash = hashClave(nuevaClave)
            )
        )

        return true
    }

}
