package com.example.app_gestionlotefarmaceutico.data.firebase

import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class UsersRepository {
    private val db = Firebase.firestore
    private val col = db.collection("users")

    fun observe() = callbackFlow<List<AppUser>> {
        val reg = col.orderBy("nombre").addSnapshotListener { snap, e ->
            if (e != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            val items = snap?.documents?.map { d ->
                AppUser(
                    id = d.id,
                    nombre = d.getString("nombre") ?: "",
                    email  = d.getString("email")  ?: "",
                    rol    = d.getString("rol")    ?: "consulta",
                )
            }.orEmpty()
            trySend(items)
        }
        awaitClose { reg.remove() }
    }

    suspend fun addUser(id: String, nombre: String, email: String, rol: String) {
        require(id.isNotBlank()) { "id vacío" }
        val data = mapOf(
            "nombre" to nombre.trim(),
            "email"  to email.trim().lowercase(),
            "rol"    to rol.trim(),
            "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp(),
            "createdAt" to com.google.firebase.firestore.FieldValue.serverTimestamp(),
        )
        col.document(id).set(data, SetOptions.merge()).await()
    }

    suspend fun updateUser(id: String, nombre: String, email: String, rol: String) {
        val data = mapOf(
            "nombre" to nombre.trim(),
            "email"  to email.trim().lowercase(),
            "rol"    to rol.trim(),
            "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp(),
        )
        col.document(id).set(data, SetOptions.merge()).await()
    }

    suspend fun deleteUser(id: String) {
        col.document(id).delete().await()
    }
}
