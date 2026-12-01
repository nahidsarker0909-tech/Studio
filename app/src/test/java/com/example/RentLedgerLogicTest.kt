package com.example

import com.example.data.local.RentLedgerDao
import com.example.data.local.SettingsSource
import com.example.data.model.AppSettings
import com.example.data.model.PaymentEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.RentStatus
import com.example.data.model.SmsDeliveryStatus
import com.example.data.model.SmsLogEntity
import com.example.data.model.TenantEntity
import com.example.data.model.YearMonthHelper
import com.example.data.repository.RentLedgerRepository
import com.example.data.sms.SmsDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RentLedgerLogicTest {

    private class FakeDao : RentLedgerDao {
        override fun observeAllTenants(): Flow<List<TenantEntity>> = emptyFlow()
        override fun observeAllPayments(): Flow<List<PaymentEntity>> = emptyFlow()
        override fun observeAllSmsLogs(): Flow<List<SmsLogEntity>> = emptyFlow()
        override suspend fun insertTenant(tenant: TenantEntity): Long = 1L
        override suspend fun updateTenant(tenant: TenantEntity) {}
        override suspend fun deleteTenant(tenant: TenantEntity) {}
        override suspend fun insertPayment(payment: PaymentEntity): Long = 1L
        override suspend fun markPaymentSmsSent(paymentId: Long, sent: Boolean) {}
        override suspend fun deletePayment(payment: PaymentEntity) {}
        override suspend fun insertSmsLog(log: SmsLogEntity): Long = 1L
        override suspend fun updateSmsLogStatus(logId: Long, status: SmsDeliveryStatus, detail: String) {}
    }

    private class FakeSettingsSource : SettingsSource {
        override val settingsFlow: Flow<AppSettings> = emptyFlow()
        override suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {}
    }

    @Test
    fun yearMonthHelper_handlesYearBoundaryAndRange() {
        assertEquals("2026-01", YearMonthHelper.shift("2025-12", 1))
        assertEquals("2025-11", YearMonthHelper.shift("2026-01", -2))
        val range = YearMonthHelper.rangeInclusive("2025-11", "2026-02")
        assertEquals(listOf("2025-11", "2025-12", "2026-01", "2026-02"), range)
    }

    @Test
    fun repository_calculatesMethodTotalsAndPreviousMonthsDue() {
        val repo = RentLedgerRepository(FakeDao(), FakeSettingsSource())

        val tenant = TenantEntity(
            id = 1L,
            name = "Karim",
            phone = "01700000000",
            unitLabel = "3B",
            monthlyRent = 10000L,
            startYearMonth = "2026-10"
        )
        val payments = listOf(
            PaymentEntity(
                id = 1L,
                tenantId = 1L,
                amount = 6000L,
                method = PaymentMethod.BKASH,
                billingYearMonth = "2026-10",
                paidAtMillis = 1_700_000_000_000L
            ),
            PaymentEntity(
                id = 2L,
                tenantId = 1L,
                amount = 4000L,
                method = PaymentMethod.CASH,
                billingYearMonth = "2026-10",
                paidAtMillis = 1_700_100_000_000L
            ),
            PaymentEntity(
                id = 3L,
                tenantId = 1L,
                amount = 5000L,
                method = PaymentMethod.BANK,
                billingYearMonth = "2026-11",
                paidAtMillis = 1_700_200_000_000L
            )
        )

        val summaries = repo.buildTenantMonthSummaries(
            tenants = listOf(tenant),
            payments = payments,
            targetYearMonth = "2026-12",
            currentYearMonth = "2026-12"
        )
        assertEquals(1, summaries.size)
        val dec = summaries.first()
        assertEquals(RentStatus.DUE, dec.status)
        assertEquals(10000L, dec.dueThisMonth)
        // Oct paid in full (0 due), Nov 5000 due, Dec 10000 due => 15000 total due
        assertEquals(15000L, dec.totalAccumulatedDue)

        val archive = repo.buildAllMonthsLedger(
            tenants = listOf(tenant),
            payments = payments,
            currentYearMonth = "2026-12"
        )
        val oct = archive.first { it.yearMonth == "2026-10" }
        assertEquals(10000L, oct.collectedTotal)
        assertEquals(4000L, oct.cashTotal)
        assertEquals(6000L, oct.bkashTotal)
        assertEquals(0L, oct.dueTotal)
    }

    @Test
    fun smsDispatcher_rendersPlaceholdersCleanly() {
        val tenant = TenantEntity(
            id = 1L,
            name = "Rafiq",
            phone = "01811111111",
            unitLabel = "4A",
            monthlyRent = 15000L
        )
        val settings = AppSettings(buildingName = "Green View", isBangla = false)
        val body = SmsDispatcher.renderTemplate(
            template = "Hi {name} ({flat}), paid {amount} via {method} for {month}. Due: {due}. - {building}",
            settings = settings,
            tenant = tenant,
            yearMonth = "2026-12",
            amountPaid = 10000L,
            dueAmount = 5000L,
            method = PaymentMethod.BKASH
        )
        assertTrue(body.contains("Rafiq"))
        assertTrue(body.contains("4A"))
        assertTrue(body.contains("10,000"))
        assertTrue(body.contains("bKash"))
        assertTrue(body.contains("Dec 2026"))
        assertTrue(body.contains("5,000"))
        assertTrue(body.contains("Green View"))
    }
}
