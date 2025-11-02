package com.example.app_gestionlotefarmaceutico.ui.operator

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions // ✅ ESTE es el correcto
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType   // ✅ KeyboardType va aquí
import androidx.compose.ui.unit.dp
import com.example.app_gestionlotefarmaceutico.data.firebase.InventoryRepository
import com.example.app_gestionlotefarmaceutico.data.firebase.InventoryRepository.MovementType
import com.example.app_gestionlotefarmaceutico.data.model.Product
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size


@Composable
fun MovimientosScreen() {
    val repo = remember { InventoryRepository() }
    val scope = rememberCoroutineScope()
    val snack = remember { SnackbarHostState() }
    val scroll = rememberScrollState()

    var lote by remember { mutableStateOf("") }
    var producto by remember { mutableStateOf<Product?>(null) }
    var buscando by remember { mutableStateOf(false) }

    var qtyTxt by remember { mutableStateOf("") }
    var tipo by remember { mutableStateOf(MovementType.ENTRADA) }
    var aplicando by remember { mutableStateOf(false) }

    val shape = RoundedCornerShape(22.dp)
    val headerGradient = Brush.verticalGradient(
        listOf(
            MaterialTheme.colorScheme.primary.copy(alpha = .95f),
            MaterialTheme.colorScheme.primary
        )
    )

    Scaffold(snackbarHost = { SnackbarHost(snack) }) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .verticalScroll(scroll),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            /* ---------- Encabezado ---------- */
            Surface(shape = shape, tonalElevation = 6.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(headerGradient, shape)   // ✅ requiere import de background
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.FindInPage, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            "Registrar entrada / salida",
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Text(
                            "Ajusta el stock de un lote existente",
                            style = MaterialTheme.typography.bodyMedium.copy(color = Color.White.copy(alpha = .9f))
                        )
                    }
                }
            }

            /* ---------- Búsqueda ---------- */
            ElevatedCard(shape = shape) {
                Column(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = lote,
                        onValueChange = { lote = it.uppercase() },
                        label = { Text("Buscar por LOTE") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                scope.launch {
                                    buscando = true
                                    producto = runCatching { repo.findByLote(lote.trim()) }.getOrNull()
                                    if (producto == null) snack.showSnackbar("No se encontró el lote")
                                    buscando = false
                                }
                            },
                            enabled = lote.isNotBlank() && !buscando,
                            modifier = Modifier.weight(1f) // ✅ weight bien usado
                        ) { Text(if (buscando) "Buscando..." else "Buscar") }

                        if (producto != null) {
                            OutlinedButton(
                                onClick = { producto = null; qtyTxt = "" },
                                modifier = Modifier.weight(1f)
                            ) { Text("Limpiar") }
                        }
                    }
                }
            }

            /* ---------- Datos del producto ---------- */
            producto?.let { p ->
                ElevatedCard(shape = shape) {
                    Column(
                        Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(p.nombre.ifBlank { "Producto" }, fontWeight = FontWeight.SemiBold)
                        InfoRow("Lote", p.lote)
                        InfoRow("Stock actual", p.cantidad.toString())
                        InfoRow("Caducidad", p.caducidad.ifBlank { "—" })
                    }
                }

                /* ---------- Tipo + Cantidad ---------- */
                ElevatedCard(shape = shape) {
                    Column(
                        Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Tipo de movimiento", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            TogglePill(
                                selected = tipo == MovementType.ENTRADA,
                                onClick = { tipo = MovementType.ENTRADA },
                                label = "Entrada (+)",
                                leading = { Icon(Icons.Filled.Add, contentDescription = null) }
                            )
                            TogglePill(
                                selected = tipo == MovementType.SALIDA,
                                onClick = { tipo = MovementType.SALIDA },
                                label = "Salida (−)",
                                leading = { Icon(Icons.Filled.Remove, contentDescription = null) }
                            )
                        }

                        OutlinedTextField(
                            value = qtyTxt,
                            onValueChange = { if (it.all(Char::isDigit)) qtyTxt = it },
                            label = { Text("Cantidad") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), // ✅
                            modifier = Modifier.fillMaxWidth(),
                            supportingText = {
                                val q = qtyTxt.toIntOrNull() ?: 0
                                val after = if (tipo == MovementType.ENTRADA) p.cantidad + q else p.cantidad - q
                                if (q > 0) Text("Resultado estimado: $after")
                            }
                        )

                        val qty = qtyTxt.toIntOrNull() ?: 0
                        val canApply = !aplicando && qty > 0 && p.id != null &&
                                (tipo != MovementType.SALIDA || p.cantidad - qty >= 0)

                        Button(
                            onClick = {
                                scope.launch {
                                    aplicando = true
                                    val email = FirebaseAuth.getInstance().currentUser?.email
                                    val res = runCatching {
                                        repo.applyMovement(
                                            productId = p.id!!,
                                            qty = qty,
                                            type = tipo,
                                            userEmail = email,
                                            note = null
                                        )
                                    }
                                    aplicando = false
                                    if (res.isSuccess) {
                                        snack.showSnackbar("Movimiento aplicado ✅")
                                        producto = repo.findByLote(p.lote)
                                        qtyTxt = ""
                                    } else {
                                        snack.showSnackbar(res.exceptionOrNull()?.message ?: "Error inesperado")
                                    }
                                }
                            },
                            enabled = canApply,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (aplicando) "Aplicando..." else "Aplicar movimiento") }

                        if (tipo == MovementType.SALIDA && (qtyTxt.toIntOrNull() ?: 0) > p.cantidad) {
                            Text(
                                "La salida no puede dejar el stock en negativo.",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color(0xFF7A8495))
        Text(value, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun TogglePill(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    leading: (@Composable () -> Unit)? = null
) {
    if (selected) {
        FilledTonalButton(onClick = onClick, shape = RoundedCornerShape(24.dp)) {
            if (leading != null) { leading(); Spacer(Modifier.width(6.dp)) }
            Text(label)
        }
    } else {
        OutlinedButton(onClick = onClick, shape = RoundedCornerShape(24.dp)) {
            if (leading != null) { leading(); Spacer(Modifier.width(6.dp)) }
            Text(label)
        }
    }
}
