package com.example.proyectoapli

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.proyectoapli.models.TrustContact
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import org.json.JSONObject

class TrustCirclesActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: TrustContactAdapter
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private lateinit var btnAddContact: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_trust_circles)

        recyclerView = findViewById(R.id.rv_trust_contacts)
        btnAddContact = findViewById(R.id.btn_add_contact)

        adapter = TrustContactAdapter()
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        cargarContactos()

        btnAddContact.setOnClickListener {
            mostrarDialogoAgregar()
        }
    }

    private fun cargarContactos() {
        val userId = auth.currentUser?.uid ?: return
        db.collection("usuarios")
            .document(userId)
            .collection("circulos_confianza")
            .orderBy("timestamp")
            .get()
            .addOnSuccessListener { query ->
                val lista = query.documents.mapNotNull { it.toObject(TrustContact::class.java) }
                adapter.submitList(lista)
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al cargar contactos", Toast.LENGTH_SHORT).show()
            }
    }

    private fun mostrarDialogoAgregar() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_contact, null)
        val etNombre = dialogView.findViewById<EditText>(R.id.et_nombre)
        val etTelefono = dialogView.findViewById<EditText>(R.id.et_telefono)
        val etRelacion = dialogView.findViewById<EditText>(R.id.et_relacion)
        val etEmail = dialogView.findViewById<EditText>(R.id.et_email)
        val btnScanQR = dialogView.findViewById<Button>(R.id.btn_scan_qr)

        btnScanQR.setOnClickListener { iniciarEscaneoQR() }

        AlertDialog.Builder(this)
            .setTitle("Añadir Contacto")
            .setView(dialogView)
            .setPositiveButton("Guardar") { _, _ ->
                val nombre = etNombre.text.toString().trim()
                val telefono = etTelefono.text.toString().trim()
                val relacion = etRelacion.text.toString().trim()
                val email = etEmail.text.toString().trim()

                if (nombre.isEmpty() || telefono.isEmpty()) {
                    Toast.makeText(this, "Nombre y teléfono son obligatorios", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                agregarContacto(nombre, telefono, relacion, email)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun agregarContacto(nombre: String, tel: String, relacion: String, email: String) {
        val userId = auth.currentUser?.uid ?: return
        val id = db.collection("x").document().id

        val contacto = TrustContact(
            uid = id,
            nombre = nombre,
            telefono = tel,
            email = email,
            relacion = relacion.ifEmpty { "Confianza" },
            verified = false
        )

        db.collection("usuarios")
            .document(userId)
            .collection("circulos_confianza")
            .document(id)
            .set(contacto)
            .addOnSuccessListener {
                cargarContactos()
                Toast.makeText(this, "Contacto agregado", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error guardando contacto", Toast.LENGTH_SHORT).show()
            }
    }

    // ✅ Nuevo sistema de escaneo QR moderno
    private val qrLauncher = registerForActivityResult(ScanContract()) { result ->
        if (result.contents != null) {
            try {
                val json = JSONObject(result.contents!!)
                val nombre = json.optString("nombre")
                val telefono = json.optString("telefono")
                val email = json.optString("email")

                agregarContacto(nombre, telefono, "Confianza", email)
                Toast.makeText(this, "Contacto añadido desde QR", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this, "QR inválido o incompleto", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(this, "Escaneo cancelado", Toast.LENGTH_SHORT).show()
        }
    }

    private fun iniciarEscaneoQR() {
        val options = ScanOptions()
        options.setPrompt("Escanea el código QR del contacto")
        options.setBeepEnabled(true)
        options.setOrientationLocked(true)
        qrLauncher.launch(options)
    }
}
