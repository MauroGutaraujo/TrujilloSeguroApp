package com.example.proyectoapli

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase

class LoginActivity : AppCompatActivity() {

    private val TAG = "LoginActivity"
    private lateinit var auth: FirebaseAuth

    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnLogin: Button
    private lateinit var btnRegister: Button
    private lateinit var tvForgotPassword: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        // Inicializar Firebase Auth
        auth = Firebase.auth

        // Inicialización de vistas
        etEmail = findViewById(R.id.et_email)
        etPassword = findViewById(R.id.et_password)
        btnLogin = findViewById(R.id.btn_login)
        btnRegister = findViewById(R.id.btn_register)
        tvForgotPassword = findViewById(R.id.tv_forgot_password)

        // Comprobación de sesión al iniciar la app: Salta si ya está logueado y verificado
        val currentUser = auth.currentUser
        if (currentUser != null && currentUser.isEmailVerified) {
            goToMainActivity()
            return
        }

        // Configurar acciones de los botones
        btnLogin.setOnClickListener { signInUser() }
        btnRegister.setOnClickListener { goToRegisterActivity() }

        // LÓGICA DE OLVIDÓ CONTRASEÑA
        tvForgotPassword.setOnClickListener { resetPassword() }
    }

    // -------------------------------------------------------------------------
    // --- LÓGICA DE VALIDACIÓN Y ACCESO ---
    // -------------------------------------------------------------------------

    private fun validateFields(): Boolean {
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString().trim()

        if (email.isEmpty()) {
            Toast.makeText(this, "Por favor, ingrese su correo electrónico.", Toast.LENGTH_SHORT).show()
            return false
        }
        if (password.isEmpty()) {
            Toast.makeText(this, "Por favor, ingrese su contraseña.", Toast.LENGTH_SHORT).show()
            return false
        }
        return true
    }

    /**
     * Intenta iniciar sesión y verifica que el email haya sido confirmado.
     */
    private fun signInUser() {
        if (!validateFields()) return

        val email = etEmail.text.toString()
        val password = etPassword.text.toString()

        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    val user = auth.currentUser

                    // CRÍTICO: Debe recargar para ver el estado de verificación
                    user?.reload()?.addOnCompleteListener { reloadTask ->
                        if (reloadTask.isSuccessful && user.isEmailVerified) {
                            // Éxito: El usuario verificó su correo
                            Log.d(TAG, "signInWithEmail:success and verified")
                            Toast.makeText(baseContext, "Ingreso Exitoso.", Toast.LENGTH_SHORT).show()
                            goToMainActivity()
                        } else {
                            // BLOQUEO: El correo no ha sido verificado (Requisito de Seguridad)
                            auth.signOut()
                            Toast.makeText(baseContext, "ERROR: Debe verificar su correo electrónico para ingresar.", Toast.LENGTH_LONG).show()
                        }
                    }
                } else {
                    // Login fallido (credenciales incorrectas)
                    Log.w(TAG, "signInWithEmail:failure", task.exception)
                    Toast.makeText(baseContext, "Credenciales incorrectas o usuario no existe.",
                        Toast.LENGTH_LONG).show()
                }
            }
    }

    /**
     * Envía un correo electrónico para restablecer la contraseña.
     */
    private fun resetPassword() {
        val email = etEmail.text.toString().trim()

        if (email.isEmpty()) {
            Toast.makeText(this, "Ingrese su correo en el campo superior para restablecer la contraseña.", Toast.LENGTH_LONG).show()
            return
        }

        auth.sendPasswordResetEmail(email)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    Toast.makeText(this, "Correo de restablecimiento enviado a $email. Revise su bandeja de entrada.", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(this, "Error: ${task.exception?.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            }
    }

    // -------------------------------------------------------------------------
    // --- FUNCIONES DE NAVEGACIÓN ---
    // -------------------------------------------------------------------------

    private fun goToMainActivity() {
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
        finish()
    }

    private fun goToRegisterActivity() {
        // Lanza la pantalla de registro consolidado para que el usuario cree su cuenta
        val intent = Intent(this, RegisterActivity::class.java)
        startActivity(intent)
    }
}