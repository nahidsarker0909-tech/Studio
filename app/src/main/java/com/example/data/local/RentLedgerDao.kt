package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.PaymentEntity
import com.example.data.model.SmsDeliveryStatus
import com.example.data.model.SmsLogEntity
import com.example.data.model.TenantEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RentLedgerDao {
    @Query("SELECT * FROM tenants ORDER BY isActive DESC, unitLabel ASC, name ASC")
    fun observeAllTenants(): Flow<List<TenantEntity>>

    @Query("SELECT * FROM payments ORDER BY paidAtMillis DESC, id DESC")
    fun observeAllPayments(): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM sms_logs ORDER BY sentAtMillis DESC, id DESC")
    fun observeAllSmsLogs(): Flow<List<SmsLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTenant(tenant: TenantEntity): Long

    @Update
    suspend fun updateTenant(tenant: TenantEntity)

    @Delete
    suspend fun deleteTenant(tenant: TenantEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: PaymentEntity): Long

    @Query("UPDATE payments SET smsConfirmationSent = :sent WHERE id = :paymentId")
    suspend fun markPaymentSmsSent(paymentId: Long, sent: Boolean)

    @Delete
    suspend fun deletePayment(payment: PaymentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSmsLog(log: SmsLogEntity): Long

    @Query("UPDATE sms_logs SET deliveryStatus = :status, statusDetail = :detail WHERE id = :logId")
    suspend fun updateSmsLogStatus(logId: Long, status: SmsDeliveryStatus, detail: String)
}
