package com.redx.studio

import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private var pickedVideoUri: Uri? = null
    private var pickedImageUri: Uri? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val etScript = findViewById<EditText>(R.id.etScript)
        val btnPickVideo = findViewById<Button>(R.id.btnPickVideo)
        val btnPickImage = findViewById<Button>(R.id.btnPickImage)
        val tvPickedMedia = findViewById<TextView>(R.id.tvPickedMedia)
        val btnAnalyze = findViewById<Button>(R.id.btnAnalyze)
        val tvPlanOutput = findViewById<TextView>(R.id.tvPlanOutput)

        fun updateMediaLabel() {
            val v = pickedVideoUri?.lastPathSegment ?: "None"
            val img = pickedImageUri?.lastPathSegment ?: "None"
            tvPickedMedia.text = "Gameplay: $v | Char/World: $img"
        }

        val videoPicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                pickedVideoUri = uri
                updateMediaLabel()
            }
        }

        val imagePicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                pickedImageUri = uri
                updateMediaLabel()
            }
        }

        btnPickVideo.setOnClickListener { videoPicker.launch("video/*") }
        btnPickImage.setOnClickListener { imagePicker.launch("image/*") }

        btnAnalyze.setOnClickListener {
            val raw = etScript.text.toString().trim()
            if (raw.isEmpty()) {
                tvPlanOutput.text = "कृपया पहले स्क्रिप्ट लिखें।"
                return@setOnClickListener
            }
            val lines = raw.lines().filter { it.isNotBlank() }
            val sb = StringBuilder()
            lines.forEachIndexed { idx, line ->
                val lower = line.lowercase()
                val mood = when {
                    listOf("गुस्सा", "मार", "हमला", "दुश्मन", "angry", "war").any { lower.contains(it) } -> "intense"
                    listOf("रो", "दुखी", "सैड", "शांत", "sad", "calm").any { lower.contains(it) } -> "calm"
                    listOf("क्या", "अरे", "shock").any { lower.contains(it) } -> "shocked"
                    else -> "focus"
                }
                val action = when {
                    listOf("बैठ", "sit").any { lower.contains(it) } -> "sit"
                    listOf("भाग", "run").any { lower.contains(it) } -> "run"
                    listOf("मार", "strike").any { lower.contains(it) } -> "strike"
                    listOf("हाथ", "wave").any { lower.contains(it) } -> "wave"
                    listOf("खड़ा", "stand").any { lower.contains(it) } -> "stand"
                    else -> "talk"
                }
                val worldHint = when {
                    listOf("भीड़", "लोग", "crowd").any { lower.contains(it) } -> "crowd_250_300"
                    listOf("घर", "गाड़ी", "कार", "कुत्ता", "बिल्ली", "world").any { lower.contains(it) } -> "world_layers"
                    else -> "scene_default"
                }
                val parts = mutableListOf("hair", "eyes", "brows", "mouth")
                if (mood == "intense" || action == "strike") parts.add("teeth")
                if (mood == "calm") parts.add("sad_layer")

                sb.append("Scene ${idx + 1} | outfit_locked | mood=$mood | act=$action | world=$worldHint | parts=${parts.joinToString(",")}\n  -> $line\n")
            }
            if (pickedVideoUri != null) {
                sb.append("\n[Gameplay Edit]: Boring cut + Slow-Mo + Zoom + Auto-Dub enabled\n")
            }
            tvPlanOutput.text = sb.toString()
        }
    }
}
