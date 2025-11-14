package com.example.proyectoapli

import android.graphics.Bitmap
import android.os.Bundle
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import org.json.JSONObject

class GenerateQrActivity : AppCompatActivity() {

    private lateinit var qrImageView: ImageView
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_generate_qr)

        qrImageView = findViewById(R.id.iv_qr_code)
        generarQR()
    }

    private fun generarQR() {
        val userId = auth.currentUser?.uid ?: return

        db.collection("usuarios").document(userId).get()
            .addOnSuccessListener { doc ->
                val nombre = doc.getString("fullName") ?: "Usuario"
                val telefono = doc.getString("phone") ?: ""
                val email = doc.getString("email") ?: ""

                // 🔹 Empaquetamos los datos en JSON (para que el escáner los entienda)
                val json = JSONObject().apply {
                    put("nombre", nombre)
                    put("telefono", telefono)
                    put("email", email)
                }

                val writer = QRCodeWriter()
                val bitMatrix = writer.encode(json.toString(), BarcodeFormat.QR_CODE, 600, 600)
                val bmp = Bitmap.createBitmap(600, 600, Bitmap.Config.RGB_565)

                for (x in 0 until 600) {
                    for (y in 0 until 600) {
                        bmp.setPixel(x, y, if (bitMatrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
                    }
                }

                qrImageView.setImageBitmap(bmp)
            }
    }
}
