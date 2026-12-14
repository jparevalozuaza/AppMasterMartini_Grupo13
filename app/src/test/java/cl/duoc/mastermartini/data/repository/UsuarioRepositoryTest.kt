package cl.duoc.mastermartini.data.repository

import cl.duoc.mastermartini.data.dao.UsuarioDao
import cl.duoc.mastermartini.data.entity.UsuarioEntity
import cl.duoc.mastermartini.model.Rol
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest

// ─────────────────────────────────────────────────────────────
// PRUEBAS DEL REPOSITORIO DE USUARIOS
// El DAO de Room se reemplaza por un mock: se prueba solo la lógica
// del repositorio (correo normalizado, contraseña con hash, cuentas demo,
// roles y recuperación de contraseña).
// ─────────────────────────────────────────────────────────────
class UsuarioRepositoryTest : StringSpec({

    val camila = UsuarioEntity(
        id = 1, nombre = "Camila Soto", email = "demo@martini.cl", telefono = "+56 9 5555 1234",
        rut = "12.345.678-5", tipoNegocio = "Pastelería", tamanoNegocio = "Pequeño",
        direccion = "Av. Ejemplo 123, Santiago", intereses = "Panadería,Pastelería",
        claveHash = UsuarioRepository.hashClave("martini123"),
        rol = Rol.Administrador.codigo
    )

    "busca el correo siempre en minúsculas y sin espacios" {
        val dao = mockk<UsuarioDao>()
        coEvery { dao.buscarPorEmail("demo@martini.cl") } returns camila
        val repo = UsuarioRepository(dao)

        runTest {
            repo.buscarPorEmail("  Demo@Martini.CL ") shouldBe camila
            repo.existeEmail("demo@martini.cl") shouldBe true
        }
    }

    "validarCredenciales devuelve al usuario solo si la contraseña coincide" {
        val dao = mockk<UsuarioDao>()
        coEvery { dao.buscarPorEmail("demo@martini.cl") } returns camila
        coEvery { dao.buscarPorEmail("nadie@martini.cl") } returns null
        val repo = UsuarioRepository(dao)

        runTest {
            repo.validarCredenciales("demo@martini.cl", "martini123") shouldBe camila
            repo.validarCredenciales("demo@martini.cl", "otraClave").shouldBeNull()
            repo.validarCredenciales("nadie@martini.cl", "martini123").shouldBeNull()
        }
    }

    "el hash no guarda la contraseña en texto plano y siempre da la misma huella" {
        val huella = UsuarioRepository.hashClave("martini123")

        huella shouldNotBe "martini123"
        huella.length shouldBe 64                                  // SHA-256 = 64 caracteres hexadecimales
        UsuarioRepository.hashClave("martini123") shouldBe huella  // misma clave → misma huella
        UsuarioRepository.hashClave("martini124") shouldNotBe huella
    }

    "la primera vez se crea una cuenta demo por cada rol con cuenta" {
        val dao = mockk<UsuarioDao>()
        coEvery { dao.buscarPorEmail(any()) } returns null   // base de datos vacía
        coEvery { dao.insertar(any()) } returns 1L

        runTest { UsuarioRepository(dao).crearCuentasDemoSiNoExisten() }

        coVerify(exactly = 1) {
            dao.insertar(match { it.email == UsuarioRepository.EMAIL_DEMO && it.rol == Rol.Administrador.codigo })
        }
        coVerify(exactly = 1) {
            dao.insertar(match { it.email == UsuarioRepository.EMAIL_CHEF && it.rol == Rol.ChefInstructor.codigo })
        }
        coVerify(exactly = 1) {
            dao.insertar(match { it.email == UsuarioRepository.EMAIL_EMPRENDEDOR && it.rol == Rol.Emprendedor.codigo })
        }
        // Las tres cuentas usan la clave demo, guardada como hash
        coVerify(exactly = 3) {
            dao.insertar(match { it.claveHash == UsuarioRepository.hashClave(UsuarioRepository.CLAVE_DEMO) })
        }
    }

    "solo se crean las cuentas demo que faltan: las existentes no se tocan" {
        val dao = mockk<UsuarioDao>()
        coEvery { dao.buscarPorEmail(any()) } returns null
        coEvery { dao.buscarPorEmail(UsuarioRepository.EMAIL_DEMO) } returns camila   // demo ya existe
        coEvery { dao.insertar(any()) } returns 1L

        runTest { UsuarioRepository(dao).crearCuentasDemoSiNoExisten() }

        coVerify(exactly = 0) { dao.insertar(match { it.email == UsuarioRepository.EMAIL_DEMO }) }
        coVerify(exactly = 2) { dao.insertar(any()) }   // chef y emprendedor
    }

    "obtenerRol lee el rol guardado en Room para la cuenta de la sesión" {
        val dao = mockk<UsuarioDao>()
        coEvery { dao.buscarPorEmail("demo@martini.cl") } returns camila
        coEvery { dao.buscarPorEmail("chef@martini.cl") } returns
            camila.copy(email = "chef@martini.cl", rol = Rol.ChefInstructor.codigo)
        val repo = UsuarioRepository(dao)

        runTest {
            repo.obtenerRol("demo@martini.cl") shouldBe Rol.Administrador
            repo.obtenerRol("chef@martini.cl") shouldBe Rol.ChefInstructor
        }
    }

    "sin sesión o con una cuenta que ya no existe, el rol es Invitado" {
        val dao = mockk<UsuarioDao>()
        coEvery { dao.buscarPorEmail(any()) } returns null
        val repo = UsuarioRepository(dao)

        runTest {
            repo.obtenerRol(null) shouldBe Rol.Invitado
            repo.obtenerRol("borrada@martini.cl") shouldBe Rol.Invitado
        }
        coVerify(exactly = 1) { dao.buscarPorEmail(any()) }   // con null ni siquiera consulta Room
    }

    "actualizarClave guarda la nueva clave como hash si la cuenta existe" {
        val dao = mockk<UsuarioDao>(relaxed = true)
        coEvery { dao.buscarPorEmail("demo@martini.cl") } returns camila
        val repo = UsuarioRepository(dao)

        runTest { repo.actualizarClave("demo@martini.cl", "claveNueva1") shouldBe true }

        coVerify(exactly = 1) {
            dao.actualizar(match {
                it.email == "demo@martini.cl" && it.claveHash == UsuarioRepository.hashClave("claveNueva1")
            })
        }
    }

    "actualizarClave devuelve false y no guarda nada si la cuenta no existe" {
        val dao = mockk<UsuarioDao>(relaxed = true)
        coEvery { dao.buscarPorEmail(any()) } returns null
        val repo = UsuarioRepository(dao)

        runTest { repo.actualizarClave("nadie@martini.cl", "claveNueva1") shouldBe false }

        coVerify(exactly = 0) { dao.actualizar(any()) }
    }

    "registrar y actualizar envían el usuario al DAO de Room" {
        val dao = mockk<UsuarioDao>(relaxed = true)
        val repo = UsuarioRepository(dao)

        runTest {
            repo.registrar(camila)
            repo.actualizar(camila)
        }

        coVerify(exactly = 1) { dao.insertar(camila) }
        coVerify(exactly = 1) { dao.actualizar(camila) }
    }
})
