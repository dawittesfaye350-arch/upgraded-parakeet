package com.example.jarvis

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.widget.*

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("jarvis", MODE_PRIVATE) }
    private val fields = mutableMapOf<String, EditText>()
    private val reqScreen = 7

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(40, 40, 40, 40) }

        fun field(label: String, key: String, secret: Boolean = false) {
            col.addView(TextView(this).apply { text = label })
            val e = EditText(this).apply {
                setText(prefs.getString(key, ""))
                if (secret) inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            }
            col.addView(e)
            fields[key] = e
        }
        fun button(label: String, action: () -> Unit) {
            col.addView(Button(this).apply { text = label; setOnClickListener { action() } })
        }

        field("Your name", "name")
        field("Anthropic API key (required)", "key", true)
        field("OpenAI API key (pictures, optional)", "oai", true)
        field("Picovoice AccessKey (wake word)", "pico", true)
        field("Speech language: am-ET or en-US", "lang")
        button("Save") { save() }
        button("1. Allow screen viewing") {
            startActivityForResult(getSystemService(MediaProjectionManager::class.java).createScreenCaptureIntent(), reqScreen)
        }
        button("2. Unrestricted battery (important)") {
            startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
        }
        button("3. Start Jarvis") {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        setContentView(ScrollView(this).apply { addView(col) })
    }

    private fun save() {
        prefs.edit().apply { fields.forEach { (k, v) -> putString(k, v.text.toString().trim()) } }.apply()
        Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            save()
            startForegroundService(Intent(this, JarvisService::class.java))
            Toast.makeText(this, "Jarvis is running. Say 'Hey Jarvis'", Toast.LENGTH_LONG).show()
        } else {
            Toast.makeText(this, "Microphone permission is required", Toast.LENGTH_LONG).show()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == reqScreen && resultCode == RESULT_OK && data != null) {
            ScreenGrabber.resultCode = resultCode
            ScreenGrabber.data = data
            Toast.makeText(this, "Screen viewing allowed", Toast.LENGTH_SHORT).show()
        }
    }
}
