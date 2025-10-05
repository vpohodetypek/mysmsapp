package com.example.mysmsapp.data

import androidx.room.TypeConverter

class DatabaseConverters {
    @TypeConverter
    fun fromBoolean(value: Boolean): Int = if (value) 1 else 0

    @TypeConverter
    fun toBoolean(value: Int): Boolean = value == 1
}


