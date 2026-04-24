package com.kisanswap.kisanswap14.data.repository

import com.kisanswap.kisanswap14.data.local.TransactionDao
import com.kisanswap.kisanswap14.data.model.GroupMessage
import com.kisanswap.kisanswap14.data.model.HireRequest
import com.kisanswap.kisanswap14.data.model.MarketItem
import com.kisanswap.kisanswap14.data.model.Purchase
import com.kisanswap.kisanswap14.data.model.Transaction
import com.kisanswap.kisanswap14.data.model.UserGroup
import com.kisanswap.kisanswap14.data.model.VillageGroup
import com.kisanswap.kisanswap14.data.model.WorkRequest
import com.kisanswap.kisanswap14.data.model.MandiResponse
import com.kisanswap.kisanswap14.data.remote.MandiApiService
import com.kisanswap.kisanswap14.data.remote.PlantNetApiService
import com.kisanswap.kisanswap14.data.remote.WeatherApiService
import com.kisanswap.kisanswap14.data.model.Todo
import com.kisanswap.kisanswap14.data.model.WeatherResponse
import com.kisanswap.kisanswap14.data.model.WeatherCache
import com.kisanswap.kisanswap14.data.model.Main
import com.kisanswap.kisanswap14.data.model.Weather
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import okhttp3.MultipartBody
import okhttp3.ResponseBody
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TransactionRepository @Inject constructor(
    private val transactionDao: TransactionDao,
    private val weatherApiService: WeatherApiService,
    private val plantNetApiService: PlantNetApiService,
    private val mandiApiService: MandiApiService
) {
    fun getAllTransactions(): Flow<List<Transaction>> = transactionDao.getAllTransactions()

    // Hire Requests logic
    fun getAllHireRequests(): Flow<List<HireRequest>> = transactionDao.getAllHireRequests()
    suspend fun addHireRequest(hireRequest: HireRequest) = transactionDao.insertHireRequest(hireRequest)
    suspend fun updateHireRequestStatus(id: Int, status: String) = transactionDao.updateHireRequestStatus(id, status)
    suspend fun deleteHireRequest(id: Int) = transactionDao.deleteHireRequest(id)
    suspend fun deleteIncomingHireRequests() = transactionDao.deleteIncomingHireRequests()

    suspend fun getMandiPrices(apiKey: String, state: String? = null, district: String? = null): MandiResponse {
        return try {
            val response = mandiApiService.getMandiPrices(apiKey = apiKey, state = state, district = district)
            if (response.records.isNotEmpty()) {
                transactionDao.clearMandiCache()
                transactionDao.insertMandiRecords(response.records)
            }
            response
        } catch (e: Exception) {
            val cachedRecords = transactionDao.getMandiCache()
            MandiResponse(cachedRecords)
        }
    }

    suspend fun getWeather(city: String, apiKey: String, lang: String = "kn"): WeatherResponse {
        return try {
            val response = weatherApiService.getWeather(city, apiKey, lang = lang)
            transactionDao.insertWeatherCache(
                WeatherCache(
                    temp = response.main.temp,
                    humidity = response.main.humidity,
                    description = response.weather.firstOrNull()?.description ?: "",
                    cityName = response.name
                )
            )
            response
        } catch (e: Exception) {
            val cached = transactionDao.getWeatherCache()
            if (cached != null) {
                WeatherResponse(
                    main = Main(cached.temp, cached.humidity),
                    weather = listOf(Weather(cached.description, "")),
                    name = cached.cityName
                )
            } else {
                throw e
            }
        }
    }

    suspend fun identifyPlant(apiKey: String, images: List<MultipartBody.Part>): ResponseBody {
        return plantNetApiService.identifyPlant(apiKey, images)
    }


    fun getBalance(): Flow<Int> {
        return combine(
            transactionDao.getTotalEarned(),
            transactionDao.getTotalSpent()
        ) { earned, spent ->
            (earned ?: 0) - (spent ?: 0)
        }
    }

    suspend fun addTransaction(transaction: Transaction) {
        transactionDao.insertTransaction(transaction)
    }

    suspend fun joinGroup(villageName: String) {
        transactionDao.joinGroup(UserGroup(villageName))
    }

    fun getJoinedGroups(): Flow<List<UserGroup>> = transactionDao.getJoinedGroups()

    suspend fun addWorkRequest(workRequest: WorkRequest) {
        transactionDao.insertWorkRequest(workRequest)
    }

    fun getAllWorkRequests(): Flow<List<WorkRequest>> = transactionDao.getAllWorkRequests()
    suspend fun updateWorkRequestStatus(id: Int, status: String) = transactionDao.updateWorkRequestStatus(id, status)

    suspend fun addPurchase(purchase: Purchase) {
        transactionDao.insertPurchase(purchase)
    }

    fun getAllPurchases(): Flow<List<Purchase>> = transactionDao.getAllPurchases()

    // Market Items
    fun getMarketItems(category: String, query: String = ""): Flow<List<MarketItem>> {
        return if (query.isBlank()) {
            transactionDao.getMarketItemsByCategory(category)
        } else {
            transactionDao.searchMarketItems(category, query)
        }
    }
    
    suspend fun insertMarketItem(item: MarketItem) = transactionDao.insertMarketItem(item)
    suspend fun insertMarketItems(items: List<MarketItem>) = transactionDao.insertMarketItems(items)

    // Available Groups
    fun getAvailableGroups(): Flow<List<VillageGroup>> = transactionDao.getAvailableGroups()

    suspend fun insertAvailableGroup(group: VillageGroup) = transactionDao.insertAvailableGroup(group)

    // Group Messages
    fun getMessagesForGroup(villageName: String): Flow<List<GroupMessage>> = transactionDao.getMessagesForGroup(villageName)
    
    suspend fun sendMessage(message: GroupMessage) = transactionDao.insertMessage(message)

    // Supabase Todos
    suspend fun getTodos(client: io.github.jan.supabase.SupabaseClient): List<Todo> {
        return try {
            client.postgrest["todos"].select().decodeList<Todo>()
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun insertTodo(client: io.github.jan.supabase.SupabaseClient, todo: Todo) {
        client.postgrest["todos"].insert(todo)
    }

    suspend fun updateTodo(client: io.github.jan.supabase.SupabaseClient, id: Int, isCompleted: Boolean) {
        client.postgrest["todos"].update(
            {
                set("is_completed", isCompleted)
            }
        ) {
            filter {
                Todo::id eq id
            }
        }
    }

    suspend fun deleteTodo(client: io.github.jan.supabase.SupabaseClient, id: Int) {
        client.postgrest["todos"].delete {
            filter {
                Todo::id eq id
            }
        }
    }
}
