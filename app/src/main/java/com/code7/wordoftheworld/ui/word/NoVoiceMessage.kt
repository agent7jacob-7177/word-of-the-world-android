package com.code7.wordoftheworld.ui.word

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.R
import com.code7.wordoftheworld.domain.Voice

private object NoVoice {
    const val BACKGROUND_ALPHA = 0.18f
}

internal object VoiceSettings {
    /** Android's text-to-speech settings screen, where the user can download a voice for a language. */
    const val ACTION = "com.android.settings.TTS_SETTINGS"
}

/**
 * What the Listen button does. With [Voice.Missing] a tap only reveals the no-voice message; otherwise it calls the
 * real pronounce action.
 */
internal class ListenState(
    private val voice: Voice,
) {
    var showNoVoice by mutableStateOf(false)
        private set

    val speaks: Boolean get() = voice != Voice.Missing

    fun listen(onPronounce: () -> Unit) {
        if (speaks) onPronounce() else showNoVoice = true
    }
}

/** Reset when the word or its voice changes, so a voice installed meanwhile clears the message. */
@Composable
internal fun rememberListenState(
    wordId: String,
    voice: Voice,
): ListenState = remember(wordId, voice) { ListenState(voice) }

/** The label under the Listen button: who speaks, or, after a tap with no voice, how to get one. */
@Composable
internal fun ListenNote(
    voice: Voice,
    state: ListenState,
    languageName: String,
    modifier: Modifier = Modifier,
) {
    if (voice != Voice.Missing) {
        VoiceLabel(voice, modifier)
    } else if (state.showNoVoice) {
        NoVoiceMessage(languageName, rememberVoiceSettings(), modifier)
    }
}

/**
 * Opens the text-to-speech settings, or null when nothing on this phone handles [VoiceSettings.ACTION] (the message
 * then has no action).
 */
@Composable
internal fun rememberVoiceSettings(): (() -> Unit)? {
    val context = LocalContext.current
    return remember(context) { voiceSettingsLauncher(context) }
}

internal fun voiceSettingsLauncher(context: Context): (() -> Unit)? {
    val intent = Intent(VoiceSettings.ACTION)
    if (context !is android.app.Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return if (intent.resolveActivity(context.packageManager) != null) {
        { context.startActivity(intent) }
    } else {
        null
    }
}

/** "No voice for Japanese on this phone." on the continent gradient, with an optional "Install a voice" action. */
@Composable
internal fun NoVoiceMessage(
    languageName: String,
    onInstallVoice: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier.padding(top = 4.dp),
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = NoVoice.BACKGROUND_ALPHA),
        contentColor = Color.White,
    ) {
        Column(
            Modifier
                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = if (onInstallVoice == null) 8.dp else 0.dp)
                .semantics(mergeDescendants = false) { liveRegion = LiveRegionMode.Polite },
        ) {
            Text(
                stringResource(R.string.listen_no_voice, languageName),
                Modifier.padding(end = 8.dp),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            )
            onInstallVoice?.let {
                TextButton(
                    onClick = it,
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                ) {
                    Text(
                        stringResource(R.string.listen_install_voice),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }
}
