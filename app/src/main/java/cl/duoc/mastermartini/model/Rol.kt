package cl.duoc.mastermartini.model

// ─────────────────────────────────────────────────────────────
// ROLES DE USUARIO (4 roles con privilegios diferenciados)
//
// POO aplicada:
//   - HERENCIA: los 4 roles heredan de la clase sellada Rol.
//   - POLIMORFISMO: cada rol sobrescribe (override) sus permisos y su
//     descripción. Las pantallas solo preguntan, por ejemplo,
//     rol.puedeEliminarRecetas, sin saber de qué rol se trata.
//
// "sealed" = lista CERRADA: no existen más roles que estos 4.
// Para agregar un rol nuevo basta con una subclase más, sin tocar las pantallas.
//
// Permisos:
//                          Crear  Editar  Eliminar  Favoritos y progreso
//   Administrador           Sí     Sí      Sí        Sí
//   Chef instructor         Sí     Sí      No        Sí
//   Emprendedor             No     No      No        Sí
//   Invitado (sin cuenta)   No     No      No        No
// ─────────────────────────────────────────────────────────────
sealed class Rol(
    val codigo: String,     // valor que se guarda en la columna "rol" de Room
    val nombre: String      // texto que ve el usuario
) {

    // Por defecto un rol NO tiene privilegios de edición: cada subclase activa los suyos
    open val puedeCrearRecetas: Boolean = false
    open val puedeEditarRecetas: Boolean = false
    open val puedeEliminarRecetas: Boolean = false

    // Guardar favoritos y marcar lecciones completadas (requiere cuenta)
    open val puedeGuardarAvance: Boolean = true

    // Cada rol explica qué puede hacer (abstract: todas las subclases deben definirla)
    abstract val descripcion: String

    data object Administrador : Rol("ADMINISTRADOR", "Administrador") {
        override val puedeCrearRecetas = true
        override val puedeEditarRecetas = true
        override val puedeEliminarRecetas = true
        override val descripcion = "Crea, edita y elimina recetas."
    }

    data object ChefInstructor : Rol("CHEF_INSTRUCTOR", "Chef instructor") {
        override val puedeCrearRecetas = true
        override val puedeEditarRecetas = true
        override val descripcion = "Crea y edita recetas."
    }

    data object Emprendedor : Rol("EMPRENDEDOR", "Emprendedor") {
        override val descripcion = "Consulta recetas y guarda favoritos y progreso."
    }

    data object Invitado : Rol("INVITADO", "Invitado") {
        override val puedeGuardarAvance = false
        override val descripcion = "Solo consulta. Crea una cuenta para guardar tu avance."
    }

    companion object {
        // Convierte el código guardado en Room en su rol.
        // Un código desconocido se trata como Emprendedor (cuenta sin privilegios extra).
        fun desdeCodigo(codigo: String?): Rol = when (codigo) {
            Administrador.codigo -> Administrador
            ChefInstructor.codigo -> ChefInstructor
            Invitado.codigo -> Invitado
            else -> Emprendedor
        }
    }
}
