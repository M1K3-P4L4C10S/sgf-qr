package com.example.app_gestionlotefarmaceutico.data.firebase

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest

class QrRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val col = db.collection("scans")

    private fun sha256(s: String) =
        MessageDigest.getInstance("SHA-256")
            .digest(s.toByteArray())
            .joinToString("") { "%02x".format(it) }

    suspend fun saveScan(raw: String) {
        val id = sha256(raw)
        val data = mapOf(
            "hash" to id,
            "raw" to raw,
            "createdAt" to FieldValue.serverTimestamp()
        )
        // upsert
        col.document(id).set(data).await()
    }
}
