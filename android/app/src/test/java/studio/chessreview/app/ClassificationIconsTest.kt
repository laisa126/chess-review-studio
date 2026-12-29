package studio.chessreview.app

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import studio.chessreview.app.ui.classificationBadgeColor
import studio.chessreview.app.ui.classificationPunctuation

/**
 * The badge glyphs/colours are the official Chess.com classification
 * set (published brand-resource icons): punctuation glyphs are text,
 * while Best/Excellent/Good/Book/Forced/Miss are drawn vector shapes.
 */
class ClassificationIconsTest {

    @Test
    fun punctuationGlyphsMatchOfficialSet() {
        assertEquals("!!", classificationPunctuation("Brilliant"))
        assertEquals("!", classificationPunctuation("Great"))
        assertEquals("!?", classificationPunctuation("Tricky"))
        assertEquals("?!", classificationPunctuation("Inaccuracy"))
        assertEquals("?", classificationPunctuation("Mistake"))
        assertEquals("??", classificationPunctuation("Blunder"))
    }

    @Test
    fun vectorGlyphLabelsHaveNoTextPunctuation() {
        // Star, thumbs-up, check, open book, arrow and X are shapes,
        // not text - Excellent in particular is a thumbs-up, not "!".
        for (label in listOf("Best", "Excellent", "Good", "Book", "Forced", "Miss")) {
            assertNull(label, classificationPunctuation(label))
        }
        assertNull(classificationPunctuation(null))
        assertNull(classificationPunctuation("Unknown"))
    }

    @Test
    fun badgeColoursMatchOfficialIcons() {
        assertEquals(Color(0xFF26C2A3), classificationBadgeColor("Brilliant"))
        assertEquals(Color(0xFF749BBF), classificationBadgeColor("Great"))
        assertEquals(Color(0xFF7A66F4), classificationBadgeColor("Tricky"))
        assertEquals(Color(0xFF81B64C), classificationBadgeColor("Best"))
        assertEquals(Color(0xFF81B64C), classificationBadgeColor("Excellent"))
        assertEquals(Color(0xFF81B64C), classificationBadgeColor("Forced"))
        assertEquals(Color(0xFF95B776), classificationBadgeColor("Good"))
        assertEquals(Color(0xFFD5A47D), classificationBadgeColor("Book"))
        assertEquals(Color(0xFFF7C631), classificationBadgeColor("Inaccuracy"))
        assertEquals(Color(0xFFFFA459), classificationBadgeColor("Mistake"))
        assertEquals(Color(0xFFFF7769), classificationBadgeColor("Miss"))
        assertEquals(Color(0xFFFA412D), classificationBadgeColor("Blunder"))
    }
}
