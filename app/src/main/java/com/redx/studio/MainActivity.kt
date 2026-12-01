package com.redx.studio

import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.Button
import android.widget.EditText
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: SharedPreferences
    private lateinit var tvStatus: TextView
    private lateinit var tvPickedMedia: TextView
    private lateinit var tvChatHistory: TextView
    private lateinit var svChat: ScrollView
    private lateinit var etChatInput: EditText

    private var pickedMediaUri: Uri? = null
    private var activeMode: String = "Animation"

    private val mediaPicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            pickedMediaUri = uri
            prefs.edit().putString("last_media_uri", uri.toString()).apply()
            updateMediaLabel()
            appendChat("REDX", "गैलरी से मीडिया जुड़ गया। अब '$activeMode' के लिए मैसेज या स्क्रिप्ट भेजें।")
        }
    }

    private val voiceLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()?.trim().orEmpty()
            if (spoken.isNotEmpty()) {
                etChatInput.setText(spoken)
                handleUserPrompt(spoken)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = getSharedPreferences("redx_studio_prefs", MODE_PRIVATE)
        activeMode = prefs.getString("active_mode", "Animation") ?: "Animation"

        tvStatus = findViewById(R.id.tvStatus)
        tvPickedMedia = findViewById(R.id.tvPickedMedia)
        tvChatHistory = findViewById(R.id.tvChatHistory)
        svChat = findViewById(R.id.svChat)
        etChatInput = findViewById(R.id.etChatInput)

        val btnAnim = findViewById<Button>(R.id.btnToolAnimation)
        val btnEdit = findViewById<Button>(R.id.btnToolEdit)
        val btnVoice = findViewById<Button>(R.id.btnToolVoice)
        val btnPlus = findViewById<Button>(R.id.btnPlusMedia)
        val btnMic = findViewById<Button>(R.id.btnMic)
        val btnSend = findViewById<Button>(R.id.btnSend)

        val savedChat = prefs.getString("chat_history", null)
        if (!savedChat.isNullOrBlank()) {
            tvChatHistory.text = savedChat
        }
        val savedUri = prefs.getString("last_media_uri", null)
        if (!savedUri.isNullOrBlank()) {
            pickedMediaUri = Uri.parse(savedUri)
        }
        updateMediaLabel()
        updateStatusBanner()

        btnAnim.setOnClickListener {
            activeMode = "Animation"
            prefs.edit().putString("active_mode", activeMode).apply()
            updateStatusBanner()
            appendChat("REDX", "मोड बदला: स्क्रिप्ट से एनीमेशन वीडियो बनाना चालू।")
        }

        btnEdit.setOnClickListener {
            activeMode = "Edit Video"
            prefs.edit().putString("active_mode", activeMode).apply()
            updateStatusBanner()
            appendChat("REDX", "मोड बदला: गैलरी वीडियो एडिटिंग चालू। + से वीडियो चुनें या निर्देश दें।")
        }

        btnVoice.setOnClickListener {
            activeMode = "Voice Dub"
            prefs.edit().putString("active_mode", activeMode).apply()
            updateStatusBanner()
            appendChat("REDX", "मोड बदला: वॉयस डबिंग और ऑडियो सिंक चालू।")
        }

        btnPlus.setOnClickListener {
            mediaPicker.launch("*/*")
        }

        btnMic.setOnClickListener {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale("hi", "IN"))
                putExtra(RecognizerIntent.EXTRA_PROMPT, "REDX को बोलकर बताएं...")
            }
            try {
                voiceLauncher.launch(intent)
            } catch (_: Exception) {
                appendChat("REDX", "इस फ़ोन में वॉइस इनपुट उपलब्ध नहीं है, कृपया मैसेज टाइप करें।")
            }
        }

        btnSend.setOnClickListener {
            val text = etChatInput.text.toString().trim()
            if (text.isNotEmpty()) {
                etChatInput.setText("")
                handleUserPrompt(text)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        prefs.edit().putBoolean("bg_worker_active", true).apply()
        tvStatus.text = "Background Worker Active • गेम खेलते समय भी डेटा सुरक्षित"
    }

    override fun onResume() {
        super.onResume()
        updateStatusBanner()
    }

    private fun updateStatusBanner() {
        val bgState = if (prefs.getBoolean("bg_worker_active", false)) "BG Active" else "Ready"
        tvStatus.text = "Mode: $activeMode • $bgState • डेटा सुरक्षित"
    }

    private fun updateMediaLabel() {
        val label = pickedMediaUri?.lastPathSegment ?: "None"
        tvPickedMedia.text = "Attached: $label"
    }

    private fun handleUserPrompt(prompt: String) {
        appendChat("ओम", prompt)

        val lower = prompt.lowercase()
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
            else -> "talk"
        }
        val mediaNote = if (pickedMediaUri != null) "मीडिया अटैच्ड" else "बिना मीडिया"
        val reply = "REDX [$activeMode | $mediaNote]: सीन तैयार — मूड=$mood, एक्शन=$action। बैक जाने या गेम खेलने पर भी यह प्लान और डेटा सेव रहेगा।"
        appendChat("REDX", reply)
    }

    private fun appendChat(sender: String, message: String) {
        val current = tvChatHistory.text.toString()
        val updated = if (current.isBlank()) "$sender: $message" else "$current\n\n$sender: $message"
        tvChatHistory.text = updated
        prefs.edit().putString("chat_history", updated).apply()
        svChat.post { svChat.fullScroll(ScrollView.FOCUS_DOWN) }
    }
}
