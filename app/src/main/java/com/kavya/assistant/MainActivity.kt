package com.kavya.assistant

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.provider.Settings
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.RecognitionListener
import android.content.pm.PackageManager
import android.Manifest
import android.widget.*
import android.view.Gravity
import android.graphics.Color

class MainActivity : Activity() {

    private var recognizer: SpeechRecognizer? = null
    private lateinit var status: TextView
    private lateinit var command: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(32, 32, 32, 32)
            setBackgroundColor(Color.rgb(18, 18, 24))
        }

        val title = TextView(this).apply {
            text = "KAVYA AI"
            textSize = 32f
            setTextColor(Color.WHITE)
        }

        status = TextView(this).apply {
            text = "Offline Assistant Ready"
            textSize = 18f
            setTextColor(Color.LTGRAY)
        }

        command = EditText(this).apply {
            hint = "अपना आदेश लिखें"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
        }

        val mic = Button(this).apply {
            text = "बोलकर आदेश दें"
            setOnClickListener { listen() }
        }

        val run = Button(this).apply {
            text = "Start"
            setOnClickListener {
                execute(command.text.toString())
            }
        }

        val permission = Button(this).apply {
            text = "Enable Phone Control"
            setOnClickListener {
                startActivity(Intent(
                    Settings.ACTION_ACCESSIBILITY_SETTINGS
                ))
            }
        }

        val stop = Button(this).apply {
            text = "STOP"
            setOnClickListener {
                recognizer?.cancel()
                status.text = "Stopped"
            }
        }

        layout.addView(title)
        layout.addView(status)
        layout.addView(command)
        layout.addView(mic)
        layout.addView(run)
        layout.addView(permission)
        layout.addView(stop)

        setContentView(layout)
    }

    override fun onResume() {
        super.onResume()
        if (::status.isInitialized) {
            status.text =
                if (KavyaAccessibilityService.instance != null)
                    "Phone Control Connected"
                else
                    "Enable Phone Control"
        }
    }

    private fun listen() {
        if (checkSelfPermission(
                Manifest.permission.RECORD_AUDIO
            ) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                arrayOf(Manifest.permission.RECORD_AUDIO), 1
            )
            return
        }

        if (android.os.Build.VERSION.SDK_INT < 31 ||
            !SpeechRecognizer.isOnDeviceRecognitionAvailable(this)) {
            status.text = "Offline voice unavailable. Type command."
            return
        }

        recognizer?.destroy()
        recognizer = SpeechRecognizer
            .createOnDeviceSpeechRecognizer(this)

        recognizer?.setRecognitionListener(
            object : RecognitionListener {
                override fun onReadyForSpeech(p: Bundle?) {
                    status.text = "Listening..."
                }

                override fun onResults(results: Bundle?) {
                    val words = results?.getStringArrayList(
                        SpeechRecognizer.RESULTS_RECOGNITION
                    )?.firstOrNull() ?: return

                    command.setText(words)
                    execute(words)
                }

                override fun onError(error: Int) {
                    status.text = "Voice error. Try typing."
                }

                override fun onBeginningOfSpeech() {}
                override fun onEndOfSpeech() {}
                override fun onRmsChanged(value: Float) {}
                override fun onBufferReceived(data: ByteArray?) {}
                override fun onPartialResults(p: Bundle?) {}
                override fun onEvent(type: Int, p: Bundle?) {}
            }
        )

        val intent = Intent(
            RecognizerIntent.ACTION_RECOGNIZE_SPEECH
        ).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        }

        recognizer?.startListening(intent)
    }

    private fun execute(text: String) {
        val input = text.trim().lowercase()

        when {
            input.contains("stop") ||
            input.contains("रुको") -> {
                recognizer?.cancel()
                status.text = "Stopped"
            }

            input.contains("control status") ||
            input.contains("कंट्रोल") -> {
                status.text =
                    if (KavyaAccessibilityService.instance != null)
                        "Phone Control Connected"
                    else
                        "Enable Phone Control First"
            }

            input.contains("prisma") ||
            input.contains("प्रिज्मा") ||
            input.contains("प्रिस्मा") -> {
                openPrisma()
            }

            else -> {
                status.text = "Command not supported yet"
            }
        }
    }

    private fun openPrisma() {
        val apps = packageManager.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }, 0
        )

        val app = apps.firstOrNull {
            it.loadLabel(packageManager)
                .toString().contains("Prisma", true)
        }

        val launch = app?.let {
            packageManager.getLaunchIntentForPackage(
                it.activityInfo.packageName
            )
        }

        if (launch != null) {
            status.text = "Opening Prisma 3D"
            startActivity(launch)
        } else {
            status.text = "Prisma 3D not found"
        }
    }

    override fun onDestroy() {
        recognizer?.destroy()
        super.onDestroy()
    }
}
