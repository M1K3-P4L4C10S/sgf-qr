package com.example.app_gestionlotefarmaceutico.ui.scan

import android.Manifest
import android.util.Log
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.app_gestionlotefarmaceutico.data.firebase.InventoryRepository
import com.example.app_gestionlotefarmaceutico.data.firebase.QrRepository
import com.example.app_gestionlotefarmaceutico.data.model.Product
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.launch
import java.nio.ByteBuffer

@Composable
fun QrScannerScreen(onQrDetected: (String) -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current

    // Permiso de cámara
    var hasPermission by remember { mutableStateOf(false) }
    val requestPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasPermission = granted }
    LaunchedEffect(Unit) { requestPermission.launch(Manifest.permission.CAMERA) }

    // Repos & scope
    val scope = rememberCoroutineScope()
    val scansRepo = remember { QrRepository() }
    val invRepo   = remember { InventoryRepository() }

    // UI diálogo
    var dialogOpen by remember { mutableStateOf(false) }
    var scannedText by remember { mutableStateOf<String?>(null) }
    var exists by remember { mutableStateOf(false) }
    var productPreview by remember { mutableStateOf<Product?>(null) }
    var savingInv by remember { mutableStateOf(false) }
    var infoMsg by remember { mutableStateOf<String?>(null) }

    if (dialogOpen && scannedText != null) {
        AlertDialog(
            onDismissRequest = { dialogOpen = false },
            title = { Text("Resultado del escaneo") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(scannedText!!.take(500))
                    Spacer(Modifier.height(8.dp))
                    Text(if (exists) "✅ Ya está en inventario" else "ℹ️ No está en inventario")
                    productPreview?.let {
                        Text("Producto: ${it.nombre}")
                        Text("Lote: ${it.lote}")
                        Text("Cantidad: ${it.cantidad}")
                        Text("Caducidad: ${it.caducidad.ifBlank { "—" }}")
                    }
                    infoMsg?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
                }
            },
            confirmButton = {
                if (!exists) {
                    TextButton(
                        enabled = !savingInv,
                        onClick = {
                            val txt = scannedText ?: return@TextButton
                            savingInv = true
                            scope.launch {
                                try {
                                    invRepo.saveIfNotExists(txt)
                                    exists = true
                                    infoMsg = "Guardado en inventario ✅"
                                } catch (e: Exception) {
                                    infoMsg = "Error: ${e.message}"
                                } finally {
                                    savingInv = false
                                }
                            }
                        }
                    ) { Text(if (savingInv) "Guardando..." else "Guardar en inventario") }
                }
            },
            dismissButton = { TextButton(onClick = { dialogOpen = false }) { Text("Cerrar") } }
        )
    }

    Box(Modifier.fillMaxSize()) {
        if (!hasPermission) {
            Column(
                Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Se requiere permiso de cámara")
                OutlinedButton(onClick = { requestPermission.launch(Manifest.permission.CAMERA) }) {
                    Text("Conceder permiso")
                }
            }
        } else {
            // Vista de cámara
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    val previewView = PreviewView(context).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }

                    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                    val mainExecutor = ContextCompat.getMainExecutor(context)

                    cameraProviderFuture.addListener({
                        val cameraProvider = cameraProviderFuture.get()

                        val preview = Preview.Builder().build().apply {
                            setSurfaceProvider(previewView.surfaceProvider)
                        }
                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()

                        // ML Kit (solo QR)
                        val scanner = BarcodeScanning.getClient(
                            com.google.mlkit.vision.barcode.BarcodeScannerOptions.Builder()
                                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                                .build()
                        )

                        var handled = false
                        analysis.setAnalyzer(mainExecutor) { proxy ->
                            // Evitamos API experimental: convertimos a NV21
                            val image = proxy.toInputImageNV21()
                            scanner.process(image)
                                .addOnSuccessListener { codes ->
                                    if (!handled) {
                                        val value = codes.firstOrNull()?.rawValue
                                        if (value != null) {
                                            handled = true
                                            onQrDetected(value)

                                            // Guardar scan (no bloquear UI)
                                            scope.launch { runCatching { scansRepo.saveScan(value) } }
                                            // Buscar en inventario
                                            scope.launch {
                                                try {
                                                    val found = invRepo.findByQr(value)
                                                    exists = found != null
                                                    productPreview = found ?: invRepo.parseProductFromQr(value)
                                                } catch (e: Exception) {
                                                    Log.e("Scanner", "Inv error", e)
                                                } finally {
                                                    scannedText = value
                                                    infoMsg = null
                                                    dialogOpen = true
                                                }
                                            }
                                        }
                                    }
                                }
                                .addOnCompleteListener { proxy.close() }
                        }

                        try {
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                analysis
                            )
                        } catch (_: Exception) { /* ignore */ }
                    }, mainExecutor)

                    previewView
                }
            )

            // Overlay del visor: color morado (0xFF6200EE)
            ViewfinderOverlay(
                boxSize = 260.dp,
                corner = 28.dp,
                accentColor = Color(0xFF6200EE)
            )
        }
    }
}

