package com.example.tutafins.data.db

import androidx.room.TypeConverter
import java.math.BigDecimal

class Converters {
    @TypeConverter
    fun fromBigDecimal(value: BigDecimal?): String? {
        return value?.toPlainString()
    }

    @TypeConverter
    fun toBigDecimal(value: String?): BigDecimal? {
        return if (value.isNullOrBlank()) null else try {
            BigDecimal(value)
        } catch (_: Exception) {
            BigDecimal.ZERO
        }
    }
}
