package com.example.data.repository

import com.example.data.local.RentLedgerDao
import com.example.data.local.SettingsSource
import com.example.data.model.AppSettings
import com.example.data.model.MonthlyLedgerSummary
import com.example.data.model.PaymentEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentWithTenant
import com.example.data.model.RentStatus
import com.example.data.model.SmsDeliveryStatus
import com.example.data.model.SmsLogEntity
import com.example.data.model.TenantEntity
import com.example.data.model.TenantMonthSummary
import com.example.data.model.YearMonthHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RentLedgerRepository(
    private val dao: RentLedgerDao,
    private val settingsStore: SettingsSource
) {
    val tenantsFlow: Flow<List<TenantEntity>> = dao.observeAllTenants()
    val paymentsFlow: Flow<List<PaymentEntity>> = dao.observeAllPayments()
    val smsLogsFlow: Flow<List<SmsLogEntity>> = dao.observeAllSmsLogs()
    val settingsFlow: Flow<AppSettings> = settingsStore.settingsFlow

    suspend fun saveTenant(tenant: TenantEntity): Long {
        return if (tenant.id == 0L) {
            dao.insertTenant(tenant)
        } else {
            dao.updateTenant(tenant)
            tenant.id
        }
    }

    suspend fun deleteTenant(tenant: TenantEntity) = dao.deleteTenant(tenant)

    suspend fun recordPayment(payment: PaymentEntity): Long = dao.insertPayment(payment)

    suspend fun markPaymentSmsSent(paymentId: Long, sent: Boolean = true) =
        dao.markPaymentSmsSent(paymentId, sent)

    suspend fun deletePayment(payment: PaymentEntity) = dao.deletePayment(payment)

    suspend fun insertSmsLog(log: SmsLogEntity): Long = dao.insertSmsLog(log)

    suspend fun updateSmsLogStatus(logId: Long, status: SmsDeliveryStatus, detail: String) =
        dao.updateSmsLogStatus(logId, status, detail)

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) =
        settingsStore.updateSettings(transform)

    fun buildPaymentsWithTenant(
        tenants: List<TenantEntity>,
        payments: List<PaymentEntity>
    ): List<PaymentWithTenant> {
        val tenantMap = tenants.associateBy { it.id }
        return payments.mapNotNull { payment ->
            val tenant = tenantMap[payment.tenantId] ?: return@mapNotNull null
            PaymentWithTenant(
                payment = payment,
                tenantName = tenant.name,
                unitLabel = tenant.unitLabel,
                phone = tenant.phone
            )
        }
    }

    fun buildTenantMonthSummaries(
        tenants: List<TenantEntity>,
        payments: List<PaymentEntity>,
        targetYearMonth: String,
        currentYearMonth: String = YearMonthHelper.currentYearMonth()
    ): List<TenantMonthSummary> {
        val targetIdx = YearMonthHelper.toIndex(targetYearMonth)
        val currentIdx = YearMonthHelper.toIndex(currentYearMonth)
        val maxDueCheckIdx = maxOf(targetIdx, currentIdx)
        val paymentsByTenant = payments.groupBy { it.tenantId }

        return tenants.filter { tenant ->
            val startIdx = YearMonthHelper.toIndex(tenant.startYearMonth)
            val hasPaymentInMonth = paymentsByTenant[tenant.id]?.any { it.billingYearMonth == targetYearMonth } == true
            (tenant.isActive && startIdx <= targetIdx) || hasPaymentInMonth
        }.map { tenant ->
            val tenantPayments = paymentsByTenant[tenant.id].orEmpty()
            val paymentsInMonth = tenantPayments.filter { it.billingYearMonth == targetYearMonth }
            val paidThisMonth = paymentsInMonth.sumOf { it.amount }
            val expected = if (tenant.isActive || paymentsInMonth.isNotEmpty()) tenant.monthlyRent else 0L
            val dueThisMonth = (expected - paidThisMonth).coerceAtLeast(0L)

            val startIdx = YearMonthHelper.toIndex(tenant.startYearMonth)
            val totalAccumulatedDue = if (!tenant.isActive) {
                dueThisMonth
            } else {
                val endIdx = minOf(maxDueCheckIdx, YearMonthHelper.toIndex(currentYearMonth))
                if (endIdx < startIdx) {
                    dueThisMonth
                } else {
                    (startIdx..endIdx).sumOf { idx ->
                        val ym = YearMonthHelper.fromIndex(idx)
                        val paidInYm = tenantPayments
                            .filter { it.billingYearMonth == ym }
                            .sumOf { it.amount }
                        (tenant.monthlyRent - paidInYm).coerceAtLeast(0L)
                    }
                }
            }

            val status = when {
                dueThisMonth <= 0L && expected > 0L -> RentStatus.PAID
                paidThisMonth > 0L && dueThisMonth > 0L -> RentStatus.PARTIAL
                else -> RentStatus.DUE
            }

            TenantMonthSummary(
                tenant = tenant,
                yearMonth = targetYearMonth,
                expectedRent = expected,
                paidThisMonth = paidThisMonth,
                dueThisMonth = dueThisMonth,
                totalAccumulatedDue = totalAccumulatedDue,
                paymentsInMonth = paymentsInMonth.sortedByDescending { it.paidAtMillis },
                status = status
            )
        }
    }

    fun buildAllMonthsLedger(
        tenants: List<TenantEntity>,
        payments: List<PaymentEntity>,
        currentYearMonth: String = YearMonthHelper.currentYearMonth()
    ): List<MonthlyLedgerSummary> {
        if (tenants.isEmpty() && payments.isEmpty()) {
            return listOf(
                MonthlyLedgerSummary(
                    yearMonth = currentYearMonth,
                    expectedTotal = 0L,
                    collectedTotal = 0L,
                    dueTotal = 0L,
                    cashTotal = 0L,
                    bankTotal = 0L,
                    bkashTotal = 0L,
                    paymentCount = 0,
                    paidTenantCount = 0,
                    dueTenantCount = 0
                )
            )
        }

        val candidateIndices = buildList {
            add(YearMonthHelper.toIndex(currentYearMonth))
            tenants.forEach { add(YearMonthHelper.toIndex(it.startYearMonth)) }
            payments.forEach { add(YearMonthHelper.toIndex(it.billingYearMonth)) }
        }
        val minIdx = candidateIndices.minOrNull() ?: YearMonthHelper.toIndex(currentYearMonth)
        val maxIdx = candidateIndices.maxOrNull() ?: YearMonthHelper.toIndex(currentYearMonth)

        return (maxIdx downTo minIdx).map { idx ->
            val ym = YearMonthHelper.fromIndex(idx)
            val summaries = buildTenantMonthSummaries(tenants, payments, ym, currentYearMonth)
            val monthPayments = payments.filter { it.billingYearMonth == ym }
            val expected = summaries.sumOf { it.expectedRent }
            val collected = monthPayments.sumOf { it.amount }
            val due = summaries.sumOf { it.dueThisMonth }
            val cash = monthPayments.filter { it.method == PaymentMethod.CASH }.sumOf { it.amount }
            val bank = monthPayments.filter { it.method == PaymentMethod.BANK }.sumOf { it.amount }
            val bkash = monthPayments.filter { it.method == PaymentMethod.BKASH }.sumOf { it.amount }
            val paidCount = summaries.count { it.status == RentStatus.PAID }
            val dueCount = summaries.count { it.dueThisMonth > 0L }

            MonthlyLedgerSummary(
                yearMonth = ym,
                expectedTotal = expected,
                collectedTotal = collected,
                dueTotal = due,
                cashTotal = cash,
                bankTotal = bank,
                bkashTotal = bkash,
                paymentCount = monthPayments.size,
                paidTenantCount = paidCount,
                dueTenantCount = dueCount
            )
        }
    }

    fun buildTenantAllMonthsBreakdown(
        tenant: TenantEntity,
        payments: List<PaymentEntity>,
        currentYearMonth: String = YearMonthHelper.currentYearMonth()
    ): List<TenantMonthSummary> {
        val tenantPayments = payments.filter { it.tenantId == tenant.id }
        val startIdx = YearMonthHelper.toIndex(tenant.startYearMonth)
        val currentIdx = YearMonthHelper.toIndex(currentYearMonth)
        val paymentMinIdx = tenantPayments.minOfOrNull { YearMonthHelper.toIndex(it.billingYearMonth) }
        val paymentMaxIdx = tenantPayments.maxOfOrNull { YearMonthHelper.toIndex(it.billingYearMonth) }
        val minIdx = listOfNotNull(startIdx, paymentMinIdx).minOrNull() ?: startIdx
        val maxIdx = listOfNotNull(currentIdx, paymentMaxIdx).maxOrNull() ?: currentIdx

        return (maxIdx downTo minIdx).map { idx ->
            val ym = YearMonthHelper.fromIndex(idx)
            val inMonth = tenantPayments.filter { it.billingYearMonth == ym }.sortedByDescending { it.paidAtMillis }
            val paid = inMonth.sumOf { it.amount }
            val expected = if (tenant.isActive || inMonth.isNotEmpty()) tenant.monthlyRent else 0L
            val due = (expected - paid).coerceAtLeast(0L)
            val status = when {
                due <= 0L && expected > 0L -> RentStatus.PAID
                paid > 0L && due > 0L -> RentStatus.PARTIAL
                else -> RentStatus.DUE
            }
            TenantMonthSummary(
                tenant = tenant,
                yearMonth = ym,
                expectedRent = expected,
                paidThisMonth = paid,
                dueThisMonth = due,
                totalAccumulatedDue = due,
                paymentsInMonth = inMonth,
                status = status
            )
        }
    }
}
