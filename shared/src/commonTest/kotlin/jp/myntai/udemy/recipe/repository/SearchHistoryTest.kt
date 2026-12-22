package jp.myntai.udemy.recipe.repository

import kotlin.test.Test
import kotlin.test.assertEquals

class SearchHistoryTest {

    @Test
    fun `starts empty`() {
        assertEquals(emptyList(), SearchHistory().queries.value)
    }

    @Test
    fun `keeps the newest query first`() {
        val history = SearchHistory()
        history.record("beef")
        history.record("pie")

        assertEquals(listOf("pie", "beef"), history.queries.value)
    }

    @Test
    fun `ignores blank and whitespace-only queries`() {
        val history = SearchHistory()
        history.record("")
        history.record("   ")

        assertEquals(emptyList(), history.queries.value)
    }

    @Test
    fun `trims surrounding whitespace`() {
        val history = SearchHistory()
        history.record("  beef  ")

        assertEquals(listOf("beef"), history.queries.value)
    }

    @Test
    fun `a repeated query moves to the front instead of appearing twice, ignoring case`() {
        val history = SearchHistory()
        history.record("beef")
        history.record("pie")
        history.record("BEEF")

        assertEquals(listOf("BEEF", "pie"), history.queries.value)
    }

    @Test
    fun `drops the oldest query beyond the limit`() {
        val history = SearchHistory(maxSize = 3)
        history.record("a")
        history.record("b")
        history.record("c")
        history.record("d")

        assertEquals(listOf("d", "c", "b"), history.queries.value)
    }
}
