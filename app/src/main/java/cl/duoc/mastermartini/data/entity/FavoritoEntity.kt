package cl.duoc.mastermartini.data.entity

import androidx.room.Entity

// Cada fila dice QUÉ contenido es favorito y DE QUIÉN (correo de la cuenta).
// La clave primaria es la pareja (emailUsuario, contenidoId): una misma cuenta
// no repite un favorito, pero dos cuentas sí pueden marcar el mismo contenido.
@Entity(
    tableName = "favoritos",
    primaryKeys = ["emailUsuario", "contenidoId"]
)
data class FavoritoEntity(
    val emailUsuario: String,
    val contenidoId: Int
)
