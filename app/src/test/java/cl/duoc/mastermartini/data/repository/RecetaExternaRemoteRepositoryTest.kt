package cl.duoc.mastermartini.data.repository

import cl.duoc.mastermartini.data.model.RecetaExternaDto
import cl.duoc.mastermartini.data.model.RecetasExternasRespuesta
import cl.duoc.mastermartini.data.remote.RecetaExternaApiService
import cl.duoc.mastermartini.model.RecetaExterna
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody
import retrofit2.HttpException
import retrofit2.Response

// ─────────────────────────────────────────────────────────────
// PRUEBAS DE RecetaExternaRemoteRepository (DummyJSON simulado con MockK)
// ─────────────────────────────────────────────────────────────
class RecetaExternaRemoteRepositoryTest : StringSpec({

    val dto = RecetaExternaDto(id = 1, name = "Margherita Pizza", cuisine = "Italian",
        difficulty = "Easy", prepTimeMinutes = 20, ingredients = listOf("Dough"))

    "obtenerRecetas lee la lista que viene dentro de \"recipes\"" {
        val api = mockk<RecetaExternaApiService>()
        coEvery { api.listarRecetas(any()) } returns RecetasExternasRespuesta(recipes = listOf(dto), total = 1)
        val repo = RecetaExternaRemoteRepository(api)

        runTest {
            val lista = repo.obtenerRecetas()
            lista.size shouldBe 1
            lista[0].nombre shouldBe "Margherita Pizza"
            lista[0].cocina shouldBe "Italian"
        }
    }

    "buscar con texto en blanco no llama a la búsqueda: devuelve la lista completa" {
        val api = mockk<RecetaExternaApiService>()
        coEvery { api.listarRecetas(any()) } returns RecetasExternasRespuesta(recipes = listOf(dto))
        val repo = RecetaExternaRemoteRepository(api)

        runTest {
            repo.buscarRecetas("   ").size shouldBe 1
            coVerify(exactly = 0) { api.buscarRecetas(any()) }
        }
    }

    "actualizar devuelve null si DummyJSON responde 404" {
        val api = mockk<RecetaExternaApiService>()
        coEvery { api.actualizarReceta(99, any()) } returns Response.error(404, ResponseBody.create(null, ""))
        val repo = RecetaExternaRemoteRepository(api)
        val receta = RecetaExterna(99, "Local", "Chilean", "Easy", 10, ingredientes = listOf("Pan"))

        runTest { repo.actualizarReceta(receta).shouldBeNull() }
    }

    "buscar con texto quita los espacios y consulta la búsqueda de DummyJSON" {
        val api = mockk<RecetaExternaApiService>()
        coEvery { api.buscarRecetas("pasta") } returns RecetasExternasRespuesta(recipes = listOf(dto))
        val repo = RecetaExternaRemoteRepository(api)

        runTest {
            repo.buscarRecetas("  pasta  ").map { it.nombre } shouldBe listOf("Margherita Pizza")
            coVerify(exactly = 1) { api.buscarRecetas("pasta") }
        }
    }

    "si la respuesta no trae \"recipes\", la lista queda vacía y la app no se cae" {
        val api = mockk<RecetaExternaApiService>()
        coEvery { api.listarRecetas(any()) } returns RecetasExternasRespuesta(recipes = null)
        val repo = RecetaExternaRemoteRepository(api)

        runTest { repo.obtenerRecetas() shouldBe emptyList() }
    }

    "crear completa con los datos enviados lo que la respuesta no trae" {
        val api = mockk<RecetaExternaApiService>()
        coEvery { api.crearReceta(any()) } returns RecetaExternaDto(id = 51)   // DummyJSON responde solo el id
        val repo = RecetaExternaRemoteRepository(api)
        val nueva = RecetaExterna(0, "Sopaipillas", "Chilean", "Easy", 30, ingredientes = listOf("Zapallo"))

        runTest {
            val creada = repo.crearReceta(nueva)
            creada.id shouldBe 51
            creada.nombre shouldBe "Sopaipillas"
            creada.ingredientes shouldBe listOf("Zapallo")
        }
    }

    "actualizar con respuesta correcta devuelve la receta actualizada" {
        val api = mockk<RecetaExternaApiService>()
        coEvery { api.actualizarReceta(1, any()) } returns Response.success(dto.copy(name = "Pizza Napolitana"))
        val repo = RecetaExternaRemoteRepository(api)
        val receta = RecetaExterna(1, "Margherita Pizza", "Italian", "Easy", 20, ingredientes = listOf("Dough"))

        runTest { repo.actualizarReceta(receta)?.nombre shouldBe "Pizza Napolitana" }
    }

    "actualizar sin cuerpo en la respuesta devuelve la receta enviada" {
        val api = mockk<RecetaExternaApiService>()
        coEvery { api.actualizarReceta(1, any()) } returns Response.success(null)
        val repo = RecetaExternaRemoteRepository(api)
        val receta = RecetaExterna(1, "Margherita Pizza", "Italian", "Easy", 20, ingredientes = listOf("Dough"))

        runTest { repo.actualizarReceta(receta) shouldBe receta }
    }

    "actualizar con un error 500 lanza HttpException" {
        val api = mockk<RecetaExternaApiService>()
        coEvery { api.actualizarReceta(1, any()) } returns Response.error(500, ResponseBody.create(null, ""))
        val repo = RecetaExternaRemoteRepository(api)
        val receta = RecetaExterna(1, "Margherita Pizza", "Italian", "Easy", 20, ingredientes = listOf("Dough"))

        runTest {
            shouldThrow<HttpException> { repo.actualizarReceta(receta) }.code() shouldBe 500
        }
    }

    "eliminar devuelve true si DummyJSON la elimina, false con 404 y lanza error con 500" {
        val api = mockk<RecetaExternaApiService>()
        coEvery { api.eliminarReceta(1) } returns Response.success(dto.copy(isDeleted = true))
        coEvery { api.eliminarReceta(99) } returns Response.error(404, ResponseBody.create(null, ""))
        coEvery { api.eliminarReceta(7) } returns Response.error(500, ResponseBody.create(null, ""))
        val repo = RecetaExternaRemoteRepository(api)

        runTest {
            repo.eliminarReceta(1) shouldBe true
            repo.eliminarReceta(99) shouldBe false
            shouldThrow<HttpException> { repo.eliminarReceta(7) }
        }
    }
})
