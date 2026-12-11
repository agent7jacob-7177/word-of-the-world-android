package com.code7.wordoftheworld.ui.quiz.results

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.results_done
import com.code7.wordoftheworld.resources.results_see_passport
import com.code7.wordoftheworld.resources.results_share_stamp
import com.code7.wordoftheworld.ui.res.stringResource

private object ButtonSpec {
    val MinHeight = 54.dp
    val MaxWidth = 480.dp
    const val BORDER_ALPHA = 0.5f
}

/** Sharing leads when there is a stamp to share; otherwise Done does. */
@Composable
internal fun ResultsButtons(
    hasStamp: Boolean,
    colors: ResultsColors,
    onShareStamp: () -> Unit,
    onOpenPassport: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val passport = stringResource(Res.string.results_see_passport)
    val done = stringResource(Res.string.results_done)
    Column(
        modifier.widthIn(max = ButtonSpec.MaxWidth),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (hasStamp) {
            MainButton(
                stringResource(Res.string.results_share_stamp),
                colors,
                onShareStamp,
                Modifier.testTag("results-share-stamp"),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GhostButton(passport, colors, onOpenPassport, Modifier.weight(1f).testTag("results-see-passport"))
                GhostButton(done, colors, onDone, Modifier.weight(1f).testTag("results-done"))
            }
        } else {
            MainButton(done, colors, onDone, Modifier.testTag("results-done"))
            GhostButton(passport, colors, onOpenPassport, Modifier.fillMaxWidth().testTag("results-see-passport"))
        }
    }
}

@Composable
private fun MainButton(
    text: String,
    colors: ResultsColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = colors.onWhite),
        modifier = modifier.fillMaxWidth().heightIn(min = ButtonSpec.MinHeight),
    ) { ButtonText(text) }
}

@Composable
private fun GhostButton(
    text: String,
    colors: ResultsColors,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    OutlinedButton(
        onClick = onClick,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.text),
        border = BorderStroke(2.dp, colors.text.copy(alpha = ButtonSpec.BORDER_ALPHA)),
        modifier = modifier.heightIn(min = ButtonSpec.MinHeight),
    ) { ButtonText(text) }
}

@Composable
private fun ButtonText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
    )
}
