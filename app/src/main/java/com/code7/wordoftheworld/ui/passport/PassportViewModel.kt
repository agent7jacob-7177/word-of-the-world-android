package com.code7.wordoftheworld.ui.passport

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.code7.wordoftheworld.AppContainer
import com.code7.wordoftheworld.data.pack.Continent
import com.code7.wordoftheworld.data.pack.Pack
import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.pack.Region
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.domain.quiz.Progress
import com.code7.wordoftheworld.domain.quiz.ProgressRepository
import com.code7.wordoftheworld.domain.quiz.Stamp
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import java.util.Locale
import kotlin.time.Clock

/** One collected stamp, ready to draw. */
data class StampItem(
    val wordId: String,
    val title: String,
    val countryIso2: String,
    val country: String,
    val date: LocalDate,
    val continent: Continent?,
    /** Where to pin the country when the map has no outline for it. */
    val region: Region?,
    /** False when the word is no longer in the pack, so there is no page to open. */
    val canOpen: Boolean,
)

sealed interface PassportUiState {
    data object Loading : PassportUiState

    data class Ready(
        val progress: Progress,
        /** Newest first. */
        val stamps: List<StampItem>,
        /** Words of the pack that are still to be stamped. */
        val remaining: Int,
    ) : PassportUiState {
        val countries: Set<String> get() = stamps.map { it.countryIso2 }.toSet()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class PassportViewModel(
    private val packRepository: PackRepository,
    private val progressRepository: ProgressRepository,
    private val today: () -> LocalDate = { Clock.System.todayIn(TimeZone.currentSystemDefault()) },
) : ViewModel() {
    private val date = MutableStateFlow(today())
    private val packLoaded = MutableStateFlow(packRepository.pack.value != null)

    val uiState: StateFlow<PassportUiState> =
        combine(
            date.flatMapLatest { progressRepository.progress(it) },
            packRepository.pack,
            packLoaded,
        ) { progress, pack, loaded ->
            if (loaded) passportState(progress, pack) else PassportUiState.Loading
        }.stateIn(viewModelScope, SharingStarted.Eagerly, PassportUiState.Loading)

    init {
        if (!packLoaded.value) {
            viewModelScope.launch {
                packRepository.load()
                packLoaded.value = true
            }
        }
    }

    /** Re-reads the date, so a streak missed overnight drops when the passport is shown again. */
    fun refresh() {
        date.value = today()
    }
}

private fun passportState(
    progress: Progress,
    pack: Pack?,
): PassportUiState.Ready {
    val words = pack?.words.orEmpty().associateBy { it.id }
    val stamps = progress.stamps.map { stampItem(it, words[it.wordId]) }
    return PassportUiState.Ready(
        progress = progress,
        stamps = stamps,
        remaining = words.size - stamps.count { it.canOpen },
    )
}

private fun stampItem(
    stamp: Stamp,
    word: Word?,
): StampItem {
    val region = word?.regions?.firstOrNull { it.countryIso2 == stamp.countryIso2 }
    return StampItem(
        wordId = stamp.wordId,
        title = word?.let { it.transliteration.ifBlank { it.word } } ?: stamp.wordId.substringBeforeLast('-'),
        countryIso2 = stamp.countryIso2,
        country = region?.name ?: countryName(stamp.countryIso2),
        date = stamp.date,
        continent = word?.continent,
        region = region,
        canOpen = word != null,
    )
}

private fun countryName(iso2: String): String =
    runCatching { Locale.Builder().setRegion(iso2).build() }
        .map { it.getDisplayCountry(Locale.ENGLISH) }
        .getOrDefault(iso2)

fun passportViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer { PassportViewModel(container.packRepository, container.progressRepository) }
    }
