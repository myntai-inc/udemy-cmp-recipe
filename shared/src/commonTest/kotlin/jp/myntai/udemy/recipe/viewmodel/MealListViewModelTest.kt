package jp.myntai.udemy.recipe.viewmodel

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import jp.myntai.udemy.recipe.data.model.FavoriteMeal
import jp.myntai.udemy.recipe.data.model.Meal
import jp.myntai.udemy.recipe.repository.FakeMealRepository
import kotlinx.coroutines.CompletableDeferred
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
    private fun createViewModel(category: String = "Beef") =
        MealListViewModel(SavedStateHandle(mapOf("category" to category)), repository)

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
    fun `marks the meals saved as favorites`() = runTest {
        repository.mealsToReturn = searchMeals
        repository.addFavorite(
            FavoriteMeal(idMeal = "2", strMeal = "Beef Stew", strMealThumb = "https://example.com/2.png"),
        )
        val viewModel = createViewModel()
        backgroundScope.launch { viewModel.favoriteKeys.collect {} }
        advanceUntilIdle()

        val marked = searchMeals.filter { it.favoriteKey() in viewModel.favoriteKeys.value }
        assertEquals(listOf("Beef Stew"), marked.map { it.strMeal })
    }

    @Test
    fun `selectCategory loads the meals of the selected category`() = runTest {
        val viewModel = createViewModel("Beef")
        advanceUntilIdle()
        repository.mealsToReturn = testMeals

        viewModel.selectCategory("Chicken")
        advanceUntilIdle()

        assertEquals("Chicken", viewModel.selectedCategory.value)
        val state = viewModel.mealsState.value
        assertIs<UIState.Success<List<Meal>>>(state)
        assertEquals(testMeals, state.data)
    }

    @Test
    fun `marks only the favorited meal when two meals share a name`() = runTest {
        repository.mealsToReturn = listOf(
            Meal(idMeal = "10", strMeal = "Pancakes", strMealThumb = "https://example.com/10.png"),
            Meal(idMeal = "11", strMeal = "Pancakes", strMealThumb = "https://example.com/11.png"),
        )
        repository.addFavorite(
            FavoriteMeal(idMeal = "10", strMeal = "Pancakes", strMealThumb = "https://example.com/10.png"),
        )
        val viewModel = createViewModel()
        backgroundScope.launch { viewModel.favoriteKeys.collect {} }
        advanceUntilIdle()

        val marked = repository.mealsToReturn.filter { it.favoriteKey() in viewModel.favoriteKeys.value }
        assertEquals(listOf("10"), marked.map { it.idMeal })
    }

    @Test
    fun `a late result of an earlier category does not replace the selected one`() = runTest {
        val chicken =
            listOf(Meal(idMeal = "20", strMeal = "Chicken Curry", strMealThumb = "https://example.com/20.png"))
        val seafood = listOf(Meal(idMeal = "30", strMeal = "Fish Pie", strMealThumb = "https://example.com/30.png"))
        repository.mealsByCategory = mapOf("Chicken" to chicken, "Seafood" to seafood)
        val chickenGate = CompletableDeferred<Unit>()
        repository.mealsGates["Chicken"] = chickenGate
        val viewModel = createViewModel("Beef")
        advanceUntilIdle()

        viewModel.selectCategory("Chicken") // slow
        viewModel.selectCategory("Seafood") // fast
        advanceUntilIdle()
        chickenGate.complete(Unit) // the Chicken result arrives last
        advanceUntilIdle()

        assertEquals("Seafood", viewModel.selectedCategory.value)
        val state = viewModel.mealsState.value
        assertIs<UIState.Success<List<Meal>>>(state)
        assertEquals(seafood, state.data)
    }
}
