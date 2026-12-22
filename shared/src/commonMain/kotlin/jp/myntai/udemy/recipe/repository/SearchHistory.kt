package jp.myntai.udemy.recipe.repository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Recent search queries, newest first. Kept in memory for the life of the app.
 * A query that differs only in letter case or surrounding spaces counts as the same one.
 */
class SearchHistory(private val maxSize: Int = DEFAULT_MAX_SIZE) {

    private val _queries = MutableStateFlow<List<String>>(emptyList())
    val queries: StateFlow<List<String>> = _queries.asStateFlow()

    fun record(query: String) {
        val keyword = query.trim()
        if (keyword.isEmpty()) return
        // update {} retries on contention, so two records cannot drop each other.
        _queries.update { current ->
            (listOf(keyword) + current.filterNot { it.equals(keyword, ignoreCase = true) }).take(maxSize)
        }
    }

    companion object {
        const val DEFAULT_MAX_SIZE = 5
    }
}
