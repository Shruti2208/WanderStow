package com.shruti.wanderstow.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.shruti.wanderstow.trips.data.local.TripDao
import com.shruti.wanderstow.trips.data.local.TripEntity

@Database(entities = [TripEntity::class], version = 1, exportSchema = true)
internal abstract class WanderStowDatabase : RoomDatabase() {
    abstract fun tripDao(): TripDao
}
