package cl.duoc.mastermartini.data.repository

import cl.duoc.mastermartini.data.dao.ProgresoDao
import cl.duoc.mastermartini.data.entity.ProgresoEntity
import kotlinx.coroutines.flow.Flow

// Cada operación recibe el correo de la cuenta: el progreso es de cada usuario.
class ProgresoRepository(
    private val progresoDao: ProgresoDao
) {

    fun obtenerPorUsuario(email: String): Flow<List<ProgresoEntity>> {
        return progresoDao.obtenerPorUsuario(email)
    }

    suspend fun marcarCompletado(email: String, contenidoId: Int) {
        progresoDao.guardar(
            ProgresoEntity(
                emailUsuario = email,
                contenidoId = contenidoId,
                completado = true
            )
        )
    }

    suspend fun marcarPendiente(email: String, contenidoId: Int) {
        progresoDao.eliminar(email, contenidoId)
    }
}
