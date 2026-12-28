package studio.chessreview.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import studio.chessreview.app.ui.chessComPovFlipped

class BoardPovTest {

    @Test
    fun whitePlayerGetsWhitePov() {
        assertEquals(false, chessComPovFlipped("alice", "alice", "bob"))
    }

    @Test
    fun blackPlayerGetsBlackPov() {
        assertEquals(true, chessComPovFlipped("bob", "alice", "bob"))
    }

    @Test
    fun matchingIsTrimmedAndCaseInsensitive() {
        assertEquals(true, chessComPovFlipped("  BoB ", "alice", "bob"))
        assertEquals(false, chessComPovFlipped("ALICE", "alice", "bob"))
    }

    @Test
    fun eachGameIsDetectedIndependently() {
        // Same searched account, two different games: colour comes from
        // that game's own usernames, not from any previous pick.
        assertEquals(false, chessComPovFlipped("alice", "alice", "carol"))
        assertEquals(true, chessComPovFlipped("alice", "dave", "alice"))
    }

    @Test
    fun unidentifiableAccountReturnsNullForWhiteDefault() {
        assertNull(chessComPovFlipped("mallory", "alice", "bob"))
        assertNull(chessComPovFlipped("alice", "", ""))
        assertNull(chessComPovFlipped("", "alice", "bob"))
        assertNull(chessComPovFlipped("   ", "alice", "bob"))
    }
}
