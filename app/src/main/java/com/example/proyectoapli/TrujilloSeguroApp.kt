package com.example.proyectoapli

import android.app.Application
import com.google.firebase.FirebaseApp

/**
 * Clase Application personalizada para asegurar que Firebase se inicialice una única vez
 * al arrancar la aplicación, eliminando errores de tiempo de ejecución en Activities/Fragments.
 */
class TrujilloSeguroApp : Application() {

    override fun onCreate() {
        super.onCreate()
        // Asegura que todas las configuraciones de Firebase se carguen aquí.
        // Esto previene fallos al acceder a 'Firebase.auth' o 'Firebase.firestore' en los Fragmentos.
        FirebaseApp.initializeApp(this)
    }
}