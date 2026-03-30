package com.i.locationapp.romdb

import androidx.room.Database
import androidx.room.RoomDatabase
import com.i.locationapp.model.Place

@Database(entities = [Place::class], version = 2, exportSchema = false)
abstract class PlaceDatabase : RoomDatabase(){
    abstract fun placeDao(): PlaceDao
}