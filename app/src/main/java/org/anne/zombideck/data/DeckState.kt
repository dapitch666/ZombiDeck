package org.anne.zombideck.data

data class DeckState(
    val currentCardIndex: Int = -1,
    val currentCard: Card? = null,
    val abominationDrawn: Boolean = false,
    val currentAbomination: Abomination? = null,
    val currentDanger: Danger = Danger.BLUE,
)