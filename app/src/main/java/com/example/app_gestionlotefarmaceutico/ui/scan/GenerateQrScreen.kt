package com.example.app_gestionlotefarmaceutico.ui.scan

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.print.PrintHelper
import com.google.zxing.BarcodeFormat
import com.google.zxing.WriterException
import com.google.zxing.qrcode.QRCodeWriter
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.*

import com.example.app_gestionlotefarmaceutico.ui.design.ActionPill
import com.example.app_gestionlotefarmaceutico.data.firebase.InventoryRepository
import kotlinx.coroutines.launch

@Composable
fun GenerateQrScreen(navController: NavHostController) {
    val context = LocalContext.current
    val invRepo = remember { InventoryRepository() }
    val scope = rememberCoroutineScope()

    var nombre by remember { mutableStateOf(TextFieldValue("")) }
    var lote by remember { mutableStateOf(TextFieldValue("")) }
    var cantidad by remember { mutableStateOf(TextFieldValue("")) }
    var caducidad by remember { mutableStateOf(TextFieldValue("")) }

    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var saveMessage by remember { mutableStateOf<String?>(null) }

    // Permiso WRITE (solo Android <= 9)
    var hasWritePerm by remember { mutableStateOf(Build.VERSION.SDK_INT >= 29) }
    val requestWritePerm = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasWritePerm = granted }

    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(scroll)
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Generar Código QR de Producto", style = MaterialTheme.typography.headlineSmall)

        OutlinedTextField(
            value = nombre, onValueChange = { nombre = it },
            label = { Text("Nombre del producto") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = lote, onValueChange = { lote = it },
            label = { Text("Código de lote") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = cantidad, onValueChange = { cantidad = it },
            label = { Text("Cantidad") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = caducidad, onValueChange = { caducidad = it },
            label = { Text("Fecha de caducidad (AAAA-MM-DD)") },
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                val contenido = """
                    Producto: ${nombre.text}
                    Lote: ${lote.text}
                    Cantidad: ${cantidad.text}
                    Caducidad: ${caducidad.text}
                """.trimIndent()
                qrBitmap = generateQRCode(contenido)
                saveMessage = null
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = nombre.text.isNotBlank() && lote.text.isNotBlank()
        ) { Text("Generar QR") }

        qrBitmap?.let { bitmap ->
            Spacer(Modifier.height(12.dp))

            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Código QR generado",
                modifier = Modifier.size(260.dp)
            )

            Spacer(Modifier.height(12.dp))

            // 1) Guardar en inventario (acción primaria de persistencia)
            ActionPill(
                label = "Guardar en inventario",
                icon = Icons.Outlined.Save,
                modifier = Modifier.fillMaxWidth(),
                primary = true
            ) {
                val qrText = """
                    Producto: ${nombre.text}
                    Lote: ${lote.text}
                    Cantidad: ${cantidad.text}
                    Caducidad: ${caducidad.text}
                """.trimIndent()

                scope.launch {
                    runCatching { invRepo.saveIfNotExists(qrText) }
                        .onSuccess { saveMessage = "✅ Guardado en inventario" }
                        .onFailure { saveMessage = "❌ Error: ${it.message}" }
                }
            }

            // 2) Guardar imagen / 3) Imprimir / 4) Compartir
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Guardar imagen en galería
                ActionPill(
                    label = "Guardar imagen",
                    icon = Icons.Outlined.Save,
                    modifier = Modifier.weight(1f)
                ) {
                    if (Build.VERSION.SDK_INT < 29 && !hasWritePerm) {
                        requestWritePerm.launch(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    } else {
                        val ok = saveQrToGallery(context, bitmap, lote.text)
                        saveMessage = if (ok) "✅ QR guardado en Galería" else "❌ Error al guardar"
                    }
                }

                // Imprimir
                ActionPill(
                    label = "Imprimir",
                    icon = Icons.Outlined.Print,
                    modifier = Modifier.weight(1f)
                ) {
                    printQr(context, bitmap, "QR - ${lote.text}")
                }

                // Compartir
                ActionPill(
                    label = "Compartir",
                    icon = Icons.Outlined.Share,
                    modifier = Modifier.weight(1f)
                ) {
                    val ok = shareQr(context, bitmap, "QR-${lote.text}")
                    if (!ok) saveMessage = "❌ No se pudo compartir"
                }
            }

            saveMessage?.let {
                Text(
                    it,
                    color = if (it.startsWith("❌")) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary
                )
            }

            OutlinedButton(
                onClick = { navController.popBackStack() },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Volver al inicio") }
        }
    }
}

/* -------------------- Helpers QR -------------------- */

fun generateQRCode(text: String): Bitmap? {
    val writer = QRCodeWriter()
    return try {
        val size = 512
        val bitMatrix = writer.encode(text, BarcodeFormat.QR_CODE, size, size)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565)
        for (x in 0 until size) for (y in 0 until size) {
            bitmap.setPixel(x, y, if (bitMatrix[x, y]) Color.BLACK else Color.WHITE)
        }
        bitmap
    } catch (e: WriterException) {
        e.printStackTrace(); null
    }
}

fun saveQrToGallery(context: Context, bitmap: Bitmap, displayName: String): Boolean {
    val date = SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.getDefault()).format(Date())
    val fileName = "${displayName.ifBlank { "qr" }}_$date.png"
    return if (Build.VERSION.SDK_INT >= 29) {
        try {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/QR_Codes")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) return false
            } ?: return false
            values.clear(); values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        } catch (e: Exception) { e.printStackTrace(); false }
    } else {
        try {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "QR_Codes")
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, fileName)
            FileOutputStream(file).use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) return false
            }
            MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf("image/png"), null)
            true
        } catch (e: IOException) { e.printStackTrace(); false }
    }
}

fun printQr(context: Context, bitmap: Bitmap, jobName: String) {
    val ph = PrintHelper(context).apply {
        scaleMode = PrintHelper.SCALE_MODE_FIT
        colorMode = PrintHelper.COLOR_MODE_MONOCHROME
    }
    ph.printBitmap(jobName, bitmap)
}

fun shareQr(context: Context, bitmap: Bitmap, baseName: String): Boolean {
    return try {
        val cacheDir = File(context.cacheDir, "shared_qr").apply { if (!exists()) mkdirs() }
        val file = File(cacheDir, "${baseName.ifBlank { "qr" }}.png")
        FileOutputStream(file).use { out ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) return false
        }
        val uri = androidx.core.content.FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Compartir QR"))
        true
    } catch (e: Exception) { e.printStackTrace(); false }
}
