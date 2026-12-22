package jp.myntai.udemy.recipe.viewmodel

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import jp.myntai.udemy.recipe.data.model.FavoriteMeal
import jp.myntai.udemy.recipe.data.model.MealDetail
import jp.myntai.udemy.recipe.repository.FakeMealRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class MealDetailViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeMealRepository

    private val testMealDetail = MealDetail(
        idMeal = "123",
        strMeal = "Test Meal",
        strCategory = "Beef",
        strArea = "British",
        strInstructions = "Test instructions",
        strMealThumb = "https://example.com/meal.png",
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

    // The ViewModel reads its meal id from the SavedStateHandle (typed nav route)
    // and loads in init, mirroring how Koin/Navigation provide it at runtime.
    private fun createViewModel(idMeal: String = "123") =
        MealDetailViewModel(SavedStateHandle(mapOf("idMeal" to idMeal)), repository)

    @Test
    fun `emits Loading then Success`() = runTest {
        repository.mealDetailToReturn = testMealDetail
        val viewModel = createViewModel()

        viewModel.mealDetailState.test {
            assertIs<UIState.Loading>(awaitItem())

            val success = awaitItem()
            assertIs<UIState.Success<MealDetail>>(success)
            assertEquals(testMealDetail, success.data)
        }
    }

    @Test
    fun `emits Error when null returned`() = runTest {
        repository.mealDetailToReturn = null
        val viewModel = createViewModel("999")

        viewModel.mealDetailState.test {
            assertIs<UIState.Loading>(awaitItem())

            val error = awaitItem()
            assertIs<UIState.Error>(error)
            assertEquals("Meal not found", error.message)
        }
    }

    @Test
    fun `emits Error when exception thrown`() = runTest {
        repository.exceptionToThrow = RuntimeException("Network error")
        val viewModel = createViewModel()

        viewModel.mealDetailState.test {
            assertIs<UIState.Loading>(awaitItem())

            val error = awaitItem()
            assertIs<UIState.Error>(error)
        }
    }

    @Test
    fun `toggleFavorite adds favorite when not favorited`() = runTest {
        val viewModel = createViewModel()

        viewModel.isFavoriteState.test {
            assertEquals(false, awaitItem())

            viewModel.toggleFavorite(testMealDetail)

            assertEquals(true, awaitItem())
        }
    }

    @Test
    fun `toggleFavorite removes favorite when already favorited`() = runTest {
        val viewModel = createViewModel()

        viewModel.isFavoriteState.test {
            assertEquals(false, awaitItem())

            // Add favorite first
            viewModel.toggleFavorite(testMealDetail)
            assertEquals(true, awaitItem())

            // Remove favorite
            viewModel.toggleFavorite(testMealDetail)
            assertEquals(false, awaitItem())
        }
    }

    @Test
    fun `toggleFavorite sets userMessage on failure`() = runTest {
        val viewModel = createViewModel()
        repository.addFavoriteException = RuntimeException("DB error")

        assertNull(viewModel.userMessage.value)
        viewModel.toggleFavorite(testMealDetail)
        advanceUntilIdle()
        assertEquals("Failed to update favorite. Please try again.", viewModel.userMessage.value)

        viewModel.messageShown()
        assertNull(viewModel.userMessage.value)
    }

    @Test
    fun `toggleFavorite refuses to add beyond the limit`() = runTest {
        repeat(MealDetailViewModel.MAX_FAVORITES) { i ->
            repository.addFavorite(FavoriteMeal(idMeal = "f$i", strMeal = "Meal $i", strMealThumb = "t"))
        }
        repository.mealDetailToReturn = testMealDetail
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.toggleFavorite(testMealDetail)
        advanceUntilIdle()

        assertEquals(MealDetailViewModel.MAX_FAVORITES, repository.getFavorites().first().size)
        assertEquals("You can save up to 20 favorites.", viewModel.userMessage.value)
    }

    @Test
    fun `two screens adding at the same time cannot exceed the limit`() = runTest {
        repeat(MealDetailViewModel.MAX_FAVORITES - 1) { i ->
            repository.addFavorite(FavoriteMeal(idMeal = "f$i", strMeal = "Meal $i", strMealThumb = "t"))
        }
        val other = testMealDetail.copy(idMeal = "456", strMeal = "Other Meal")
        repository.mealDetailToReturn = testMealDetail
        val first = createViewModel("123")
        val second = createViewModel("456")
        advanceUntilIdle()
        val slowWrite = CompletableDeferred<Unit>()
        repository.addFavoriteGate = slowWrite

        first.toggleFavorite(testMealDetail)
        second.toggleFavorite(other)
        advanceUntilIdle()
        slowWrite.complete(Unit)
        advanceUntilIdle()

        assertEquals(MealDetailViewModel.MAX_FAVORITES, repository.getFavorites().first().size)
    }
}
