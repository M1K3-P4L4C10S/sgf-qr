package com.example.app_gestionlotefarmaceutico.data.model

data class Product(
    val id: String? = null,
    val nombre: String = "",
    val lote: String = "",
    val cantidad: Int = 0,
    val caducidad: String = "",
    val qrHash: String = "",
    val qrRaw: String = ""
)
