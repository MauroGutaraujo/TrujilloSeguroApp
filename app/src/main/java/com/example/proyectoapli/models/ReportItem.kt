package com.example.proyectoapli

data class ReportItem(
    val tipo: String,
    val detalles: String,
    val direccion: String,
    val fecha: String,
    val urgencia: String,
    val latitud: Double,
    val longitud: Double
)
