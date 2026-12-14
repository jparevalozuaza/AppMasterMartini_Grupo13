package cl.duoc.mastermartini.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import cl.duoc.mastermartini.data.entity.ProgresoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProgresoDao {

    // Solo el progreso de la cuenta indicada
    @Query("SELECT * FROM progreso WHERE emailUsuario = :email")
    fun obtenerPorUsuario(email: String): Flow<List<ProgresoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(progreso: ProgresoEntity)

    @Query("DELETE FROM progreso WHERE emailUsuario = :email AND contenidoId = :contenidoId")
    suspend fun eliminar(email: String, contenidoId: Int)
}
