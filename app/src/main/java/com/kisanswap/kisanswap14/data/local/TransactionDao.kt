package com.kisanswap.kisanswap14.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.kisanswap.kisanswap14.data.model.HireRequest
import com.kisanswap.kisanswap14.data.model.MarketItem
import com.kisanswap.kisanswap14.data.model.Purchase
import com.kisanswap.kisanswap14.data.model.Transaction
import com.kisanswap.kisanswap14.data.model.UserGroup
import com.kisanswap.kisanswap14.data.model.VillageGroup
import com.kisanswap.kisanswap14.data.model.WorkRequest
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun getAllTransactions(): Flow<List<Transaction>>

    @Insert
    suspend fun insertTransaction(transaction: Transaction)

    @Query("SELECT SUM(amount) FROM transactions WHERE type = 'EARN'")
    fun getTotalEarned(): Flow<Int?>

    @Query("SELECT SUM(amount) FROM transactions WHERE type = 'SPEND'")
    fun getTotalSpent(): Flow<Int?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun joinGroup(group: UserGroup)

    @Query("SELECT * FROM user_groups")
    fun getJoinedGroups(): Flow<List<UserGroup>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkRequest(workRequest: WorkRequest)

    @Query("SELECT * FROM work_requests ORDER BY id DESC")
    fun getAllWorkRequests(): Flow<List<WorkRequest>>

    @Insert
    suspend fun insertPurchase(purchase: Purchase)

    @Query("SELECT * FROM purchases ORDER BY timestamp DESC")
    fun getAllPurchases(): Flow<List<Purchase>>

    // Market Items (Manually Updatable)
    @Query("SELECT * FROM market_items WHERE category = :category")
    fun getMarketItemsByCategory(category: String): Flow<List<MarketItem>>

    @Query("SELECT * FROM market_items WHERE category = :category AND (title LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%')")
    fun searchMarketItems(category: String, query: String): Flow<List<MarketItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMarketItem(item: MarketItem)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMarketItems(items: List<MarketItem>)

    @Query("DELETE FROM market_items")
    suspend fun clearMarketItems()

    // Village Groups (Manually Updatable)
    @Query("SELECT * FROM available_groups")
    fun getAvailableGroups(): Flow<List<VillageGroup>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAvailableGroup(group: VillageGroup)

    // Group Messages
    @Query("SELECT * FROM group_messages WHERE villageName = :villageName ORDER BY timestamp ASC")
    fun getMessagesForGroup(villageName: String): Flow<List<com.kisanswap.kisanswap14.data.model.GroupMessage>>

    @Insert
    suspend fun insertMessage(message: com.kisanswap.kisanswap14.data.model.GroupMessage)

    // Mandi Records Cache
    @Query("SELECT * FROM mandi_cache")
    suspend fun getMandiCache(): List<com.kisanswap.kisanswap14.data.model.MandiRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMandiRecords(records: List<com.kisanswap.kisanswap14.data.model.MandiRecord>)

    @Query("DELETE FROM mandi_cache")
    suspend fun clearMandiCache()

    // Weather Cache
    @Query("SELECT * FROM weather_cache WHERE id = 0")
    suspend fun getWeatherCache(): com.kisanswap.kisanswap14.data.model.WeatherCache?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeatherCache(cache: com.kisanswap.kisanswap14.data.model.WeatherCache)

    // Hire Requests
    @Query("SELECT * FROM hire_requests ORDER BY timestamp DESC")
    fun getAllHireRequests(): Flow<List<HireRequest>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHireRequest(hireRequest: HireRequest)

    @Query("UPDATE hire_requests SET status = :status WHERE id = :id")
    suspend fun updateHireRequestStatus(id: Int, status: String)

    @Query("UPDATE work_requests SET status = :status WHERE id = :id")
    suspend fun updateWorkRequestStatus(id: Int, status: String)

    @Query("DELETE FROM hire_requests WHERE id = :id")
    suspend fun deleteHireRequest(id: Int)

    @Query("DELETE FROM hire_requests WHERE senderName != 'ನೀವು (You)'")
    suspend fun deleteIncomingHireRequests()
}
