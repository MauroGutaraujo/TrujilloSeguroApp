package com.example.proyectoapli

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import android.util.Log
import com.google.firebase.firestore.FieldValue

/**
 * Actividad para completar el perfil del usuario (DNI, Nombre, Teléfono) y guardarlos en Firestore.
 */
class RegisterDetailActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register_detail)

        // Inicializar Firebase (Asumiendo que ya tienes las dependencias)
        auth = Firebase.auth
        db = Firebase.firestore

        // Conectar vistas - ¡ESTO ES LO QUE DEBE COINCIDIR CON LOS IDs DEL XML!
        val etFullName: EditText = findViewById(R.id.et_full_name)
        val etDNI: EditText = findViewById(R.id.et_dni)
        val etPhone: EditText = findViewById(R.id.et_phone)
        val btnFinish: Button = findViewById(R.id.btn_finish_registration)

        btnFinish.setOnClickListener {
            // Llama a la función que guarda los datos
            saveUserDetails(etFullName.text.toString(), etDNI.text.toString(), etPhone.text.toString())
        }
    }

    private fun saveUserDetails(fullName: String, dni: String, phone: String) {
        val user = auth.currentUser

        // 1. Validar campos
        if (fullName.isBlank() || dni.isBlank() || phone.isBlank()) {
            Toast.makeText(this, "Debe completar todos los campos de verificación.", Toast.LENGTH_LONG).show()
            return
        }

        // 2. Lógica de Verificación de Correo y Guardado en Firestore
        user?.reload()?.addOnCompleteListener { reloadTask ->
            if (reloadTask.isSuccessful && user.isEmailVerified) {

                val userDetails = hashMapOf(
                    "userId" to user.uid,
                    "fullName" to fullName,
                    "dni" to dni,
                    "phone" to phone,
                    "email" to user.email,
                    "timestamp" to System.currentTimeMillis()
                )

                // Guardar los datos en Firestore
                db.collection("usuarios").document(user.uid).set(userDetails)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Registro finalizado. ¡Bienvenido!", Toast.LENGTH_SHORT).show()
                        goToMainActivity() // Navega al Main solo después de guardar los detalles
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(this, "Error al guardar datos: ${e.message}", Toast.LENGTH_LONG).show()
                    }
            } else {
                Toast.makeText(this, "Debe verificar su correo antes de finalizar.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun goToMainActivity() {
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
        finish()
    }



}