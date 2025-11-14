package com.example.proyectoapli

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage

class EditProfileActivity : AppCompatActivity() {

    // --- Declaración de vistas ---
    private lateinit var imgProfile: ImageView
    private lateinit var etFullName: EditText
    private lateinit var etPhone: EditText
    private lateinit var tvEmail: TextView
    private lateinit var btnSave: Button
    private lateinit var btnShowQR: Button
    private lateinit var btnChangePassword: Button
    private lateinit var btnDeleteAccount: Button

    // --- Firebase ---
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val storage = FirebaseStorage.getInstance()

    // --- Variables ---
    private val PICK_IMAGE_REQUEST = 1001
    private var imageUri: Uri? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_profile)

        // --- Referencias UI ---
        imgProfile = findViewById(R.id.img_profile)
        etFullName = findViewById(R.id.et_full_name)
        etPhone = findViewById(R.id.et_phone)
        tvEmail = findViewById(R.id.tv_email)
        btnSave = findViewById(R.id.btn_save_profile)
        btnShowQR = findViewById(R.id.btn_show_qr)
        btnChangePassword = findViewById(R.id.btn_change_password)
        btnDeleteAccount = findViewById(R.id.btn_delete_account)

        val currentUser = auth.currentUser
        if (currentUser != null) {
            tvEmail.text = "Correo: ${currentUser.email}"

            // Cargar datos del usuario desde Firestore
            db.collection("usuarios").document(currentUser.uid).get()
                .addOnSuccessListener { document ->
                    if (document.exists()) {
                        etFullName.setText(document.getString("fullName") ?: "")
                        etPhone.setText(document.getString("phone") ?: "")

                        // Cargar imagen si existe
                        val fotoUrl = document.getString("fotoUrl")
                        if (!fotoUrl.isNullOrEmpty()) {
                            Glide.with(this)
                                .load(fotoUrl)
                                .placeholder(R.drawable.ic_person)
                                .into(imgProfile)
                        }
                    }
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Error al cargar perfil", Toast.LENGTH_SHORT).show()
                }
        }

        // --- Clic para seleccionar imagen ---
        imgProfile.setOnClickListener {
            val intent = Intent(Intent.ACTION_PICK)
            intent.type = "image/*"
            startActivityForResult(intent, PICK_IMAGE_REQUEST)
        }

        // --- Guardar cambios ---
        btnSave.setOnClickListener {
            val nombre = etFullName.text.toString().trim()
            val telefono = etPhone.text.toString().trim()

            if (nombre.isEmpty() || telefono.isEmpty()) {
                Toast.makeText(this, "Completa todos los campos", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val userId = currentUser?.uid ?: return@setOnClickListener

            val updates = mapOf(
                "fullName" to nombre,
                "phone" to telefono
            )

            db.collection("usuarios").document(userId).update(updates)
                .addOnSuccessListener {
                    Toast.makeText(this, "Cambios guardados correctamente", Toast.LENGTH_SHORT).show()

                    // Regresa a Configuración
                    val intent = Intent(this, MainActivity::class.java)
                    intent.putExtra("openFragment", "config")
                    startActivity(intent)
                    finish()
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Error al guardar cambios", Toast.LENGTH_SHORT).show()
                }
        }

        // --- Mostrar código QR ---
        btnShowQR.setOnClickListener {
            val intent = Intent(this, GenerateQrActivity::class.java)
            startActivity(intent)
        }

        // --- Cambiar contraseña ---
        btnChangePassword.setOnClickListener {
            val email = currentUser?.email
            if (email.isNullOrEmpty()) {
                Toast.makeText(this, "No se encontró el correo del usuario", Toast.LENGTH_SHORT).show()
            } else {
                auth.sendPasswordResetEmail(email)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Se envió un correo para restablecer tu contraseña", Toast.LENGTH_LONG).show()
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "Error al enviar correo de restablecimiento", Toast.LENGTH_SHORT).show()
                    }
            }
        }

        // --- Eliminar cuenta ---
        btnDeleteAccount.setOnClickListener {
            val user = auth.currentUser
            if (user == null) {
                Toast.makeText(this, "No hay usuario autenticado", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            AlertDialog.Builder(this)
                .setTitle("Eliminar cuenta")
                .setMessage("¿Seguro que deseas eliminar tu cuenta? Esta acción no se puede deshacer.")
                .setPositiveButton("Sí, eliminar") { _, _ ->
                    val userId = user.uid

                    // 1. Elimina el documento en Firestore
                    db.collection("usuarios").document(userId).delete()
                        .addOnSuccessListener {
                            // 2. Elimina la cuenta en Firebase Auth
                            user.delete()
                                .addOnSuccessListener {
                                    Toast.makeText(this, "Cuenta eliminada correctamente", Toast.LENGTH_SHORT).show()
                                    val intent = Intent(this, LoginActivity::class.java)
                                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                                    startActivity(intent)
                                    finish()
                                }
                                .addOnFailureListener {
                                    Toast.makeText(this, "Error al eliminar usuario", Toast.LENGTH_SHORT).show()
                                }
                        }
                        .addOnFailureListener {
                            Toast.makeText(this, "Error al eliminar datos del usuario", Toast.LENGTH_SHORT).show()
                        }
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }
    }

    // --- Capturar imagen seleccionada ---
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null && data.data != null) {
            imageUri = data.data
            imgProfile.setImageURI(imageUri)
            uploadImageToFirebase()
        }
    }

    // --- Subir imagen a Firebase Storage ---
    private fun uploadImageToFirebase() {
        val userId = auth.currentUser?.uid ?: return
        val storageRef = storage.reference.child("profile_images/$userId.jpg")

        val uploadTask = imageUri?.let { storageRef.putFile(it) }

        uploadTask?.addOnSuccessListener {
            storageRef.downloadUrl.addOnSuccessListener { uri ->
                val photoUrl = uri.toString()

                // Guardar URL en Firestore
                db.collection("usuarios").document(userId)
                    .update("fotoUrl", photoUrl)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Foto actualizada correctamente", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "Error al guardar la foto", Toast.LENGTH_SHORT).show()
                    }
            }
        }?.addOnFailureListener {
            Toast.makeText(this, "Error al subir la imagen", Toast.LENGTH_SHORT).show()
        }
    }
}
