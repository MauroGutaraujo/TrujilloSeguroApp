package com.example.proyectoapli

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

// MEJORA: La clase ahora hereda de AppCompatActivity
class SafeRouteActivity : AppCompatActivity() {    // Se añade el método obligatorio onCreate()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Esta línea conecta la clase Kotlin con su archivo de layout XML
        // Asegúrate de que tienes un archivo llamado "activity_safe_route.xml" en res/layout
        setContentView(R.layout.activity_safe_route)
    }
}