package jp.myntai.udemy.recipe.viewmodel

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import jp.myntai.udemy.recipe.data.model.Meal
import jp.myntai.udemy.recipe.repository.FakeMealRepository
import jp.myntai.udemy.recipe.repository.SearchHistory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

@OptIn(ExperimentalCoroutinesApi::class)
class MealListViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeMealRepository

    private val testMeals = listOf(
        Meal(idMeal = "1", strMeal = "Beef Pie", strMealThumb = "https://example.com/1.png"),
        Meal(idMeal = "2", strMeal = "Beef Stew", strMealThumb = "https://example.com/2.png"),
    )

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = FakeMealRepository()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // The ViewModel reads its category from the SavedStateHandle (typed nav route)
    // and loads in init, mirroring how Koin/Navigation provide it at runtime.
    private fun createViewModel(category: String = "Beef", searchHistory: SearchHistory = SearchHistory()) =
        MealListViewModel(SavedStateHandle(mapOf("category" to category)), repository, searchHistory)

    @Test
    fun `exposes category from the saved state handle`() = runTest {
        val viewModel = createViewModel("Chicken")
        assertEquals("Chicken", viewModel.category)
    }

    @Test
    fun `init emits Loading then Success`() = runTest {
        repository.mealsToReturn = testMeals
        val viewModel = createViewModel()

        viewModel.mealsState.test {
            assertIs<UIState.Loading>(awaitItem())

            val success = awaitItem()
            assertIs<UIState.Success<List<Meal>>>(success)
            assertEquals(testMeals, success.data)
        }
    }

    @Test
    fun `init emits Loading then Error when API fails`() = runTest {
        repository.exceptionToThrow = RuntimeException("Network error")
        val viewModel = createViewModel()

        viewModel.mealsState.test {
            assertIs<UIState.Loading>(awaitItem())
            assertIs<UIState.Error>(awaitItem())
        }
    }

    @Test
    fun `loadMeals retries from Error to Success`() = runTest {
        repository.exceptionToThrow = RuntimeException("Network error")
        val viewModel = createViewModel()

        viewModel.mealsState.test {
            assertIs<UIState.Loading>(awaitItem())
            assertIs<UIState.Error>(awaitItem())

            repository.exceptionToThrow = null
            repository.mealsToReturn = testMeals

            viewModel.loadMeals()

            assertIs<UIState.Loading>(awaitItem())
            val success = awaitItem()
            assertIs<UIState.Success<List<Meal>>>(success)
            assertEquals(testMeals, success.data)
        }
    }

    private val searchMeals = listOf(
        Meal(idMeal = "1", strMeal = "Beef Pie", strMealThumb = "https://example.com/1.png"),
        Meal(idMeal = "2", strMeal = "Beef Stew", strMealThumb = "https://example.com/2.png"),
        Meal(idMeal = "3", strMeal = "Pork Roast", strMealThumb = "https://example.com/3.png"),
    )

    /** Applies [query] and returns the names in the settled filtered list. */
    private fun TestScope.filteredNamesFor(viewModel: MealListViewModel, query: String): List<String> {
        backgroundScope.launch { viewModel.filteredMealsState.collect {} }
        viewModel.onSearchQueryChange(query)
        advanceUntilIdle()
        val state = viewModel.filteredMealsState.value
        assertIs<UIState.Success<List<Meal>>>(state)
        return state.data.map { it.strMeal }
    }

    @Test
    fun `empty search query shows every meal`() = runTest {
        repository.mealsToReturn = searchMeals
        val viewModel = createViewModel()

        assertEquals(listOf("Beef Pie", "Beef Stew", "Pork Roast"), filteredNamesFor(viewModel, ""))
    }

    @Test
    fun `whitespace-only search query shows every meal`() = runTest {
        repository.mealsToReturn = searchMeals
        val viewModel = createViewModel()

        assertEquals(listOf("Beef Pie", "Beef Stew", "Pork Roast"), filteredNamesFor(viewModel, "   "))
    }

    @Test
    fun `search ignores letter case`() = runTest {
        repository.mealsToReturn = searchMeals
        val viewModel = createViewModel()

        assertEquals(listOf("Beef Pie", "Beef Stew"), filteredNamesFor(viewModel, "bEEF"))
    }

    @Test
    fun `search matches part of the name`() = runTest {
        repository.mealsToReturn = searchMeals
        val viewModel = createViewModel()

        assertEquals(listOf("Beef Stew"), filteredNamesFor(viewModel, "ste"))
    }

    @Test
    fun `search with no match shows an empty list`() = runTest {
        repository.mealsToReturn = searchMeals
        val viewModel = createViewModel()

        assertEquals(emptyList(), filteredNamesFor(viewModel, "chicken"))
    }

    @Test
    fun `onSearch records the submitted query`() = runTest {
        val viewModel = createViewModel()

        viewModel.onSearchQueryChange(" beef ")
        viewModel.onSearch()

        assertEquals(listOf("beef"), viewModel.recentQueries.value)
    }

    @Test
    fun `typing alone does not record a query`() = runTest {
        val viewModel = createViewModel()

        viewModel.onSearchQueryChange("b")
        viewModel.onSearchQueryChange("be")

        assertEquals(emptyList(), viewModel.recentQueries.value)
    }

    @Test
    fun `selecting a recent query searches it again and moves it to the front`() = runTest {
        repository.mealsToReturn = searchMeals
        val history = SearchHistory()
        history.record("pork")
        history.record("stew")
        val viewModel = createViewModel(searchHistory = history)

        viewModel.onRecentQuerySelect("pork")

        assertEquals(listOf("Pork Roast"), filteredNamesFor(viewModel, viewModel.searchQuery.value))
        assertEquals(listOf("pork", "stew"), viewModel.recentQueries.value)
    }

    @Test
    fun `the history is shared between meal lists`() = runTest {
        val history = SearchHistory()
        val beef = createViewModel("Beef", history)
        val chicken = createViewModel("Chicken", history)

        beef.onSearchQueryChange("pie")
        beef.onSearch()

        assertEquals(listOf("pie"), chicken.recentQueries.value)
    }
}
