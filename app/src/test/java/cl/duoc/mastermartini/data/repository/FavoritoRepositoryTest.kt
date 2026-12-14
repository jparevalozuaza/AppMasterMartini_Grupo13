package cl.duoc.mastermartini.data.repository

import cl.duoc.mastermartini.data.dao.FavoritoDao
import cl.duoc.mastermartini.data.entity.FavoritoEntity
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest

// ─────────────────────────────────────────────────────────────
// PRUEBAS DEL REPOSITORIO DE FAVORITOS (DAO de Room simulado)
// Cada favorito pertenece a una cuenta: todas las operaciones llevan el correo.
// ─────────────────────────────────────────────────────────────
class FavoritoRepositoryTest : StringSpec({

    "obtenerPorUsuario entrega solo los favoritos de esa cuenta" {
        val dao = mockk<FavoritoDao>()
        every { dao.obtenerPorUsuario("demo@martini.cl") } returns flowOf(
            listOf(FavoritoEntity("demo@martini.cl", 1), FavoritoEntity("demo@martini.cl", 4))
        )

        runTest {
            FavoritoRepository(dao).obtenerPorUsuario("demo@martini.cl").first()
                .map { it.contenidoId } shouldBe listOf(1, 4)
        }
    }

    "insertar y eliminar guardan el correo de la cuenta junto al contenido" {
        val dao = mockk<FavoritoDao>(relaxed = true)
        val repo = FavoritoRepository(dao)

        runTest {
            repo.insertar("chef@martini.cl", 4)
            repo.eliminar("chef@martini.cl", 4)
        }

        coVerify(exactly = 1) { dao.insertar(FavoritoEntity("chef@martini.cl", 4)) }
        coVerify(exactly = 1) { dao.eliminar(FavoritoEntity("chef@martini.cl", 4)) }
    }
})
