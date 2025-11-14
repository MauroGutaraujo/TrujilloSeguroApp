package com.example.proyectoapli.models

data class TrustContact(
    val uid: String = "",
    val nombre: String = "",
    val telefono: String = "",
    val email: String = "",
    val relacion: String = "Confianza",
    val verified: Boolean = true,        // true si vino por QR
    val timestamp: Long = System.currentTimeMillis()
)
