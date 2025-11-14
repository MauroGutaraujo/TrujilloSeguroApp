package com.example.proyectoapli

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase

class RegisterActivity : AppCompatActivity() {

    private val TAG = "RegisterActivity"
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        // Inicializar Firebase
        auth = Firebase.auth
        db = Firebase.firestore

        // Conectar vistas
        val etEmail: EditText = findViewById(R.id.et_email)
        val etPassword: EditText = findViewById(R.id.et_password)
        val etFullName: EditText = findViewById(R.id.et_full_name)
        val etDNI: EditText = findViewById(R.id.et_dni)
        val etPhone: EditText = findViewById(R.id.et_phone)
        val btnFinish: Button = findViewById(R.id.btn_finish_registration)

        btnFinish.setOnClickListener {
            handleRegistration(
                etEmail.text.toString(),
                etPassword.text.toString(),
                etFullName.text.toString(),
                etDNI.text.toString(),
                etPhone.text.toString()
            )
        }
    }

    private fun validateFields(email: String, password: String, fullName: String, dni: String, phone: String): Boolean {
        if (email.isBlank() || password.isBlank() || fullName.isBlank() || dni.isBlank() || phone.isBlank()) {
            Toast.makeText(this, "Debe completar todos los campos.", Toast.LENGTH_LONG).show()
            return false
        }
        if (password.length < 6) {
            Toast.makeText(this, "La contraseña debe tener al menos 6 caracteres.", Toast.LENGTH_LONG).show()
            return false
        }
        return true
    }

    private fun handleRegistration(email: String, password: String, fullName: String, dni: String, phone: String) {
        if (!validateFields(email, password, fullName, dni, phone)) return

        // 1. Crear la cuenta de seguridad en Firebase
        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    val user = auth.currentUser

                    // 2. Guardar datos personales en Firestore
                    saveUserDetails(user?.uid, email, fullName, dni, phone)

                    // 3. ENVIAR CORREO DE VERIFICACIÓN
                    user?.sendEmailVerification()
                        ?.addOnCompleteListener { emailTask ->
                            if (emailTask.isSuccessful) {
                                Log.d(TAG, "Verification email sent.")
                                Toast.makeText(baseContext, "Registro Exitoso. Verifique su correo para ingresar.", Toast.LENGTH_LONG).show()
                            } else {
                                Toast.makeText(baseContext, "Fallo al enviar verificación. Intente de nuevo.", Toast.LENGTH_LONG).show()
                            }
                        }

                    // 4. Regresar a Login para que el usuario intente ingresar
                    goToLoginActivity()

                } else {
                    // Fallo en la creación de cuenta
                    Log.w(TAG, "createUserWithEmail:failure", task.exception)
                    Toast.makeText(baseContext, "Fallo en el registro: ${task.exception?.localizedMessage}",
                        Toast.LENGTH_LONG).show()
                }
            }
    }

    private fun saveUserDetails(userId: String?, email: String, fullName: String, dni: String, phone: String) {
        if (userId == null) return

        val userDetails = hashMapOf(
            "userId" to userId,
            "fullName" to fullName,
            "dni" to dni,
            "phone" to phone,
            "email" to email,
            "verified" to false, // Marcamos como no verificado hasta que se valide el email
            "timestamp" to System.currentTimeMillis()
        )

        db.collection("usuarios")
            .document(userId)
            .set(userDetails)
            .addOnFailureListener { e ->
                Log.w(TAG, "Error al guardar datos detallados", e)
            }
    }

    private fun goToLoginActivity() {
        val intent = Intent(this, LoginActivity::class.java)
        // Cierra todas las actividades para que el login sea la única en la pila
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
    }
}