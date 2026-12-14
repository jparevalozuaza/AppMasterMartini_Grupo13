package cl.duoc.mastermartini.data.entity

import androidx.room.Entity

// Cada fila guarda una lección completada por una cuenta.
// La clave primaria es la pareja (emailUsuario, contenidoId): así cada cuenta
// tiene su propio progreso.
@Entity(
    tableName = "progreso",
    primaryKeys = ["emailUsuario", "contenidoId"]
)
data class ProgresoEntity(
    val emailUsuario: String,
    val contenidoId: Int,
    val completado: Boolean = false
)
