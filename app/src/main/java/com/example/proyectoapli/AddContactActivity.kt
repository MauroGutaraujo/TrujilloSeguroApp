package com.example.proyectoapli // Asegúrate de que este sea el nombre correcto de tu paquete

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

/**
 * Actividad para añadir nuevos contactos al Círculo de Confianza.
 */
class AddContactActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // El Manifest busca esta clase, pero necesita esta línea para cargar la interfaz:
        setContentView(R.layout.activity_add_contact)
    }
}