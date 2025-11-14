package com.example.proyectoapli

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions

class ScanQrActivity : AppCompatActivity() {

    private val launcher = registerForActivityResult(ScanContract()) { result ->
        if (result.contents != null) {
            val data = Intent().apply { putExtra("qr_payload", result.contents) }
            setResult(Activity.RESULT_OK, data)
        } else {
            setResult(Activity.RESULT_CANCELED)
        }
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val options = ScanOptions().apply {
            setDesiredBarcodeFormats(ScanOptions.QR_CODE)
            setPrompt("Apunta al código QR")
            setBeepEnabled(true)
            setOrientationLocked(true)
            setCameraId(0)
        }
        launcher.launch(options)
    }
}
