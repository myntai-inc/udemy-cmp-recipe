package jp.myntai.udemy.recipe.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import jp.myntai.udemy.recipe.data.model.Meal
import jp.myntai.udemy.recipe.navigation.MealList
import jp.myntai.udemy.recipe.repository.MealRepository
import jp.myntai.udemy.recipe.repository.SearchHistory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MealListViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: MealRepository,
    private val searchHistory: SearchHistory,
) : ViewModel() {

    val category: String = savedStateHandle.toRoute<MealList>().category

    private val _mealsState = MutableStateFlow<UIState<List<Meal>>>(UIState.Loading)
    val mealsState: StateFlow<UIState<List<Meal>>> = _mealsState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    /** [mealsState] narrowed down to the meals whose name contains [searchQuery]. */
    val filteredMealsState: StateFlow<UIState<List<Meal>>> =
        combine(_mealsState, _searchQuery) { state, query ->
            when (state) {
                is UIState.Success -> UIState.Success(state.data.filterByName(query))
                else -> state
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UIState.Loading,
        )

    /** Recent queries, newest first, shared across meal lists. */
    val recentQueries: StateFlow<List<String>> = searchHistory.queries

    private var loadMealsJob: Job? = null

    init {
        loadMeals()
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    /** The user submitted the query (the keyboard's search action): keep it in the history. */
    fun onSearch() {
        searchHistory.record(_searchQuery.value)
    }

    fun onRecentQuerySelect(query: String) {
        _searchQuery.value = query
        searchHistory.record(query)
    }

    fun loadMeals() {
        loadMealsJob?.cancel()
        loadMealsJob = viewModelScope.launch {
            _mealsState.value = UIState.Loading
            try {
                val meals = repository.getMealsByCategory(category)
                _mealsState.value = UIState.Success(meals)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _mealsState.value = UIState.Error(e.toUserFriendlyMessage())
            }
        }
    }
}

private fun List<Meal>.filterByName(query: String): List<Meal> {
    val keyword = query.trim()
    if (keyword.isEmpty()) return this
    return filter { it.strMeal.contains(keyword, ignoreCase = true) }
}
