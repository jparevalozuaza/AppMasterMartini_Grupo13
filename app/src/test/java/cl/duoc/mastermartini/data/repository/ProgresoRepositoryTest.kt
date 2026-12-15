package cl.duoc.mastermartini.data.repository

import cl.duoc.mastermartini.data.dao.ProgresoDao
import cl.duoc.mastermartini.data.entity.ProgresoEntity
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest

// ─────────────────────────────────────────────────────────────
// PRUEBAS DEL REPOSITORIO DE PROGRESO (DAO de Room simulado)
// Cada lección completada pertenece a una cuenta: todas las operaciones llevan el correo.
// ─────────────────────────────────────────────────────────────
class ProgresoRepositoryTest : StringSpec({

    "obtenerPorUsuario entrega solo el progreso de esa cuenta" {
        val dao = mockk<ProgresoDao>()
        val progreso = listOf(ProgresoEntity("demo@martini.cl", 5, completado = true))
        every { dao.obtenerPorUsuario("demo@martini.cl") } returns flowOf(progreso)

        runTest {
            ProgresoRepository(dao).obtenerPorUsuario("demo@martini.cl").first() shouldBe progreso
        }
    }

    "marcarCompletado guarda la lección como completada para esa cuenta" {
        val dao = mockk<ProgresoDao>(relaxed = true)

        runTest { ProgresoRepository(dao).marcarCompletado("demo@martini.cl", 5) }

        coVerify(exactly = 1) {
            dao.guardar(ProgresoEntity(emailUsuario = "demo@martini.cl", contenidoId = 5, completado = true))
        }
    }

    "marcarPendiente borra el registro de esa lección solo para esa cuenta" {
        val dao = mockk<ProgresoDao>(relaxed = true)

        runTest { ProgresoRepository(dao).marcarPendiente("demo@martini.cl", 5) }

        coVerify(exactly = 1) { dao.eliminar("demo@martini.cl", 5) }
    }
})
