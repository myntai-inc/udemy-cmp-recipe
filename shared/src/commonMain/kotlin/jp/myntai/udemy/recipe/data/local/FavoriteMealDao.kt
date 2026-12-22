package jp.myntai.udemy.recipe.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import jp.myntai.udemy.recipe.data.model.FavoriteMeal
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteMealDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(meal: FavoriteMeal)

    @Delete
    suspend fun delete(meal: FavoriteMeal)

    @Query("SELECT * FROM favorite_meals")
    fun getAll(): Flow<List<FavoriteMeal>>

    @Query("SELECT COUNT(*) FROM favorite_meals")
    suspend fun count(): Int

    /** Counts and inserts in one transaction, so no other write can land in between. */
    @Transaction
    suspend fun insertIfBelow(meal: FavoriteMeal, limit: Int): Boolean {
        if (count() >= limit) return false
        insert(meal)
        return true
    }
}
