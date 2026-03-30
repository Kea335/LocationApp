package com.i.locationapp.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable


@Entity
class Place(
    @ColumnInfo(name = "name") var name: String,
    @ColumnInfo(name = "latitude") var latitude: Double,
    @ColumnInfo(name = "longitude") var longitude: Double,
    @ColumnInfo(name = "image") var image: ByteArray? = null,
    @ColumnInfo(name = "image2") var image2: ByteArray? = null,
    @ColumnInfo(name = "image3") var image3: ByteArray? = null,
    @ColumnInfo(name = "notes") var notes: String = ""
) : Serializable{
    @PrimaryKey(autoGenerate = true) var id = 0
}