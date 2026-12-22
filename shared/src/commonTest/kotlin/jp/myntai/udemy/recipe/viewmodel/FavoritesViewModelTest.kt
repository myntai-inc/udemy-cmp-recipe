package jp.myntai.udemy.recipe.viewmodel

import app.cash.turbine.test
import jp.myntai.udemy.recipe.data.model.FavoriteMeal
import jp.myntai.udemy.recipe.repository.FakeMealRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

@OptIn(ExperimentalCoroutinesApi::class)
class FavoritesViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var repository: FakeMealRepository

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = FakeMealRepository()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `emits Success with an empty list when there are no favorites`() = runTest {
        val viewModel = FavoritesViewModel(repository)

        viewModel.favoritesState.test {
            val state = awaitItem()
            assertIs<UIState.Success<List<FavoriteMeal>>>(state)
            assertEquals(emptyList(), state.data)
        }
    }

    @Test
    fun `emits the favorites saved in the repository`() = runTest {
        val beefPie = FavoriteMeal(idMeal = "1", strMeal = "Beef Pie", strMealThumb = "https://example.com/1.png")
        repository.addFavorite(beefPie)
        val viewModel = FavoritesViewModel(repository)

        viewModel.favoritesState.test {
            val state = awaitItem()
            assertIs<UIState.Success<List<FavoriteMeal>>>(state)
            assertEquals(listOf(beefPie), state.data)
        }
    }

    @Test
    fun `sorts favorites by meal name, ignoring case`() = runTest {
        repository.addFavorite(FavoriteMeal(idMeal = "1", strMeal = "Teriyaki Chicken", strMealThumb = "t"))
        repository.addFavorite(FavoriteMeal(idMeal = "2", strMeal = "Beef Pie", strMealThumb = "b"))
        repository.addFavorite(FavoriteMeal(idMeal = "3", strMeal = "apple Crumble", strMealThumb = "a"))
        val viewModel = FavoritesViewModel(repository)

        viewModel.favoritesState.test {
            val state = awaitItem()
            assertIs<UIState.Success<List<FavoriteMeal>>>(state)
            assertEquals(listOf("apple Crumble", "Beef Pie", "Teriyaki Chicken"), state.data.map { it.strMeal })
        }
    }
}
