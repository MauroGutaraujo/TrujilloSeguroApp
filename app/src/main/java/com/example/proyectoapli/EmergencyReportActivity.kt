package com.example.proyectoapli

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.google.android.gms.location.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*
import android.util.Log

class EmergencyReportActivity : AppCompatActivity() {

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var tvLocationStatus: TextView
    private lateinit var btnSendAlert: Button
    private lateinit var btnCancel: Button
    private lateinit var spinnerIncident: Spinner
    private lateinit var etDetails: EditText

    private var latitud: Double? = null
    private var longitud: Double? = null
    private var direccion: String = "No disponible"

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_emergency_report)

        tvLocationStatus = findViewById(R.id.tv_location_status)
        btnSendAlert = findViewById(R.id.btn_send_alert)
        btnCancel = findViewById(R.id.btn_cancel)
        spinnerIncident = findViewById(R.id.spinner_incident_type)
        etDetails = findViewById(R.id.et_details_optional)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        obtenerUbicacionActual()
        configurarSpinner()
        configurarBotones()
    }

    private fun configurarSpinner() {
        ArrayAdapter.createFromResource(
            this,
            R.array.incident_types_array,
            android.R.layout.simple_spinner_item
        ).also { adapter ->
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spinnerIncident.adapter = adapter
        }
    }

    private fun configurarBotones() {
        btnSendAlert.setOnClickListener {
            // ... (código que ya tienes para obtener tipo, detalles, fecha, etc.)
            val tipoIncidente = spinnerIncident.selectedItem.toString()
            val detalles = etDetails.text.toString()

            if (latitud == null || longitud == null) {
                Toast.makeText(this, "Esperando ubicación GPS...", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // ... (código para obtener usuario y crear el 'reporte')
            val user = auth.currentUser
            val userEmail = user?.email ?: "Usuario no autenticado"
            val userId = user?.uid ?: "Sin UID"
            val nivel = "URGENTE"

            val reporte = hashMapOf(
                "usuario_email" to userEmail,
                "usuario_uid" to userId,
                "tipo_incidente" to tipoIncidente,
                "detalles" to detalles,
                "fecha_hora" to FieldValue.serverTimestamp(),
                "latitud" to latitud,
                "longitud" to longitud,
                "direccion" to direccion,
                "nivel" to nivel
            )

            db.collection("reportes_detallados")
                .add(reporte)
                .addOnSuccessListener {
                    Toast.makeText(this, "🚨 Emergencia registrada correctamente", Toast.LENGTH_LONG).show()

                    // ======================================================================
                    //  >>>>>  AQUÍ ES DONDE DEBES AÑADIR LA LLAMADA  <<<<<
                    // ======================================================================
                    // Construimos el mensaje para el chat. Usamos el tipo de incidente y los detalles.
                    val mensajeParaChat = "🚨 ALERTA URGENTE: $tipoIncidente. Detalles: $detalles"
                    enviarAlertaChat("urgente", mensajeParaChat)
                    // ======================================================================

                    finish() // Cierra la actividad después de que todo fue exitoso
                }
                .addOnFailureListener { e ->
                    Toast.makeText(this, "Error al guardar: ${e.message}", Toast.LENGTH_LONG).show()
                }
        }

        btnCancel.setOnClickListener {
            Toast.makeText(this, "❌ Alerta cancelada.", Toast.LENGTH_SHORT).show()
            finish()
        }
    }


    // --- UBICACIÓN GPS ---
    @SuppressLint("MissingPermission")
    private fun obtenerUbicacionActual() {
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED &&
            ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ),
                100
            )
            return
        }

        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                latitud = location.latitude
                longitud = location.longitude
                mostrarUbicacion(location.latitude, location.longitude)
            }
        }
    }

    private fun mostrarUbicacion(lat: Double, lon: Double) {
        try {
            val geocoder = Geocoder(this, Locale.getDefault())
            val direcciones = geocoder.getFromLocation(lat, lon, 1)

            direccion = if (!direcciones.isNullOrEmpty()) {
                val d = direcciones[0]
                val ciudad = d.locality ?: ""
                val region = d.adminArea ?: ""
                "$ciudad, $region"
            } else {
                "Coordenadas: $lat, $lon"
            }

            tvLocationStatus.text = "📍 $direccion\nCoordenadas: $lat, $lon"
        } catch (e: Exception) {
            tvLocationStatus.text = "No se pudo obtener la ubicación."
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

}
