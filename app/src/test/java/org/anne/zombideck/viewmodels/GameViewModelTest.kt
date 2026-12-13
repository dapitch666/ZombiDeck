package org.anne.zombideck.viewmodels

import androidx.lifecycle.SavedStateHandle
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertFalse
import junit.framework.TestCase.assertNotNull
import junit.framework.TestCase.assertNull
import junit.framework.TestCase.assertTrue
import org.anne.zombideck.data.Danger
import org.anne.zombideck.data.Expansion
import org.anne.zombideck.settings.MyPreference
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test

class GameViewModelTest {
    private lateinit var viewModel: GameViewModel

    @Before
    fun setUp() {
        viewModel = GameViewModel(null, SavedStateHandle())
    }

    @Test
    fun gameViewModel_initDeck_ViewModelValuesInitialized() {
        val currentGameUiState = viewModel.uiState.value
        assertEquals(-1, currentGameUiState.currentCardIndex)
        assertNull(currentGameUiState.currentCard)
        assertFalse(currentGameUiState.abominationDrawn)
        assertNull(currentGameUiState.currentAbomination)
        assertEquals(Danger.BLUE, currentGameUiState.currentDanger)
        assertTrue(viewModel.isFirstCard())
        assertFalse(viewModel.isLastCard())
    }

    @Test
    fun gameViewModel_nextCard_ViewModelValuesUpdated() {
        viewModel.nextCard()
        val currentGameUiState = viewModel.uiState.value
        assertEquals(0, currentGameUiState.currentCardIndex)
        assertFalse(currentGameUiState.abominationDrawn)
        assertNotNull(currentGameUiState.currentCard)
        assertTrue(viewModel.isFirstCard())
    }

    @Test
    fun gameViewModel_drawNewAbomination_ViewModelValuesUpdated() {
        viewModel.drawNewAbomination()
        val currentGameUiState = viewModel.uiState.value
        assertNotNull(currentGameUiState.currentAbomination)
        assertTrue(currentGameUiState.abominationDrawn)
    }

    @Test
    fun gameViewModel_navigation_ViewModelValuesUpdated() {
        viewModel.nextCard()
        var currentGameUiState = viewModel.uiState.value
        val firstCard = currentGameUiState.currentCard
        viewModel.nextCard()
        assertTrue(viewModel.isForward())
        viewModel.previousCard()
        assertFalse(viewModel.isForward())
        currentGameUiState = viewModel.uiState.value
        assertEquals(0, currentGameUiState.currentCardIndex)
        assertEquals(firstCard, currentGameUiState.currentCard)
        assertFalse(currentGameUiState.abominationDrawn)
        assertNotNull(currentGameUiState.currentCard)
        assertTrue(viewModel.isFirstCard())
    }

    @Test
    fun gameViewModel_previousCardAtStart_NoOp() {
        viewModel.previousCard()
        assertEquals(-1, viewModel.uiState.value.currentCardIndex)
        assertNull(viewModel.uiState.value.currentCard)
    }

    @Test
    fun gameViewModel_LastCard_DeckInitialized() {
        repeat(40) {
            viewModel.nextCard()
        }
        assertTrue(viewModel.isLastCard())
        viewModel.nextCard()
        val currentGameUiState = viewModel.uiState.value
        assertEquals(0, currentGameUiState.currentCardIndex)
        assertFalse(viewModel.isLastCard())
        assertTrue(viewModel.isFirstCard())
    }

    @Test
    fun gameViewModel_toggleMute_ViewModelValuesUpdated() {
        val isMuted = viewModel.getIsMuted()
        viewModel.toggleMute()
        assertEquals(!isMuted, viewModel.getIsMuted())
    }

    @Test
    fun gameViewModel_increaseDecreaseDangerLevel_ViewModelValuesUpdated() {
        viewModel.increaseDangerLevel()
        var currentGameUiState = viewModel.uiState.value
        assertEquals(Danger.YELLOW, currentGameUiState.currentDanger)
        viewModel.increaseDangerLevel()
        currentGameUiState = viewModel.uiState.value
        assertEquals(Danger.ORANGE, currentGameUiState.currentDanger)
        viewModel.increaseDangerLevel()
        currentGameUiState = viewModel.uiState.value
        assertEquals(Danger.RED, currentGameUiState.currentDanger)
        assertThrows(IllegalStateException::class.java) {
            viewModel.increaseDangerLevel()
        }
        viewModel.decreaseDangerLevel()
        currentGameUiState = viewModel.uiState.value
        assertEquals(Danger.ORANGE, currentGameUiState.currentDanger)
    }

    @Test(expected = IllegalStateException::class)
    fun gameViewModel_decreaseDangerLevelBelowBlue_ThrowsError() {
        viewModel.decreaseDangerLevel()
    }

    @Test
    fun gameViewModel_getProgress_ViewModelValuesUpdated() {
        viewModel.nextCard()
        assertEquals(1f / 40, viewModel.getProgress())
    }

    @Test
    fun gameViewModel_filterCards_DeckSizeReduced() {
        // Only BASE easy (1..18) enabled — deck should contain 18 cards.
        val fakePrefs = object : MyPreference(null) {
            override fun getBoolean(key: String, defValue: Boolean): Boolean = when (key) {
                Expansion.FORT_HENDRIX.prefKey -> false
                Expansion.DANNY_TREJO.prefKey  -> false
                else -> defValue
            }

            override fun getSelectedCardRanges(enabledExpansions: Set<Expansion>): Set<IntRange> =
                setOf(Expansion.BASE.easyRange!!)
        }

        val filteredViewModel = GameViewModel(fakePrefs, SavedStateHandle())
        repeat(18) { filteredViewModel.nextCard() }
        assertTrue(filteredViewModel.isLastCard())
        assertEquals(1f, filteredViewModel.getProgress())
    }

    @Test
    fun gameViewModel_dannyTrejoEnabled_DeckIncludesExpansionCards() {
        // BASE (40 cards) + Danny Trejo (6 cards) = 46 cards total.
        val fakePrefs = object : MyPreference(null) {
            override fun getBoolean(key: String, defValue: Boolean): Boolean = when (key) {
                Expansion.DANNY_TREJO.prefKey  -> true
                Expansion.FORT_HENDRIX.prefKey -> false
                else -> defValue
            }
        }

        val trejoViewModel = GameViewModel(fakePrefs, SavedStateHandle())
        repeat(46) { trejoViewModel.nextCard() }
        assertTrue(trejoViewModel.isLastCard())
        assertEquals(1f, trejoViewModel.getProgress())
    }

    @Test
    fun gameViewModel_backAndForth_AbominationStaysDrawn() {
        viewModel.nextCard()
        viewModel.drawNewAbomination()
        val abomination = viewModel.uiState.value.currentAbomination

        viewModel.nextCard()
        assertFalse(viewModel.uiState.value.abominationDrawn)

        viewModel.previousCard()
        assertTrue(viewModel.uiState.value.abominationDrawn)
        assertEquals(abomination, viewModel.uiState.value.currentAbomination)
    }

    @Test
    fun gameViewModel_recreatedFromSavedState_GameRestored() {
        val savedState = SavedStateHandle()
        val original = GameViewModel(null, savedState)
        original.nextCard()
        original.nextCard()
        original.increaseDangerLevel()
        original.drawNewAbomination()

        val restored = GameViewModel(null, savedState)
        assertEquals(original.uiState.value, restored.uiState.value)

        original.nextCard()
        restored.nextCard()
        assertEquals(original.uiState.value.currentCard, restored.uiState.value.currentCard)
    }
}
