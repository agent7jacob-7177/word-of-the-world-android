package com.code7.wordoftheworld.ui.word

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.domain.Voice
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.voice_credit
import com.code7.wordoftheworld.resources.voice_credit_open
import com.code7.wordoftheworld.resources.voice_english
import com.code7.wordoftheworld.resources.voice_native
import com.code7.wordoftheworld.ui.res.stringResource

private object Label {
    const val ALPHA = 0.85f
}

/**
 * Says which voice the "Say it" pill uses, on the continent gradient. A recording shows its credit
 * ("Recorded by <author> · <licence>") and opens its Wikimedia Commons page; the English voice is labelled as an
 * English, synthetic pronunciation.
 */
@Composable
internal fun VoiceLabel(
    voice: Voice,
    modifier: Modifier = Modifier,
) {
    val dim = Color.White.copy(alpha = Label.ALPHA)
    when (voice) {
        is Voice.English -> {
            Text(
                stringResource(Res.string.voice_english),
                modifier,
                color = dim,
                style = MaterialTheme.typography.labelMedium,
            )
        }

        is Voice.Recording -> {
            val uriHandler = LocalUriHandler.current
            val audio = voice.audio
            Column(
                modifier
                    .heightIn(min = 48.dp)
                    .clickable(onClickLabel = stringResource(Res.string.voice_credit_open), role = Role.Button) {
                        uriHandler.openUri(audio.sourceUrl)
                    }.wrapContentHeight(),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    stringResource(Res.string.voice_native),
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    stringResource(Res.string.voice_credit, audio.author, audio.licence),
                    color = dim,
                    style = MaterialTheme.typography.labelSmall.copy(textDecoration = TextDecoration.Underline),
                )
            }
        }
    }
}

/** What the voice says: the English spelling for the English voice, else the word itself (for the wave's timing). */
internal fun Voice.spokenText(word: Word): String =
    when (this) {
        is Voice.English -> text
        is Voice.Recording -> word.word
    }
