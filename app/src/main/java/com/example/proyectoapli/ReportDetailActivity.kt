package com.example.proyectoapli

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.net.Uri
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import java.text.SimpleDateFormat
import java.util.*
import android.util.Log

class ReportDetailActivity : AppCompatActivity() {

    private lateinit var etDescription: EditText
    private lateinit var tvCurrentLocation: TextView
    private lateinit var btnAddPhoto: Button
    private lateinit var btnSubmitReport: Button

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private val storage = FirebaseStorage.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private val selectedUris = mutableListOf<Uri>()
    private var currentLat: Double? = null
    private var currentLon: Double? = null
    private var currentAddress: String? = null

    companion object {
        private const val REQUEST_CODE_PICK_MEDIA = 1001
        private const val REQUEST_LOCATION_PERMISSION = 1002
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_report_detail)

        etDescription = findViewById(R.id.et_description)
        tvCurrentLocation = findViewById(R.id.tv_current_location)
        btnAddPhoto = findViewById(R.id.btn_add_photo)
        btnSubmitReport = findViewById(R.id.btn_submit_report)
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        // Obtener ubicación actual
        getUserLocation()

        // Botón para añadir fotos/videos
        btnAddPhoto.setOnClickListener {
            val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                type = "*/*"
                putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/*", "video/*"))
                putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            }
            startActivityForResult(Intent.createChooser(intent, "Selecciona fotos o videos"), REQUEST_CODE_PICK_MEDIA)
        }

        // Enviar reporte
        // Dentro de ReportDetailActivity.kt

// Enviar reporte
        btnSubmitReport.setOnClickListener {
            val description = etDescription.text.toString().trim()
            if (description.isEmpty()) {
                Toast.makeText(this, "Por favor describe el incidente.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val user = auth.currentUser
            if (user == null) {
                Toast.makeText(this, "Usuario no autenticado", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Subir archivos primero
            uploadFilesToStorage(user.uid) { fileUrls ->
                val report = hashMapOf(
                    "detalles" to description,
                    "direccion" to (currentAddress ?: "Ubicación desconocida"),
                    "fecha_hora" to FieldValue.serverTimestamp(),
                    "latitud" to currentLat,
                    "longitud" to currentLon,
                    "usuario_email" to (user.email ?: ""),
                    "usuario_uid" to user.uid,
                    "tipo_incidente" to "Reporte Detallado",
                    "nivel" to "NO_URGENTE",
                    "archivos" to fileUrls
                )

                db.collection("reportes_detallados").add(report)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Reporte enviado correctamente ✅", Toast.LENGTH_LONG).show()

                        // =================================================================
                        // >>>>> AQUÍ VA LA LÓGICA QUE PREGUNTASTE <<<<<
                        // =================================================================
                        // Construimos el mensaje para el chat y llamamos a la función
                        val mensajeParaChat = "🟡 Reporte: $description"
                        enviarAlertaChat("no_urgente", mensajeParaChat)
                        // =================================================================

                        finish() // Cierra la actividad después de que todo fue exitoso
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "Error al enviar reporte", Toast.LENGTH_SHORT).show()
                    }
            }
        }

    }

    // === MÉTODO PARA SUBIR ARCHIVOS A FIREBASE STORAGE ===
    private fun uploadFilesToStorage(userId: String, onComplete: (List<String>) -> Unit) {
        if (selectedUris.isEmpty()) {
            onComplete(emptyList())
            return
        }

        val storageRef = storage.reference.child("reportes_detallados/$userId")
        val urls = mutableListOf<String>()
        var uploadedCount = 0

        for (uri in selectedUris) {
            val fileName = "${UUID.randomUUID()}"
            val fileRef = storageRef.child(fileName)
            fileRef.putFile(uri)
                .continueWithTask { task ->
                    if (!task.isSuccessful) throw task.exception!!
                    fileRef.downloadUrl
                }
                .addOnSuccessListener { downloadUri ->
                    urls.add(downloadUri.toString())
                    uploadedCount++
                    if (uploadedCount == selectedUris.size) {
                        onComplete(urls)
                    }
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Error al subir archivo", Toast.LENGTH_SHORT).show()
                }
        }
    }

    // === MÉTODO PARA OBTENER UBICACIÓN DEL USUARIO ===
    private fun getUserLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                REQUEST_LOCATION_PERMISSION
            )
            return
        }

        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                currentLat = location.latitude
                currentLon = location.longitude
                val geocoder = Geocoder(this, Locale.getDefault())
                val addressList = geocoder.getFromLocation(location.latitude, location.longitude, 1)
                currentAddress = addressList?.firstOrNull()?.getAddressLine(0)
                tvCurrentLocation.text = currentAddress ?: "Ubicación detectada"
            } else {
                tvCurrentLocation.text = "No se pudo obtener la ubicación"
            }
        }
    }

    // === RESULTADO DE SELECCIÓN DE ARCHIVOS ===
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CODE_PICK_MEDIA && resultCode == Activity.RESULT_OK) {
            selectedUris.clear()
            data?.clipData?.let { clip ->
                for (i in 0 until clip.itemCount) {
                    selectedUris.add(clip.getItemAt(i).uri)
                }
            } ?: data?.data?.let { uri ->
                selectedUris.add(uri)
            }
            Toast.makeText(this, "${selectedUris.size} archivo(s) seleccionado(s)", Toast.LENGTH_SHORT).show()
        }
    }

    private fun enviarAlertaChat(tipo: String, descripcion: String) {
        val user = FirebaseAuth.getInstance().currentUser ?: return
        val userName = user.displayName ?: "Usuario"

        val data = hashMapOf(
            "mensaje" to descripcion,
            "tipo" to tipo,  // "urgente" o "no_urgente"
            "usuario_uid" to user.uid,
            "usuario_nombre" to userName,
            "fecha_envio" to FieldValue.serverTimestamp()
        )

        FirebaseFirestore.getInstance()
            .collection("chat_comunitario")
            .add(data)
            .addOnSuccessListener {
                Log.d("CHAT", "Reporte enviado al chat automáticamente")
            }
            .addOnFailureListener {
                Log.e("CHAT", "Error al enviar reporte al chat", it)
            }
    }


    // === PERMISOS ===
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_LOCATION_PERMISSION &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            getUserLocation()
        } else {
            Toast.makeText(this, "Permiso de ubicación denegado", Toast.LENGTH_SHORT).show()
        }
    }
}
