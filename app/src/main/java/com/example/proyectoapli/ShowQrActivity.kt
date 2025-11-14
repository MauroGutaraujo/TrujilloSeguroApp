package com.example.proyectoapli

import android.graphics.Bitmap
import android.os.Bundle
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.zxing.BarcodeFormat
import com.google.zxing.WriterException
import com.google.zxing.qrcode.QRCodeWriter
import org.json.JSONObject

class ShowQrActivity : AppCompatActivity() {

    private lateinit var qrImageView: ImageView
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_show_qr)

        qrImageView = findViewById(R.id.iv_qr_code)
        generarCodigoQR()
    }

    private fun generarCodigoQR() {
        val userId = auth.currentUser?.uid ?: return

        db.collection("usuarios").document(userId).get()
            .addOnSuccessListener { doc ->
                val nombre = doc.getString("fullName") ?: "Usuario"
                val telefono = doc.getString("phone") ?: ""
                val email = doc.getString("email") ?: ""

                val json = JSONObject().apply {
                    put("nombre", nombre)
                    put("telefono", telefono)
                    put("email", email)
                }

                val qrCode = crearQR(json.toString())
                qrImageView.setImageBitmap(qrCode)
            }
    }

    private fun crearQR(data: String): Bitmap? {
        return try {
            val writer = QRCodeWriter()
            val bitMatrix = writer.encode(data, BarcodeFormat.QR_CODE, 600, 600)
            val bmp = Bitmap.createBitmap(600, 600, Bitmap.Config.RGB_565)
            for (x in 0 until 600) {
                for (y in 0 until 600) {
                    bmp.setPixel(x, y, if (bitMatrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
                }
            }
            bmp
        } catch (e: WriterException) {
            e.printStackTrace()
            null
        }
    }
}
