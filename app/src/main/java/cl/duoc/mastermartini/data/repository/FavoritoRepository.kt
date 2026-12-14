package cl.duoc.mastermartini.data.repository

import cl.duoc.mastermartini.data.dao.FavoritoDao
import cl.duoc.mastermartini.data.entity.FavoritoEntity
import kotlinx.coroutines.flow.Flow


// Cada operación recibe el correo de la cuenta: los favoritos son de cada usuario.
class FavoritoRepository(
    private val favoritoDao: FavoritoDao
) {

    fun obtenerPorUsuario(email: String): Flow<List<FavoritoEntity>> {
        return favoritoDao.obtenerPorUsuario(email)
    }

    suspend fun insertar(email: String, contenidoId: Int) {
        favoritoDao.insertar(FavoritoEntity(email, contenidoId))
    }

    suspend fun eliminar(email: String, contenidoId: Int) {
        favoritoDao.eliminar(FavoritoEntity(email, contenidoId))
    }
}
