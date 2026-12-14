package cl.duoc.mastermartini.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.mastermartini.model.Leccion
import cl.duoc.mastermartini.model.Rol
import cl.duoc.mastermartini.navigation.Screen
import cl.duoc.mastermartini.ui.components.AvisoInvitado
import cl.duoc.mastermartini.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeccionScreen(
    leccion: Leccion,
    viewModel: MainViewModel,
    rol: Rol,                       // el Invitado no puede marcar lecciones como completadas
    onVolver: () -> Unit
) {
    val completada = viewModel.progreso.value.contains(leccion.id)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Lección") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver al curso"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = leccion.titulo,
                style = MaterialTheme.typography.headlineSmall
            )

            Text(
                text = leccion.descripcion,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = "Contenido de la lección",
                style = MaterialTheme.typography.titleLarge
            )

            Text(
                text = leccion.contenido,
                style = MaterialTheme.typography.bodyLarge
            )

            // Marcar el progreso requiere cuenta: el Invitado ve un aviso para ingresar
            if (!rol.puedeGuardarAvance) {
                AvisoInvitado(
                    onIngresar = { viewModel.navegarLimpiando(Screen.Login, Screen.Home) }
                )
            } else {
                Text(
                    text = if (completada) {
                        "Has completado esta lección."
                    } else {
                        "Aún tienes esta lección pendiente."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (completada) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )

                Button(
                    onClick = {
                        viewModel.alternarProgreso(leccion.id)
                    },
                    modifier = Modifier.fillMaxSize()
                ) {
                    Text(
                        text = if (completada) {
                            "Marcar como pendiente"
                        } else {
                            "Marcar como completada"
                        }
                    )
                }
            }
        }
    }
}
