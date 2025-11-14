package com.example.proyectoapli.models
import com.google.firebase.Timestamp
data class Message(
    var mensaje: String? = null,
    var tipo: String? = null,

    var usuario_uid: String? = null,
    var usuario_nombre: String? = null,

    var imagenUrl: String? = null,

    var videoUrl: String? = null,
    var videoThumbnail: String? = null,

    var latitud: Double? = null,
    var longitud: Double? = null,

    var fecha_envio: com.google.firebase.Timestamp? = null
)

