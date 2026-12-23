package com.code7.wordoftheworld.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.domain.PronunciationChooser
import com.code7.wordoftheworld.domain.Voice
import com.code7.wordoftheworld.domain.quiz.Progress
import com.code7.wordoftheworld.domain.quiz.QuizMode
import com.code7.wordoftheworld.share.rememberShareAction
import com.code7.wordoftheworld.speech.ClipPlayer
import com.code7.wordoftheworld.speech.LanguageTags
import com.code7.wordoftheworld.speech.Pronouncer
import com.code7.wordoftheworld.ui.components.ContentWidth
import com.code7.wordoftheworld.ui.feedback.FeedbackEvent
import com.code7.wordoftheworld.ui.feedback.LocalTouchFeedback
import com.code7.wordoftheworld.ui.theme.ContinentPalette
import com.code7.wordoftheworld.ui.word.HeroCard
import com.code7.wordoftheworld.ui.word.WordContent
import com.code7.wordoftheworld.ui.word.WordPageLayout
import com.code7.wordoftheworld.ui.word.WordSection
import com.code7.wordoftheworld.ui.word.rememberUserScrolling

@Composable
fun TodayScreen(
    uiState: TodayViewModel.TodayUiState,
    onToggleFavorite: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    pronouncer: Pronouncer? = null,
    clipPlayer: ClipPlayer = ClipPlayer.None,
    progress: Progress = Progress(),
    dailyDone: Boolean = false,
    onPlayQuiz: (String, QuizMode) -> Unit = { _, _ -> },
) {
    when (uiState) {
        is TodayViewModel.TodayUiState.Loading -> {
            LoadingState(modifier)
        }

        is TodayViewModel.TodayUiState.Error -> {
            ErrorState(uiState.message, modifier)
        }

        is TodayViewModel.TodayUiState.Ready -> {
            ReadyState(
                uiState = uiState,
                onToggleFavorite = { onToggleFavorite?.invoke() },
                speech = TodaySpeech(pronouncer, clipPlayer),
                quiz = TodayQuiz(progress, dailyDone) { onPlayQuiz(uiState.word.id, QuizMode.DAILY) },
                modifier = modifier,
            )
        }
    }
}

/** What can say today's word: the bundled clips and the device's English voice. */
private data class TodaySpeech(
    val pronouncer: Pronouncer?,
    val clips: ClipPlayer,
)

/** The quiz and passport side of Today. */
private data class TodayQuiz(
    val progress: Progress,
    val dailyDone: Boolean,
    val onPlay: () -> Unit,
)

@Composable
private fun LoadingState(modifier: Modifier) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun ErrorState(
    message: String,
    modifier: Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Composable
private fun ReadyState(
    uiState: TodayViewModel.TodayUiState.Ready,
    onToggleFavorite: () -> Unit,
    speech: TodaySpeech,
    quiz: TodayQuiz,
    modifier: Modifier,
) {
    val word = uiState.word
    val uriHandler = LocalUriHandler.current
    val listState = rememberLazyListState()
    val feedback = LocalTouchFeedback.current
    val userScrolling = rememberUserScrolling(listState)
    // The banner's QUIZ_READY stands for the tick that Sources would play a little later in the same scroll.
    var skipSourcesTick by remember(word.id) { mutableStateOf(false) }
    val unlocked =
        rememberQuizUnlocked(word.id, listState) {
            if (userScrolling() && !quiz.dailyDone) {
                skipSourcesTick = true
                feedback.play(FeedbackEvent.QUIZ_READY)
            }
        }
    var bannerHeight by remember { mutableIntStateOf(0) }
    val showBanner = unlocked && !quiz.dailyDone
    Box(modifier.fillMaxSize()) {
        WordContent(
            word = word,
            onOpenSource = uriHandler::openUri,
            hero = { TodayHero(uiState, onToggleFavorite, speech) },
            listState = listState,
            sectionEvent = { section ->
                val skip = section == WordSection.SOURCES && skipSourcesTick
                if (skip) skipSourcesTick = false
                FeedbackEvent.TICK.takeUnless { skip }
            },
            layout =
                WordPageLayout(
                    // The date and word number scroll away with the word instead of staying pinned.
                    header = { TodayHeader(uiState.date, quiz.progress) },
                    footer = if (quiz.dailyDone) ({ QuizDoneCard() }) else null,
                    // Keeps the end of the page clear of the floating banner.
                    bottomSpace = if (showBanner) with(LocalDensity.current) { bannerHeight.toDp() } else 0.dp,
                ),
        )
        SlideUp(showBanner, Modifier.align(Alignment.BottomCenter)) {
            QuizUnlockCard(
                colors = ContinentPalette.of(word.continent),
                onPlay = quiz.onPlay,
                modifier =
                    Modifier
                        .onSizeChanged { bannerHeight = it.height }
                        .widthIn(max = ContentWidth.Reading)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun TodayHero(
    uiState: TodayViewModel.TodayUiState.Ready,
    onToggleFavorite: () -> Unit,
    speech: TodaySpeech,
) {
    val (pronouncer, clips) = speech
    val share = rememberShareAction()
    LaunchedEffect(pronouncer) {
        pronouncer?.warmUp()
    }
    val word = uiState.word
    val voice = remember(speech, word) { PronunciationChooser.choose(word, clips::has) }
    HeroCard(
        word = word,
        isFavorite = uiState.isFavorite,
        onToggleFavorite = onToggleFavorite,
        onPronounce =
            when (voice) {
                is Voice.Recording -> ({ clips.play(voice.audio.file) })
                is Voice.English -> ({ pronouncer?.speak(voice.text, LanguageTags.ENGLISH) })
                null -> null
            },
        onShare = { share(word) },
        voice = voice,
    )
}
