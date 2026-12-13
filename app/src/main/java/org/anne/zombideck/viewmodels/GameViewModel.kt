package org.anne.zombideck.viewmodels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.anne.zombideck.data.Abomination
import org.anne.zombideck.data.AbominationRepository
import org.anne.zombideck.data.Card
import org.anne.zombideck.data.Danger
import org.anne.zombideck.data.DeckState
import org.anne.zombideck.data.Expansion
import org.anne.zombideck.data.allCards
import org.anne.zombideck.settings.MyPreference
import javax.inject.Inject

@HiltViewModel
class GameViewModel @Inject constructor(
    private val myPreference: MyPreference?,
    private val savedState: SavedStateHandle,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DeckState())
    val uiState: StateFlow<DeckState> = _uiState.asStateFlow()

    private val _isMuted = MutableStateFlow(myPreference?.getBoolean("isMuted") ?: true)
    val isMuted = _isMuted.asStateFlow()

    private lateinit var deck: List<Card>
    private var isForward = true
    private val abominationRepository = AbominationRepository(myPreference)

    // Positions in the deck for which an abomination has already been drawn.
    private val drawnAbominationIndexes = mutableSetOf<Int>()

    init {
        if (!restoreGame()) resetDeck()
    }

    // ── Persistence ──────────────────────────────────────────────────────────────
    //
    // The game survives the process being killed while the app is in the background.

    private fun updateState(transform: DeckState.() -> DeckState) {
        _uiState.value = _uiState.value.transform()
        saveGame()
    }

    private fun saveGame() {
        val state = _uiState.value
        savedState[KEY_DECK] = deck.map { it.id }.toIntArray()
        savedState[KEY_INDEX] = state.currentCardIndex
        savedState[KEY_DANGER] = state.currentDanger.name
        savedState[KEY_ABOMINATION] = state.currentAbomination?.name
        savedState[KEY_DRAWN_INDEXES] = drawnAbominationIndexes.toIntArray()
    }

    /** Returns false if there is no saved game. */
    private fun restoreGame(): Boolean {
        val deckIds = savedState.get<IntArray>(KEY_DECK) ?: return false
        val cardsById = allCards.associateBy { it.id }
        deck = deckIds.map { cardsById.getValue(it) }
        savedState.get<IntArray>(KEY_DRAWN_INDEXES)?.forEach { drawnAbominationIndexes.add(it) }
        val index = savedState.get<Int>(KEY_INDEX) ?: -1
        _uiState.value = DeckState(
            currentCardIndex = index,
            currentCard = deck.getOrNull(index),
            abominationDrawn = index in drawnAbominationIndexes,
            currentAbomination = savedState.get<String>(KEY_ABOMINATION)?.let(Abomination::valueOf),
            currentDanger = savedState.get<String>(KEY_DANGER)?.let(Danger::valueOf) ?: Danger.BLUE,
        )
        return true
    }

    // ── Deck management ──────────────────────────────────────────────────────────

    private fun resetDeck() {
        val enabledExpansions = enabledExpansions()
        val enabledSubRanges = enabledSubRanges(enabledExpansions)

        deck = allCards
            .filter { card -> card.expansion in enabledExpansions }
            .filter { card -> card.id in enabledSubRanges }
            .shuffled()
    }

    /**
     * Returns the set of expansions the player has switched on.
     * BASE is always included.
     */
    private fun enabledExpansions(): Set<Expansion> =
        Expansion.entries.filterTo(mutableSetOf()) { expansion ->
            expansion == Expansion.BASE ||
                    (myPreference?.getBoolean(expansion.prefKey, defValue = false) ?: false)
        }

    /**
     * Returns the union of all difficulty sub-ranges the player has selected,
     * or null if sub-range filtering should not apply (e.g. Danny Trejo, which
     * has no difficulty sub-ranges — its cards are always included entirely).
     *
     * The sub-range selection is only meaningful for expansions that declare
     * easyRange / hardRange / extraRange (BASE and FORT_HENDRIX).
     */
    private fun enabledSubRanges(enabledExpansions: Set<Expansion>): Set<Int> {

         val selectedRanges = myPreference
            ?.getSelectedCardRanges(enabledExpansions)
            ?: setOf(
                Expansion.BASE.easyRange!!,
                Expansion.BASE.hardRange!!,
                Expansion.BASE.extraRange!!,
            )

        // Flatten all IntRanges into a single Set<Int> for O(1) lookup.
        return selectedRanges.flatMapTo(mutableSetOf()) { it.toList() }
    }

    // ── Navigation ───────────────────────────────────────────────────────────────

    fun nextCard() {
        var currentCardIndex = _uiState.value.currentCardIndex
        if (isLastCard()) {
            resetDeck()
            drawnAbominationIndexes.clear()
            currentCardIndex = -1
        }
        val nextCardIndex = currentCardIndex + 1
        isForward = true
        updateState {
            copy(
                currentCardIndex = nextCardIndex,
                currentCard = deck[nextCardIndex],
                abominationDrawn = nextCardIndex in drawnAbominationIndexes,
            )
        }
    }

    fun previousCard() {
        val currentCardIndex = _uiState.value.currentCardIndex
        if (currentCardIndex <= 0) return
        val previousCardIndex = currentCardIndex - 1
        isForward = false
        updateState {
            copy(
                currentCardIndex = previousCardIndex,
                currentCard = deck[previousCardIndex],
                abominationDrawn = previousCardIndex in drawnAbominationIndexes,
            )
        }
    }

    // ── Abomination ──────────────────────────────────────────────────────────────

    fun drawNewAbomination() {
        val currentAbomination = abominationRepository.getAvailableAbominations().random()
        drawnAbominationIndexes.add(_uiState.value.currentCardIndex)
        updateState {
            copy(
                currentAbomination = currentAbomination,
                abominationDrawn = true,
            )
        }
    }

    // ── Danger level ─────────────────────────────────────────────────────────────

    fun increaseDangerLevel() {
        updateState { copy(currentDanger = currentDanger.next()) }
    }

    fun decreaseDangerLevel() {
        updateState { copy(currentDanger = currentDanger.previous()) }
    }

    // ── Mute ─────────────────────────────────────────────────────────────────────

    fun toggleMute() {
        _isMuted.value = !_isMuted.value
        myPreference?.setBoolean("isMuted", _isMuted.value)
    }

    fun getIsMuted(): Boolean = _isMuted.value

    // ── State queries ─────────────────────────────────────────────────────────────

    fun getProgress(): Float = (_uiState.value.currentCardIndex.toFloat() + 1) / deck.size

    fun isLastCard(): Boolean = _uiState.value.currentCardIndex == deck.size - 1

    fun isFirstCard(): Boolean = _uiState.value.currentCardIndex <= 0

    fun isForward(): Boolean = isForward

    private companion object {
        const val KEY_DECK = "deck"
        const val KEY_INDEX = "index"
        const val KEY_DANGER = "danger"
        const val KEY_ABOMINATION = "abomination"
        const val KEY_DRAWN_INDEXES = "drawnAbominationIndexes"
    }
}