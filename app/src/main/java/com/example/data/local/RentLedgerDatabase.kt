package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.data.model.PaymentEntity
import com.example.data.model.SmsLogEntity
import com.example.data.model.TenantEntity

@Database(
    entities = [TenantEntity::class, PaymentEntity::class, SmsLogEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class RentLedgerDatabase : RoomDatabase() {
    abstract fun rentLedgerDao(): RentLedgerDao

    companion object {
        @Volatile
        private var INSTANCE: RentLedgerDatabase? = null

        fun getInstance(context: Context): RentLedgerDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RentLedgerDatabase::class.java,
                    "rent_ledger.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
