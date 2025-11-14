package com.example.proyectoapli

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.floatingactionbutton.FloatingActionButton

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val bottomNav: BottomNavigationView = findViewById(R.id.bottom_navigation)
        val btnEmergency: FloatingActionButton = findViewById(R.id.btn_emergency)

        // Fragment inicial (Home)
        replaceFragment(ReportsFragment())

        // Si vienes de EditProfileActivity y quieres abrir Config de frente
        if (intent.getStringExtra("openFragment") == "config") {
            replaceFragment(ConfigFragment())
            bottomNav.selectedItemId = R.id.nav_config
        }

        // --- Navegación inferior ---
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    replaceFragment(ReportsFragment())
                    btnEmergency.show() // 👈 Mostrar botón
                    true
                }
                R.id.nav_reports -> {
                    startActivity(Intent(this, ReportDetailActivity::class.java))
                    btnEmergency.show() // 👈 Mostrar botón
                    false
                }
                R.id.nav_chat -> {
                    replaceFragment(ChatFragment())
                    btnEmergency.hide() // 👈 Ocultar botón cuando estás en el chat
                    true
                }
                R.id.nav_config -> {
                    replaceFragment(ConfigFragment())
                    btnEmergency.show() // 👈 Mostrar botón en configuración
                    true
                }
                else -> false
            }
        }

        // --- Botón de Emergencia (flotante) ---
        btnEmergency.setOnClickListener {
            val intent = Intent(this, EmergencyReportActivity::class.java)
            startActivity(intent)
        }
    }

    private fun replaceFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }
}