/* ---------- Overlay del visor ---------- */

@Composable
private fun ViewfinderOverlay(
    boxSize: Dp,
    corner: Dp,
    accentColor: Color = Color(0xFF6200EE) // morado por defecto
) {
    val borderWidth = 2.dp
    val cornerStroke = 6.dp
    val scanStroke = 3.dp

    val infinite = rememberInfiniteTransition(label = "scan")
    val yProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "yProgress"
    )

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(boxSize)) {
            val w = this.size.width
            val h = this.size.height

            // Marco redondeado fino
            drawRoundRect(
                color = Color.White.copy(alpha = 0.7f),
                size = this.size,
                cornerRadius = CornerRadius(corner.toPx(), corner.toPx()),
                style = Stroke(width = borderWidth.toPx())
            )

            // Esquinas tipo escuadra
            val l = minOf(w, h) * 0.18f
            val s = cornerStroke.toPx()
            val white = Color.White

            // Top-Left
            drawLine(white, start = Offset(0f, 0f), end = Offset(l, 0f), strokeWidth = s, cap = StrokeCap.Round)
            drawLine(white, start = Offset(0f, 0f), end = Offset(0f, l), strokeWidth = s, cap = StrokeCap.Round)
            // Top-Right
            drawLine(white, start = Offset(w, 0f), end = Offset(w - l, 0f), strokeWidth = s, cap = StrokeCap.Round)
            drawLine(white, start = Offset(w, 0f), end = Offset(w, l), strokeWidth = s, cap = StrokeCap.Round)
            // Bottom-Left
            drawLine(white, start = Offset(0f, h), end = Offset(l, h), strokeWidth = s, cap = StrokeCap.Round)
            drawLine(white, start = Offset(0f, h), end = Offset(0f, h - l), strokeWidth = s, cap = StrokeCap.Round)
            // Bottom-Right
            drawLine(white, start = Offset(w, h), end = Offset(w - l, h), strokeWidth = s, cap = StrokeCap.Round)
            drawLine(white, start = Offset(w, h), end = Offset(w, h - l), strokeWidth = s, cap = StrokeCap.Round)

            // Línea de escaneo animada (morado)
            val scanY = yProgress * h
            drawLine(
                color = accentColor, // <-- aquí usamos 0xFF6200EE
                start = Offset(0f, scanY),
                end = Offset(w, scanY),
                strokeWidth = scanStroke.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

/* -------- Utilidades: ImageProxy -> InputImage (NV21) -------- */

private fun ImageProxy.toInputImageNV21(): InputImage {
    val nv21 = yuv420888ToNv21(this)
    return InputImage.fromByteArray(
        nv21,
        width,
        height,
        imageInfo.rotationDegrees,
        InputImage.IMAGE_FORMAT_NV21
    )
}

private fun yuv420888ToNv21(image: ImageProxy): ByteArray {
    val yBuffer = image.planes[0].buffer
    val uBuffer = image.planes[1].buffer
    val vBuffer = image.planes[2].buffer

    val ySize = yBuffer.remaining()
    val width = image.width
    val height = image.height

    // NV21 = Y + (VU interleaved), tamaño total = y + (y/2)
    val nv21 = ByteArray(ySize + (ySize / 2))

    // Copia Y tal cual
    yBuffer.get(nv21, 0, ySize)

    // Interlevar V y U respetando pixelStride/rowStride
    val chromaHeight = height / 2
    val chromaWidth = width / 2

    val vRowStride = image.planes[2].rowStride
    val vPixelStride = image.planes[2].pixelStride
    val uRowStride = image.planes[1].rowStride
    val uPixelStride = image.planes[1].pixelStride

    val vBytes = vBuffer.asByteArray()
    val uBytes = uBuffer.asByteArray()

    var outputPos = ySize
    for (row in 0 until chromaHeight) {
        var vRowPos = row * vRowStride
        var uRowPos = row * uRowStride
        for (col in 0 until chromaWidth) {
            nv21[outputPos++] = vBytes[vRowPos]
            nv21[outputPos++] = uBytes[uRowPos]
            vRowPos += vPixelStride
            uRowPos += uPixelStride
        }
    }
    return nv21
}

private fun ByteBuffer.asByteArray(): ByteArray {
    val pos = position()
    val arr = ByteArray(remaining())
    get(arr)
    position(pos)
    return arr
}
