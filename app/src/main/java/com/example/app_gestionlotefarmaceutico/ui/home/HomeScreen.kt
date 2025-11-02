@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.app_gestionlotefarmaceutico.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.app_gestionlotefarmaceutico.data.auth.AuthDataStore
import com.example.app_gestionlotefarmaceutico.ui.nav.Routes
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(nav: NavController) {
    val ctx = LocalContext.current
    val store = remember { AuthDataStore(ctx) }
    var rol by remember { mutableStateOf("consulta") }   // admin | almacenista | supervisor | consulta
    var nombre by remember { mutableStateOf("Usuario") }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        rol = store.getUserRole()?.lowercase() ?: "consulta"
        nombre = store.getNombre() ?: "Usuario"
    }

    val shape = RoundedCornerShape(24.dp)
    val headerGradient = Brush.verticalGradient(
        listOf(
            MaterialTheme.colorScheme.primary.copy(alpha = .95f),
            MaterialTheme.colorScheme.primary
        )
    )

    val scroll = rememberScrollState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "SGF-QR",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Black,
                        color = Color.Black,
                        fontSize = 50.sp,
                    )
                }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .verticalScroll(scroll),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // HEADER
            Surface(shape = shape, tonalElevation = 6.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(headerGradient, shape)
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.LocalHospital,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Hola, $nombre",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        )
                        AssistChip(
                            onClick = { },
                            label = {
                                Text(
                                    when (rol) {
                                        "admin" -> "Rol: Administrador"
                                        "almacenista" -> "Rol: Almacenista"
                                        "supervisor" -> "Rol: Supervisor"
                                        else -> "Rol: Consulta"
                                    },
                                    color = Color.White
                                )
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = Color.White.copy(alpha = .18f),
                                labelColor = Color.White
                            )
                        )
                    }
                }
            }

            // ACCIONES
            ElevatedCard(shape = shape) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Acciones", style = MaterialTheme.typography.titleMedium)

                    PrimaryAction(
                        text = "Escanear QR",
                        icon = { Icon(Icons.Filled.QrCodeScanner, contentDescription = null) },
                        onClick = { nav.navigate(Routes.SCAN) }
                    )

                    OutlineAction(
                        text = "Consulta de inventario",
                        icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
                        onClick = { nav.navigate(Routes.CONSULTA) }
                    )

                    if (rol == "admin" || rol == "supervisor") {
                        OutlineAction(
                            text = "Registrar entrada/salida",
                            icon = { Icon(Icons.Filled.AddBox, contentDescription = null) },
                            onClick = { nav.navigate(Routes.MOVS) }
                        )
                    }

                    if (rol == "admin" || rol == "almacenista") {
                        OutlineAction(
                            text = "Generar código QR",
                            icon = { Icon(Icons.Filled.QrCode2, contentDescription = null) },
                            onClick = { nav.navigate(Routes.GENERATE_QR) }
                        )
                    }

                    if (rol == "admin") {
                        OutlineAction(
                            text = "Administrar usuarios",
                            icon = { Icon(Icons.Filled.ManageAccounts, contentDescription = null) },
                            onClick = { nav.navigate(Routes.USERS) }
                        )
                    }
                }
            }

            // CERRAR SESIÓN
            OutlinedButton(
                onClick = {
                    scope.launch { store.clear() }
                    nav.navigate(Routes.LOGIN) {
                        popUpTo(Routes.HOME) { inclusive = true }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = shape,
                contentPadding = PaddingValues(vertical = 14.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Cerrar sesión")
            }
        }
    }
}

@Composable
private fun PrimaryAction(
    text: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            icon()
            Spacer(Modifier.width(10.dp))
            Text(text)
        }
    }
}

@Composable
private fun OutlineAction(
    text: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            icon()
            Spacer(Modifier.width(10.dp))
            Text(text)
        }
    }
}
