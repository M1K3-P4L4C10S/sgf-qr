package com.example.app_gestionlotefarmaceutico.data.firebase

import com.example.app_gestionlotefarmaceutico.data.model.Product
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QuerySnapshot
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.util.Locale

class InventoryRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val col = db.collection("inventory")
    private val movementsCol = db.collection("movements")

    enum class MovementType { ENTRADA, SALIDA }

    /* -------------------- Utils -------------------- */
    private fun sha256(text: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray())
            .joinToString("") { "%02x".format(it) }

    /* -------------------- Parseo de QR -------------------- */
    fun parseProductFromQr(qrText: String): Product? {
        val trim = qrText.trim()
        return if (trim.startsWith("{") && trim.endsWith("}")) {
            val body = trim.removePrefix("{").removeSuffix("}")
            val json = mutableMapOf<String, String>()
            for (entry in body.split(",")) {
                val parts = entry.split(":", limit = 2)
                if (parts.size == 2) {
                    val k = parts[0].trim().trim('"').lowercase()
                    val v = parts[1].trim().trim('"')
                    json[k] = v
                }
            }
            val nombre = json["producto"] ?: json["nombre"] ?: return null
            val lote = json["lote"] ?: return null
            val cantidad = (json["cantidad"] ?: "0").toIntOrNull() ?: 0
            val cad = json["caducidad"] ?: ""
            Product(null, nombre, lote, cantidad, cad, sha256(qrText), qrText)
        } else {
            val map = mutableMapOf<String, String>()
            trim.lines().forEach { line ->
                val i = line.indexOf(":")
                if (i > 0) {
                    val k = line.substring(0, i).trim().lowercase(Locale.ROOT)
                    val v = line.substring(i + 1).trim()
                    map[k] = v
                }
            }
            val nombre = map["producto"] ?: map["nombre"] ?: return null
            val lote = map["lote"] ?: return null
            val cantidad = map["cantidad"]?.toIntOrNull() ?: 0
            val cad = map["caducidad"] ?: ""
            Product(null, nombre, lote, cantidad, cad, sha256(qrText), qrText)
        }
    }

    /* -------------------- Consultas -------------------- */
    suspend fun findByQr(qrText: String): Product? {
        val h = sha256(qrText)
        val snap = col.whereEqualTo("qrHash", h).limit(1).get().await()
        return snap.documents.firstOrNull()?.let { d ->
            Product(
                id = d.id,
                nombre = d.getString("nombre") ?: "",
                lote = d.getString("lote") ?: "",
                cantidad = (d.getLong("cantidad") ?: 0L).toInt(),
                caducidad = d.getString("caducidad") ?: "",
                qrHash = d.getString("qrHash") ?: "",
                qrRaw = d.getString("qrRaw") ?: ""
            )
        }
    }

    suspend fun findByLote(lote: String): Product? {
        if (lote.isBlank()) return null
        val snap = col.whereEqualTo("lote", lote).limit(1).get().await()
        return snap.documents.firstOrNull()?.let { d ->
            Product(
                id = d.id,
                nombre = d.getString("nombre") ?: "",
                lote = d.getString("lote") ?: "",
                cantidad = (d.getLong("cantidad") ?: 0L).toInt(),
                caducidad = d.getString("caducidad") ?: "",
                qrHash = d.getString("qrHash") ?: "",
                qrRaw = d.getString("qrRaw") ?: ""
            )
        }
    }

    suspend fun saveIfNotExists(qrText: String): String {
        val parsed = parseProductFromQr(qrText) ?: error("QR inválido")
        val existing = findByQr(qrText)
        if (existing != null) return existing.id!!   // <- siempre retorna

        val data = mapOf(
            "nombre" to parsed.nombre,
            "lote" to parsed.lote,
            "cantidad" to parsed.cantidad,
            "caducidad" to parsed.caducidad,
            "qrHash" to parsed.qrHash,
            "qrRaw" to parsed.qrRaw,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return col.add(data).await().id               // <- retorna id creado
    }

    suspend fun listOnce(): List<Product> {
        val snap = col.orderBy("nombre").get().await()
        return snap.toProducts()
    }

    fun observe() = callbackFlow<List<Product>> {
        val reg = col.orderBy("nombre").addSnapshotListener { snap, _ ->
            trySend(snap.toProducts())
        }
        awaitClose { reg.remove() }
    }

    suspend fun delete(id: String) {
        col.document(id).delete().await()
    }

    /* -------------------- Movimientos -------------------- */
    suspend fun applyMovement(
        productId: String,
        qty: Int,
        type: MovementType,
        userEmail: String?,
        note: String?
    ) {
        require(qty > 0) { "Cantidad debe ser > 0" }

        val (before, after) = db.runTransaction { ts ->
            val pRef = col.document(productId)
            val snap = ts.get(pRef)
            val beforeQty = (snap.getLong("cantidad") ?: 0L).toInt()

            val afterQty = when (type) {
                MovementType.ENTRADA -> beforeQty + qty
                MovementType.SALIDA -> {
                    val r = beforeQty - qty
                    if (r < 0) throw IllegalArgumentException("Stock insuficiente")
                    r
                }
            }

            ts.update(
                pRef, mapOf(
                    "cantidad" to afterQty,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            Pair(beforeQty, afterQty)
        }.await()

        val movement = mapOf(
            "productId" to productId,
            "tipo" to if (type == MovementType.ENTRADA) "entrada" else "salida",
            "qty" to qty,
            "before" to before,
            "after" to after,
            "user" to (userEmail ?: "anon"),
            "note" to (note ?: ""),
            "createdAt" to FieldValue.serverTimestamp()
        )
        movementsCol.add(movement).await()
    }

    /* -------------------- Mapper -------------------- */
    private fun QuerySnapshot?.toProducts(): List<Product> {
        if (this == null) return emptyList()
        return documents.map { d ->
            Product(
                id = d.id,
                nombre = d.getString("nombre") ?: "",
                lote = d.getString("lote") ?: "",
                cantidad = (d.getLong("cantidad") ?: 0L).toInt(),
                caducidad = d.getString("caducidad") ?: "",
                qrHash = d.getString("qrHash") ?: "",
                qrRaw = d.getString("qrRaw") ?: ""
            )
        }
    }
}
