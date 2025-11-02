@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.example.app_gestionlotefarmaceutico.ui.consulta

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.app_gestionlotefarmaceutico.data.firebase.InventoryRepository
import com.example.app_gestionlotefarmaceutico.data.model.Product
import kotlinx.coroutines.launch
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow

@Composable
fun ConsultaInventarioScreen() {
    val repo = remember { InventoryRepository() }
    val scope = rememberCoroutineScope()
    val snack = remember { SnackbarHostState() }

    val productos by repo.observe().collectAsState(initial = emptyList())

    var query by remember { mutableStateOf("") }
    var toDelete by remember { mutableStateOf<Product?>(null) }
    var deleting by remember { mutableStateOf(false) }

    val filtrados by remember(query, productos) {
        mutableStateOf(
            if (query.isBlank()) productos
            else productos.filter { p ->
                p.nombre.contains(query, ignoreCase = true) ||
                        p.lote.contains(query, ignoreCase = true)
            }
        )
    }

    val (vig, porV, venc) = remember(filtrados) {
        var a = 0; var b = 0; var c = 0
        filtrados.forEach { p ->
            when (estadoCaducidad(p.caducidad).first) {
                "Vigente" -> a++
                "Por vencer" -> b++
                "Vencido" -> c++
            }
        }
        Triple(a, b, c)
    }
    val totalItems = filtrados.size
    val totalPzs = remember(filtrados) { filtrados.sumOf { it.cantidad } }

    Scaffold(
        snackbarHost = { SnackbarHost(snack) },
        topBar = { TopAppBar(title = { Text("Consulta de Inventario") }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(Color(0xFFF5F7FB))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header con stats (FlowRow)
            Surface(shape = RoundedCornerShape(22.dp), tonalElevation = 6.dp) {
                val headerGradient = Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = .95f),
                        MaterialTheme.colorScheme.primary
                    )
                )
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(headerGradient, RoundedCornerShape(22.dp))
                        .padding(16.dp)
                ) {
                    Text(
                        "Inventario",
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatChip("Items: $totalItems")
                        StatChip("Piezas: $totalPzs")
                        StatChip("Vigentes: $vig")
                        StatChip("Por vencer: $porV")
                        StatChip("Vencidos: $venc")
                    }
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                label = { Text("Buscar por nombre o lote") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp)
            )

            if (filtrados.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        if (productos.isEmpty()) "Sin productos aún"
                        else "Sin resultados para “$query”",
                        color = Color.Gray
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(filtrados, key = { it.id ?: it.qrHash }) { p ->
                        LoteCard(
                            producto = p,
                            onDelete = { toDelete = p }
                        )
                    }
                }
            }
        }

        // Confirmación de borrado
        toDelete?.let { prod ->
            val titulo = prod.lote.ifBlank { prod.nombre.ifBlank { "este lote" } }
            AlertDialog(
                onDismissRequest = { if (!deleting) toDelete = null },
                title = { Text("Eliminar lote") },
                text = { Text("¿Seguro que deseas eliminar \"$titulo\"? Esta acción no se puede deshacer.") },
                confirmButton = {
                    TextButton(
                        enabled = !deleting,
                        onClick = {
                            deleting = true
                            scope.launch {
                                val result = prod.id?.let { id ->
                                    runCatching { repo.delete(id) }
                                } ?: Result.failure(IllegalArgumentException("ID nulo"))
                                if (result.isSuccess) {
                                    snack.showSnackbar("Lote eliminado ✅")
                                } else {
                                    snack.showSnackbar(
                                        "No se pudo eliminar: ${
                                            result.exceptionOrNull()?.message ?: "Error desconocido"
                                        }"
                                    )
                                }
                                deleting = false
                                toDelete = null
                            }
                        }
                    ) { Text(if (deleting) "Eliminando..." else "Eliminar", color = MaterialTheme.colorScheme.error) }
                },
                dismissButton = { TextButton(enabled = !deleting, onClick = { toDelete = null }) { Text("Cancelar") } }
            )
        }
    }
}

// Chips de stats (sin wrap interno)
@Composable
private fun StatChip(text: String) {
    Surface(
        color = Color.White.copy(alpha = .16f),
        contentColor = Color.White,
        shape = RoundedCornerShape(50),
        tonalElevation = 0.dp
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip
        )
    }
}

@Composable
private fun LoteCard(producto: Product, onDelete: () -> Unit) {
    val (estadoTxt, estadoColor) = estadoCaducidad(producto.caducidad)
    val bg = Brush.verticalGradient(listOf(Color(0xFFEFF4FF), Color(0xFFE8F7FF)))
    ElevatedCard(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = Color.White),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(Modifier.background(bg)) {
            Column(Modifier.padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = producto.nombre.ifBlank { "Producto sin nombre" },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.weight(1f)
                    )
                    EstadoChip(texto = estadoTxt, color = estadoColor)
                    Spacer(Modifier.width(6.dp))
                    IconButton(onClick = onDelete, enabled = producto.id != null) {
                        Icon(Icons.Filled.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error)
                    }
                }
                Spacer(Modifier.height(8.dp))
                InfoRow("Lote", producto.lote)
                InfoRow("Caducidad", producto.caducidad.ifBlank { "—" })
                InfoRow("Cantidad", producto.cantidad.toString())
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Color(0xFF7A8495))
        Text(value, fontWeight = FontWeight.Medium)
    }
    Spacer(Modifier.height(4.dp))
}

@Composable
private fun EstadoChip(texto: String, color: Color) {
    Surface(color = color.copy(alpha = .12f), contentColor = color, shape = RoundedCornerShape(12.dp)) {
        Text(texto, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
    }
}

/* ======= Lógica de estado ======= */
private fun estadoCaducidad(cad: String?): Pair<String, Color> {
    if (cad.isNullOrBlank()) return "Sin fecha" to Color(0xFF6B7280)
    val fecha = parseFechaFlexible(cad) ?: return "Fecha inválida" to Color(0xFF6B7280)
    val diffDias = TimeUnit.MILLISECONDS.toDays(fecha.time - Date().time)
    return when {
        diffDias < 0 -> "Vencido" to Color(0xFFFF6B6B)
        diffDias <= 60 -> "Por vencer" to Color(0xFFFFA24C)
        else -> "Vigente" to Color(0xFF57D27A)
    }
}
private fun parseFechaFlexible(text: String): Date? {
    val formatos = listOf("yyyy-MM-dd","dd/MM/yyyy","yyyy/MM/dd","dd-MM-yyyy")
    for (f in formatos) try { return SimpleDateFormat(f, Locale.getDefault()).parse(text) } catch (_: ParseException) {}
    return null
}
