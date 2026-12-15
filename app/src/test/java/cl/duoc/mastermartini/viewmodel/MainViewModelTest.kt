package cl.duoc.mastermartini.viewmodel

import android.app.Application
import cl.duoc.mastermartini.data.entity.FavoritoEntity
import cl.duoc.mastermartini.data.entity.ProgresoEntity
import cl.duoc.mastermartini.data.repository.FavoritoRepository
import cl.duoc.mastermartini.data.repository.PreferenciasRepository
import cl.duoc.mastermartini.data.repository.ProgresoRepository
import cl.duoc.mastermartini.navigation.NavigationEvent
import cl.duoc.mastermartini.navigation.Screen
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

// ─────────────────────────────────────────────────────────────
// PRUEBAS DE MainViewModel: favoritos, progreso y navegación (Kotest + MockK)
// Los repositorios de Room y DataStore se reemplazan por mocks.
// La sesión se simula con un MutableStateFlow: cambiar su valor equivale
// a iniciar sesión con otra cuenta o a cerrarla (null = Invitado).
// ─────────────────────────────────────────────────────────────
@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest : StringSpec({

    beforeTest { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    afterTest { Dispatchers.resetMain() }

    val demo = "demo@martini.cl"
    val chef = "chef@martini.cl"

    // Room simulado:
    //   demo → favorito el contenido 1; lección 5 completada y 6 pendiente
    //   chef → favorito el contenido 3; lección 8 completada
    fun crearViewModel(
        sesion: MutableStateFlow<String?> = MutableStateFlow(demo),
        favoritos: FavoritoRepository = mockk(relaxed = true),
        progreso: ProgresoRepository = mockk(relaxed = true)
    ): MainViewModel {
        every { favoritos.obtenerPorUsuario(demo) } returns flowOf(listOf(FavoritoEntity(demo, 1)))
        every { favoritos.obtenerPorUsuario(chef) } returns flowOf(listOf(FavoritoEntity(chef, 3)))
        every { progreso.obtenerPorUsuario(demo) } returns flowOf(
            listOf(ProgresoEntity(demo, 5, completado = true), ProgresoEntity(demo, 6, completado = false))
        )
        every { progreso.obtenerPorUsuario(chef) } returns flowOf(listOf(ProgresoEntity(chef, 8, completado = true)))

        val preferencias = mockk<PreferenciasRepository>(relaxed = true)
        every { preferencias.emailSesion } returns sesion

        return MainViewModel(mockk<Application>(relaxed = true), favoritos, progreso, preferencias)
    }

    "al crearse lee los favoritos y el progreso de la cuenta con sesión" {
        val vm = crearViewModel()

        vm.esFavorito(1) shouldBe true
        vm.esFavorito(3) shouldBe false       // es del chef, no de demo
        vm.estaCompletado(5) shouldBe true
        vm.estaCompletado(6) shouldBe false   // solo cuentan los completados
    }

    "al cambiar de cuenta se muestran los favoritos y el progreso de la nueva" {
        val sesion = MutableStateFlow<String?>(demo)
        val vm = crearViewModel(sesion)

        sesion.value = chef   // demo cierra sesión y entra el chef

        vm.favoritos.value shouldBe setOf(3)
        vm.progreso.value shouldBe setOf(8)
    }

    "sin sesión (Invitado) las listas quedan vacías" {
        val vm = crearViewModel(MutableStateFlow(null))

        vm.favoritos.value shouldBe emptySet()
        vm.progreso.value shouldBe emptySet()
    }

    "alternarFavorito quita un favorito existente y agrega uno nuevo a nombre de la cuenta" {
        val favoritos = mockk<FavoritoRepository>(relaxed = true)
        val vm = crearViewModel(favoritos = favoritos)

        vm.alternarFavorito(1)   // ya era favorito → se elimina
        vm.alternarFavorito(2)   // no lo era → se agrega

        coVerify(exactly = 1) { favoritos.eliminar(demo, 1) }
        coVerify(exactly = 1) { favoritos.insertar(demo, 2) }
    }

    "alternarProgreso deja pendiente lo completado y completa lo pendiente a nombre de la cuenta" {
        val progreso = mockk<ProgresoRepository>(relaxed = true)
        val vm = crearViewModel(progreso = progreso)

        vm.alternarProgreso(5)   // estaba completado
        vm.alternarProgreso(7)   // no estaba completado

        coVerify(exactly = 1) { progreso.marcarPendiente(demo, 5) }
        coVerify(exactly = 1) { progreso.marcarCompletado(demo, 7) }
    }

    "sin sesión (Invitado) no se guarda ningún favorito ni progreso" {
        val favoritos = mockk<FavoritoRepository>(relaxed = true)
        val progreso = mockk<ProgresoRepository>(relaxed = true)
        val vm = crearViewModel(MutableStateFlow(null), favoritos, progreso)

        vm.alternarFavorito(2)
        vm.alternarProgreso(7)

        coVerify(exactly = 0) { favoritos.insertar(any(), any()) }
        coVerify(exactly = 0) { progreso.marcarCompletado(any(), any()) }
    }

    "navigateTo, navigateBack y navigateUp emiten sus eventos de navegación" {
        val vm = crearViewModel()

        runTest {
            // Un "oyente" que guarda cada evento que emite el ViewModel
            val eventos = mutableListOf<NavigationEvent>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.navigationEvents.toList(eventos) }

            vm.navigateTo(Screen.Cursos)
            vm.navigateBack()
            vm.navigateUp()

            eventos shouldBe listOf(
                NavigationEvent.NavigateTo(route = Screen.Cursos, popUpToRoute = Screen.Home, singleTop = true),
                NavigationEvent.PopBackStack,
                NavigationEvent.NavigateUp
            )
        }
    }

    "navegarLimpiando borra el historial (cerrar sesión) y navigateToRoute usa la ruta escrita" {
        val vm = crearViewModel()

        runTest {
            val eventos = mutableListOf<NavigationEvent>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.navigationEvents.toList(eventos) }

            vm.navegarLimpiando(destino = Screen.Login, limpiarHasta = Screen.Home)
            vm.navigateToRoute("detalle/3")

            eventos shouldBe listOf(
                NavigationEvent.NavigateTo(
                    route = Screen.Login, popUpToRoute = Screen.Home, inclusive = true, singleTop = true
                ),
                NavigationEvent.NavigateToRoute("detalle/3")
            )
        }
    }
})
