package com.kisanswap.kisanswap14.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.kisanswap.kisanswap14.data.model.GroupMessage
import com.kisanswap.kisanswap14.data.model.MarketItem
import com.kisanswap.kisanswap14.data.model.Purchase
import com.kisanswap.kisanswap14.data.model.Transaction
import com.kisanswap.kisanswap14.data.model.UserGroup
import com.kisanswap.kisanswap14.data.model.VillageGroup
import com.kisanswap.kisanswap14.data.model.MandiRecord
import com.kisanswap.kisanswap14.data.model.WeatherCache
import com.kisanswap.kisanswap14.data.model.WorkRequest
import com.kisanswap.kisanswap14.data.model.HireRequest

@Database(entities = [Transaction::class, UserGroup::class, WorkRequest::class, Purchase::class, MarketItem::class, VillageGroup::class, GroupMessage::class, MandiRecord::class, WeatherCache::class, HireRequest::class], version = 11, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
}
