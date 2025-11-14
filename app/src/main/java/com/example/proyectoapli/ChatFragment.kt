package com.example.proyectoapli

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageButton
import android.widget.PopupMenu
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.proyectoapli.models.Message
import com.google.android.gms.location.LocationServices
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.google.firebase.storage.FirebaseStorage
import java.io.File

class ChatFragment : Fragment() {

    private val TAG = "ChatFragment"

    // UI
    private lateinit var rvChat: RecyclerView
    private lateinit var etMessageInput: EditText
    private lateinit var btnSend: ImageButton
    private lateinit var btnQuickReport: ImageButton
    private lateinit var btnAttach: ImageButton

    // Firebase
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private var chatListener: ListenerRegistration? = null

    // Adapter
    private lateinit var messageAdapter: MessageAdapter
    private val messagesList = mutableListOf<Message>()

    // Caché de nombre de usuario
    private var cachedDisplayName: String = "Usuario"

    // URIs para foto / video
    private var photoUri: Uri? = null
    private var videoUri: Uri? = null

    // ----------- SELECTORES / LAUNCHERS -----------

    // Galería de imágenes
    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            enviarImagenAFirebase(uri)
        } else {
            Toast.makeText(context, "No se seleccionó ninguna imagen.", Toast.LENGTH_SHORT).show()
        }
    }

    // Cámara de fotos
    private val takePhotoLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && photoUri != null) {
            enviarImagenAFirebase(photoUri!!)
        }
    }

    // Cámara de video
    private val recordVideoLauncher = registerForActivityResult(
        ActivityResultContracts.CaptureVideo()
    ) { success ->
        if (success && videoUri != null) {
            enviarVideoAFirebase(videoUri!!)
        }
    }

    // ------------------------------------------------

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_chat_comunitario, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Firebase
        auth = Firebase.auth
        db = Firebase.firestore

        val currentUserId = auth.currentUser?.uid
        if (currentUserId == null) {
            Toast.makeText(
                context,
                "Debe iniciar sesión para acceder al chat.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        // Obtener nombre del usuario
        db.collection("usuarios").document(currentUserId).get()
            .addOnSuccessListener { doc ->
                val nameFromProfile = doc.getString("fullName")
                if (!nameFromProfile.isNullOrEmpty()) {
                    cachedDisplayName = nameFromProfile
                    Log.d(TAG, "Nombre del usuario cargado: $cachedDisplayName")
                } else {
                    Log.w(TAG, "No se encontró 'fullName' en el perfil.")
                }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Error al obtener nombre del usuario", e)
            }

        // Vistas
        rvChat = view.findViewById(R.id.chat_recycler_view)
        etMessageInput = view.findViewById(R.id.et_message_input)
        btnSend = view.findViewById(R.id.btn_send)
        btnQuickReport = view.findViewById(R.id.btn_quick_report)
        btnAttach = view.findViewById(R.id.btn_attach)

        // RecyclerView
        messageAdapter = MessageAdapter(messagesList, currentUserId)
        rvChat.layoutManager = LinearLayoutManager(context).apply { stackFromEnd = true }
        rvChat.adapter = messageAdapter

        // Listener de mensajes
        listenForMessages()

        // Enviar mensaje de texto
        btnSend.setOnClickListener {
            val texto = etMessageInput.text.toString().trim()
            if (texto.isNotEmpty()) {
                enviarMensaje(texto)  // tipo "texto" por defecto
            }
        }

        // Menú de adjuntos
        btnAttach.setOnClickListener { mostrarMenuAdjuntos(it) }

        // Menú de reportes rápidos
        btnQuickReport.setOnClickListener { mostrarDialogoReporte() }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        chatListener?.remove()
    }

    // ------------------------------------------------
    //  MENSAJES GENERALES
    // ------------------------------------------------

    /**
     * Envía un mensaje al chat.
     *
     * @param texto      Contenido principal del mensaje (para texto). Puede ir vacío para imagen/video/ubicación.
     * @param tipo       "texto", "imagen", "video", "ubicacion", "urgente", etc.
     * @param extraData  Campos adicionales (imagenUrl, videoUrl, latitud, longitud, etc.)
     */
    private fun enviarMensaje(
        texto: String,
        tipo: String = "texto",
        extraData: Map<String, Any?> = emptyMap()
    ) {
        val user = auth.currentUser
        if (user == null) {
            Toast.makeText(context, "Usuario no autenticado", Toast.LENGTH_SHORT).show()
            return
        }

        val data = hashMapOf<String, Any?>(
            "mensaje" to texto,
            "tipo" to tipo,
            "usuario_uid" to user.uid,
            "usuario_nombre" to cachedDisplayName,
            "fecha_envio" to FieldValue.serverTimestamp()
        )

        // Agregar extraData (solo los que no son null)
        extraData.forEach { (k, v) ->
            if (v != null) data[k] = v
        }

        db.collection("chat_comunitario")
            .add(data)
            .addOnSuccessListener {
                if (tipo == "texto") {
                    etMessageInput.setText("")
                }
            }
            .addOnFailureListener {
                Toast.makeText(context, "Error al enviar mensaje", Toast.LENGTH_SHORT).show()
            }
    }

    // Escuchar mensajes en tiempo real
    private fun listenForMessages() {
        chatListener = db.collection("chat_comunitario")
            .orderBy("fecha_envio", Query.Direction.ASCENDING)
            .limitToLast(50)
            .addSnapshotListener { snapshots, e ->
                if (e != null) {
                    Log.w(TAG, "Error al escuchar mensajes", e)
                    return@addSnapshotListener
                }

                if (snapshots != null) {
                    val newMessages = snapshots.toObjects(Message::class.java)
                    messagesList.clear()
                    messagesList.addAll(newMessages)
                    messageAdapter.notifyDataSetChanged()
                    if (messagesList.isNotEmpty()) {
                        rvChat.scrollToPosition(messagesList.size - 1)
                    }
                }
            }
    }

    // ------------------------------------------------
    //  REPORTES
    // ------------------------------------------------

    private fun mostrarDialogoReporte() {
        val opciones = arrayOf(
            "Reporte detallado (NO urgente)",
            "Alerta rápida 911 (URGENTE)"
        )

        AlertDialog.Builder(requireContext())
            .setTitle("¿Qué deseas hacer?")
            .setItems(opciones) { _, which ->
                when (which) {
                    0 -> abrirReporteDetallado()
                    1 -> abrirAlertaEmergencia()
                }
            }
            .show()
    }

    private fun abrirReporteDetallado() {
        val intent = Intent(requireContext(), ReportDetailActivity::class.java)
        startActivity(intent)
    }

    private fun abrirAlertaEmergencia() {
        val intent = Intent(requireContext(), EmergencyReportActivity::class.java)
        startActivity(intent)
    }

    // ------------------------------------------------
    //  MENÚ DE ADJUNTOS
    // ------------------------------------------------

    private fun mostrarMenuAdjuntos(anchor: View) {
        val popup = PopupMenu(requireContext(), anchor)
        popup.menuInflater.inflate(R.menu.menu_adjuntos, popup.menu)

        popup.setOnMenuItemClickListener { menuItem ->
            when (menuItem.itemId) {
                R.id.action_camera -> {
                    abrirCamara()
                    true
                }

                R.id.action_gallery -> {
                    pickImageLauncher.launch("image/*")
                    true
                }

                R.id.action_video -> {
                    grabarVideo()
                    true
                }

                R.id.action_location -> {
                    enviarUbicacion()
                    true
                }

                else -> false
            }
        }

        popup.show()
    }

    // ------------------------------------------------
    //  IMÁGENES
    // ------------------------------------------------

    private fun enviarImagenAFirebase(uri: Uri) {
        val user = auth.currentUser ?: return
        val storageRef = FirebaseStorage.getInstance().reference
        val fileRef = storageRef.child("chat_imagenes/${System.currentTimeMillis()}.jpg")

        fileRef.putFile(uri)
            .addOnSuccessListener {
                fileRef.downloadUrl.addOnSuccessListener { downloadUrl ->

                    val mensajeData = hashMapOf(
                        "mensaje" to "",
                        "imagenUrl" to downloadUrl.toString(),
                        "tipo" to "imagen",
                        "usuario_uid" to user.uid,
                        "usuario_nombre" to cachedDisplayName,
                        "fecha_envio" to FieldValue.serverTimestamp()
                    )

                    db.collection("chat_comunitario").add(mensajeData)
                }
            }
    }


    private fun abrirCamara() {
        val imageFile = File(requireContext().cacheDir, "foto_${System.currentTimeMillis()}.jpg")
        photoUri = FileProvider.getUriForFile(
            requireContext(),
            "${requireContext().packageName}.provider",
            imageFile
        )
        takePhotoLauncher.launch(photoUri)
    }

    // ------------------------------------------------
    //  VIDEO
    // ------------------------------------------------

    private fun enviarVideoAFirebase(uri: Uri) {
        val user = auth.currentUser ?: return
        val storageRef = FirebaseStorage.getInstance().reference
        val fileRef = storageRef.child("chat_videos/${System.currentTimeMillis()}.mp4")

        Toast.makeText(context, "Subiendo video...", Toast.LENGTH_LONG).show()

        fileRef.putFile(uri)
            .addOnSuccessListener {
                fileRef.downloadUrl.addOnSuccessListener { downloadUrl ->
                    enviarMensaje(
                        texto = "",
                        tipo = "video",
                        extraData = mapOf(
                            "videoUrl" to downloadUrl.toString()
                            // Si luego quieres miniatura: "videoThumbnail" a otra URL
                        )
                    )
                }
            }
            .addOnFailureListener {
                Toast.makeText(context, "Error al subir el video", Toast.LENGTH_SHORT).show()
            }
    }

    private fun grabarVideo() {
        val videoFile = File(requireContext().cacheDir, "video_${System.currentTimeMillis()}.mp4")
        videoUri = FileProvider.getUriForFile(
            requireContext(),
            "${requireContext().packageName}.provider",
            videoFile
        )
        recordVideoLauncher.launch(videoUri)
    }

    // ------------------------------------------------
    //  UBICACIÓN
    // ------------------------------------------------

    @SuppressLint("MissingPermission")
    private fun enviarUbicacion() {
        val fused = LocationServices.getFusedLocationProviderClient(requireContext())

        fused.lastLocation.addOnSuccessListener { loc ->
            if (loc != null) {
                enviarMensaje(
                    texto = "",
                    tipo = "ubicacion",
                    extraData = mapOf(
                        "latitud" to loc.latitude,
                        "longitud" to loc.longitude
                    )
                )
            } else {
                Toast.makeText(context, "No se pudo obtener la ubicación", Toast.LENGTH_SHORT).show()
            }
        }.addOnFailureListener {
            Toast.makeText(context, "Error al obtener la ubicación", Toast.LENGTH_SHORT).show()
        }
    }
}
