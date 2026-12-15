package cl.duoc.mastermartini.data.repository

import cl.duoc.mastermartini.model.Receta
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import java.io.IOException

// ─────────────────────────────────────────────────────────────
// PRUEBAS DEL REPOSITORIO SIMULADO (datos en memoria del Bloque 2)
// demoraMs = 0: no se espera la pausa que imita la red.
// ─────────────────────────────────────────────────────────────
class RecetaFakeRepositoryTest : StringSpec({

    val nueva = Receta(0, "Kuchen", "Kuchen de nuez", "Pastelería", 60, "Nueces", "Hornear")

    "parte con las 5 recetas simuladas" {
        val repo = RecetaFakeRepository(demoraMs = 0)
        runTest { repo.obtenerRecetas().size shouldBe 5 }
    }

    "crear asigna el siguiente id, como lo haría MySQL" {
        val repo = RecetaFakeRepository(demoraMs = 0)
        runTest {
            repo.crearReceta(nueva).id shouldBe 6
            repo.obtenerRecetas().size shouldBe 6
        }
    }

    "con simularError todas las operaciones fallan como si no hubiera conexión" {
        val repo = RecetaFakeRepository(demoraMs = 0).apply { simularError = true }
        runTest {
            shouldThrow<IOException> { repo.obtenerRecetas() }
        }
    }

    "obtenerReceta encuentra una receta por su id y devuelve null si no existe" {
        val repo = RecetaFakeRepository(demoraMs = 0)
        runTest {
            repo.obtenerReceta(1)?.id shouldBe 1
            repo.obtenerReceta(99).shouldBeNull()
        }
    }

    "actualizar reemplaza una receta existente y devuelve null si no existe" {
        val repo = RecetaFakeRepository(demoraMs = 0)
        runTest {
            val editada = nueva.copy(id = 1, titulo = "Kuchen editado")
            repo.actualizarReceta(editada) shouldBe editada
            repo.obtenerReceta(1)?.titulo shouldBe "Kuchen editado"
            repo.actualizarReceta(nueva.copy(id = 99)).shouldBeNull()
        }
    }

    "eliminar devuelve true si la receta existía y false si no" {
        val repo = RecetaFakeRepository(demoraMs = 0)
        runTest {
            repo.eliminarReceta(1) shouldBe true
            repo.eliminarReceta(1) shouldBe false   // ya no está
            repo.obtenerRecetas().size shouldBe 4
        }
    }

    "con la lista vacía, la primera receta creada recibe el id 1" {
        val repo = RecetaFakeRepository(recetasIniciales = emptyList(), demoraMs = 0)
        runTest { repo.crearReceta(nueva).id shouldBe 1 }
    }
})
