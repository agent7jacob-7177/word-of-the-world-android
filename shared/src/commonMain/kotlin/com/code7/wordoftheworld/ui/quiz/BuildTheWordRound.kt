package com.code7.wordoftheworld.ui.quiz

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.domain.quiz.QuizRound
import com.code7.wordoftheworld.domain.quiz.WordPiece
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.quiz_build_hint
import com.code7.wordoftheworld.resources.quiz_build_question
import com.code7.wordoftheworld.resources.quiz_build_reveal_line
import com.code7.wordoftheworld.resources.quiz_topic_origin
import com.code7.wordoftheworld.ui.res.stringResource

/** Put the word's history in order; it is checked as soon as every slot is filled. */
@Composable
internal fun BuildTheWordRound(
    round: QuizRound.BuildTheWord,
    word: Word,
    number: RoundNumber,
    answered: AnswerState?,
    onAnswer: (Answer) -> Unit,
    modifier: Modifier = Modifier,
) {
    var saved by rememberSaveable { mutableStateOf(IntArray(round.pieces.size) { BoardSlots.EMPTY_SLOT }) }
    val slots = (answered?.answer as? Answer.Order)?.order ?: saved.toList()
    Column(modifier.fillMaxWidth()) {
        RoundKicker(number, Res.string.quiz_topic_origin)
        RoundQuestion(
            text = stringResource(Res.string.quiz_build_question, word.quizName),
            highlight = word.quizName,
            highlightColor = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.padding(top = 8.dp),
        )
        Text(
            text = stringResource(Res.string.quiz_build_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp).enterStaggered(2),
        )
        TileBoard(
            pieces = round.pieces,
            shuffled = round.shuffled,
            slots = slots,
            answered = answered,
            onSlotsChange = { changed ->
                saved = changed.toIntArray()
                if (BoardSlots.EMPTY_SLOT !in changed) onAnswer(Answer.Order(changed))
            },
            modifier = Modifier.padding(top = 20.dp).enterStaggered(2),
        )
        if (answered != null) Reveal(round.pieces, Modifier.padding(top = 24.dp).enterStaggered(1))
    }
}

/** The pieces in the right order, oldest first. */
@Composable
private fun Reveal(
    pieces: List<WordPiece>,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(Modifier.padding(16.dp)) {
            pieces.forEachIndexed { index, piece ->
                Text(
                    text =
                        stringResource(
                            Res.string.quiz_build_reveal_line,
                            index + 1,
                            piece.form,
                            piece.origin,
                        ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}
