package com.chuhari.village.ui.components

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.chuhari.village.model.AppLanguage
import com.chuhari.village.model.bi

/**
 * Reusable 🎙️ Hindi / Indian-English Voice Input button ("बोल कर लिखो").
 * Launches Android's built-in Speech Recognizer (no extra runtime permissions needed)
 * and delivers the spoken text directly to any search bar or form field.
 */
@Composable
fun VoiceMicIconButton(
    language: AppLanguage,
    promptHi: String = "बोलिए... (हिंदी या अंग्रेज़ी में)",
    promptEn: String = "Speak now (Hindi or English)...",
    tint: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
    onResult: (String) -> Unit
) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()?.trim().orEmpty()
            if (spoken.isNotBlank()) {
                onResult(spoken)
            }
        }
    }

    IconButton(
        modifier = modifier,
        onClick = {
            val localeTag = if (language == AppLanguage.HINDI) "hi-IN" else "en-IN"
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
                putExtra(RecognizerIntent.EXTRA_PROMPT, bi(promptHi, promptEn).get(language))
            }
            val started = runCatching { launcher.launch(intent) }.isSuccess
            if (!started) {
                Toast.makeText(
                    context,
                    bi("आपके फ़ोन में वॉइस टाइपिंग उपलब्ध नहीं है।", "Voice typing is not available on this phone.").get(language),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    ) {
        Icon(
            imageVector = Icons.Filled.Mic,
            contentDescription = bi("बोल कर लिखें", "Voice Input").get(language),
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
    }
}
