package cl.duoc.mastermartini.model

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

// ─────────────────────────────────────────────────────────────
// PRUEBAS DE LOS ROLES (clase sellada Rol)
// Se comprueba la tabla de permisos: cada rol hereda de Rol y
// sobrescribe solo lo que cambia (polimorfismo).
// ─────────────────────────────────────────────────────────────
class RolTest : StringSpec({

    "el Administrador puede crear, editar y eliminar recetas" {
        Rol.Administrador.puedeCrearRecetas shouldBe true
        Rol.Administrador.puedeEditarRecetas shouldBe true
        Rol.Administrador.puedeEliminarRecetas shouldBe true
        Rol.Administrador.puedeGuardarAvance shouldBe true
    }

    "el Chef instructor crea y edita, pero no elimina" {
        Rol.ChefInstructor.puedeCrearRecetas shouldBe true
        Rol.ChefInstructor.puedeEditarRecetas shouldBe true
        Rol.ChefInstructor.puedeEliminarRecetas shouldBe false
        Rol.ChefInstructor.puedeGuardarAvance shouldBe true
    }

    "el Emprendedor solo consulta recetas, pero guarda su avance" {
        Rol.Emprendedor.puedeCrearRecetas shouldBe false
        Rol.Emprendedor.puedeEditarRecetas shouldBe false
        Rol.Emprendedor.puedeEliminarRecetas shouldBe false
        Rol.Emprendedor.puedeGuardarAvance shouldBe true
    }

    "el Invitado no tiene ningún privilegio y no guarda avance" {
        Rol.Invitado.puedeCrearRecetas shouldBe false
        Rol.Invitado.puedeEditarRecetas shouldBe false
        Rol.Invitado.puedeEliminarRecetas shouldBe false
        Rol.Invitado.puedeGuardarAvance shouldBe false
    }

    "cada rol tiene su código, su nombre y su propia descripción" {
        Rol.Administrador.codigo shouldBe "ADMINISTRADOR"
        Rol.ChefInstructor.nombre shouldBe "Chef instructor"
        Rol.Emprendedor.descripcion shouldBe "Consulta recetas y guarda favoritos y progreso."
        Rol.Invitado.descripcion shouldBe "Solo consulta. Crea una cuenta para guardar tu avance."
    }

    "desdeCodigo convierte el texto guardado en Room en su rol" {
        Rol.desdeCodigo("ADMINISTRADOR") shouldBe Rol.Administrador
        Rol.desdeCodigo("CHEF_INSTRUCTOR") shouldBe Rol.ChefInstructor
        Rol.desdeCodigo("EMPRENDEDOR") shouldBe Rol.Emprendedor
        Rol.desdeCodigo("INVITADO") shouldBe Rol.Invitado
    }

    "un código desconocido o vacío se trata como Emprendedor (sin privilegios extra)" {
        Rol.desdeCodigo("SUPERUSUARIO") shouldBe Rol.Emprendedor
        Rol.desdeCodigo(null) shouldBe Rol.Emprendedor
    }
})
