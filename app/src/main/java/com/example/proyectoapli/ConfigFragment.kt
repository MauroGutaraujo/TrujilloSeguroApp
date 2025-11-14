package com.example.proyectoapli

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ConfigFragment : Fragment() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var imgProfile: ImageView
    private lateinit var tvUserNameEmail: TextView
    private lateinit var llProfileInfo: LinearLayout
    private lateinit var tvTrustCircles: TextView
    private lateinit var tvNotifications: TextView
    private lateinit var tvSafeRouteSettings: TextView
    private lateinit var btnLogout: Button

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_config, container, false)

        // Inicializaciones
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        // Referencias del layout
        imgProfile = view.findViewById(R.id.img_profile)
        tvUserNameEmail = view.findViewById(R.id.tv_user_name_email)
        llProfileInfo = view.findViewById(R.id.ll_profile_info)
        tvTrustCircles = view.findViewById(R.id.tv_trust_circles)
        tvNotifications = view.findViewById(R.id.tv_notifications)
        tvSafeRouteSettings = view.findViewById(R.id.tv_safe_route_settings)
        btnLogout = view.findViewById(R.id.btn_logout)

        // Mostrar correo actual
        tvUserNameEmail.text = auth.currentUser?.email ?: "Error de sesión"

        // 👉 Abrir Edición de perfil
        llProfileInfo.setOnClickListener {
            startActivity(Intent(requireActivity(), EditProfileActivity::class.java))
        }

        // 👉 Abrir Círculos de Confianza
        tvTrustCircles.setOnClickListener {
            startActivity(Intent(requireActivity(), TrustCirclesActivity::class.java))
        }

        // 👉 Abrir Configuración de Notificaciones
        tvNotifications.setOnClickListener {
            startActivity(Intent(requireActivity(), NotificationSettingsActivity::class.java))
        }

        // 👉 Abrir Configuración de Ruta Segura
        tvSafeRouteSettings.setOnClickListener {
            startActivity(Intent(requireActivity(), SafeRouteSettingsActivity::class.java))
        }

        // 👉 Cerrar sesión
        btnLogout.setOnClickListener {
            auth.signOut()
            Toast.makeText(requireContext(), "Sesión cerrada", Toast.LENGTH_SHORT).show()
            val i = Intent(requireActivity(), LoginActivity::class.java)
            i.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(i)
            requireActivity().finish()
        }

        return view
    }
}
