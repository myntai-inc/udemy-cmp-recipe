package jp.myntai.udemy.recipe.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import jp.myntai.udemy.recipe.data.model.Meal
import jp.myntai.udemy.recipe.navigation.MealList
import jp.myntai.udemy.recipe.repository.MealRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MealListViewModel(savedStateHandle: SavedStateHandle, private val repository: MealRepository) : ViewModel() {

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

    /** Keys (see [favoriteKey]) of the meals saved as favorites, for the mark in the list. */
    val favoriteKeys: StateFlow<Set<String>> =
        repository.getFavorites()
            .map { favorites -> favorites.map { it.strMeal }.toSet() }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptySet(),
            )

    private val _selectedCategory = MutableStateFlow(category)
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _categoryNames = MutableStateFlow<List<String>>(emptyList())

    /** Categories to switch to from the list. Empty until loaded; the chips are optional. */
    val categoryNames: StateFlow<List<String>> = _categoryNames.asStateFlow()

    private var loadMealsJob: Job? = null

    init {
        loadMeals()
        loadCategoryNames()
    }

    fun selectCategory(name: String) {
        _selectedCategory.value = name
        viewModelScope.launch {
            _mealsState.value = UIState.Loading
            try {
                _mealsState.value = UIState.Success(repository.getMealsByCategory(name))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _mealsState.value = UIState.Error(e.toUserFriendlyMessage())
            }
        }
    }

    private fun loadCategoryNames() {
        viewModelScope.launch {
            try {
                _categoryNames.value = repository.getCategories().map { it.strCategory }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // The chips are optional; the meal list reports its own errors.
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun loadMeals() {
        loadMealsJob?.cancel()
        loadMealsJob = viewModelScope.launch {
            _mealsState.value = UIState.Loading
            try {
                val meals = repository.getMealsByCategory(_selectedCategory.value)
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

/** The key a meal is matched against [MealListViewModel.favoriteKeys] with. */
fun Meal.favoriteKey(): String = strMeal
