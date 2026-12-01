package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.RentLedgerDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.model.AppSettings
import com.example.data.model.MonthlyLedgerSummary
import com.example.data.model.PaymentEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentWithTenant
import com.example.data.model.SmsDeliveryStatus
import com.example.data.model.SmsLogEntity
import com.example.data.model.SmsSendMode
import com.example.data.model.SmsType
import com.example.data.model.TenantEntity
import com.example.data.model.TenantMonthSummary
import com.example.data.model.YearMonthHelper
import com.example.data.repository.RentLedgerRepository
import com.example.data.sms.SimDeviceStatus
import com.example.data.sms.SmsDispatcher
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab {
    OVERVIEW,
    PAYMENTS,
    SMS
}

enum class PaymentHistoryViewMode {
    TIMELINE,
    MONTHLY_ARCHIVE
}

data class SmsDraft(
    val tenant: TenantEntity,
    val smsType: SmsType,
    val billingYearMonth: String,
    val message: String,
    val relatedPaymentId: Long? = null
)

data class RentLedgerUiState(
    val activeTab: AppTab = AppTab.OVERVIEW,
    val selectedMonth: String = YearMonthHelper.currentYearMonth(),
    val selectedTenantDetailId: Long? = null,
    val paymentHistoryViewMode: PaymentHistoryViewMode = PaymentHistoryViewMode.TIMELINE,
    val paymentMonthFilter: String? = null,
    val paymentMethodFilter: PaymentMethod? = null,
    val paymentSearchQuery: String = "",
    val tenants: List<TenantEntity> = emptyList(),
    val allPayments: List<PaymentEntity> = emptyList(),
    val paymentsWithTenant: List<PaymentWithTenant> = emptyList(),
    val filteredPayments: List<PaymentWithTenant> = emptyList(),
    val tenantMonthSummaries: List<TenantMonthSummary> = emptyList(),
    val dueTenantSummaries: List<TenantMonthSummary> = emptyList(),
    val monthlyArchive: List<MonthlyLedgerSummary> = emptyList(),
    val selectedMonthSummary: MonthlyLedgerSummary? = null,
    val smsLogs: List<SmsLogEntity> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val simStatus: SimDeviceStatus = SimDeviceStatus(
        hasSendSmsPermission = false,
        hasTelephonyHardware = false,
        isSimReady = false,
        operatorName = ""
    )
)

class RentLedgerViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val database = RentLedgerDatabase.getInstance(application)
    private val settingsStore = SettingsDataStore(application)
    private val repository = RentLedgerRepository(database.rentLedgerDao(), settingsStore)

    val smsDispatcher = SmsDispatcher(application) { logId, status, detail ->
        viewModelScope.launch {
            repository.updateSmsLogStatus(logId, status, detail)
        }
    }

    private val _activeTab = MutableStateFlow(AppTab.OVERVIEW)
    private val _selectedMonth = MutableStateFlow(YearMonthHelper.currentYearMonth())
    private val _selectedTenantDetailId = MutableStateFlow<Long?>(null)
    private val _paymentHistoryViewMode = MutableStateFlow(PaymentHistoryViewMode.TIMELINE)
    private val _paymentMonthFilter = MutableStateFlow<String?>(null)
    private val _paymentMethodFilter = MutableStateFlow<PaymentMethod?>(null)
    private val _paymentSearchQuery = MutableStateFlow("")
    private val _simStatus = MutableStateFlow(smsDispatcher.getSimDeviceStatus())

    private val _pendingSmsDraft = MutableStateFlow<SmsDraft?>(null)
    val pendingSmsDraft: StateFlow<SmsDraft?> = _pendingSmsDraft.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessages = _snackbarMessages.asSharedFlow()

    init {
        smsDispatcher.registerReceiver()
    }

    override fun onCleared() {
        super.onCleared()
        smsDispatcher.unregisterReceiver()
    }

    private data class FilterState(
        val activeTab: AppTab,
        val selectedMonth: String,
        val selectedTenantId: Long?,
        val viewMode: PaymentHistoryViewMode,
        val monthFilter: String?,
        val methodFilter: PaymentMethod?,
        val searchQuery: String,
        val simStatus: SimDeviceStatus
    )

    private val filterFlow = combine(
        _activeTab,
        _selectedMonth,
        _selectedTenantDetailId,
        _paymentHistoryViewMode,
        _paymentMonthFilter,
        _paymentMethodFilter,
        _paymentSearchQuery,
        _simStatus
    ) { values ->
        FilterState(
            activeTab = values[0] as AppTab,
            selectedMonth = values[1] as String,
            selectedTenantId = values[2] as Long?,
            viewMode = values[3] as PaymentHistoryViewMode,
            monthFilter = values[4] as String?,
            methodFilter = values[5] as PaymentMethod?,
            searchQuery = values[6] as String,
            simStatus = values[7] as SimDeviceStatus
        )
    }

    val uiState: StateFlow<RentLedgerUiState> = combine(
        repository.tenantsFlow,
        repository.paymentsFlow,
        repository.smsLogsFlow,
        repository.settingsFlow,
        filterFlow
    ) { tenants, payments, smsLogs, settings, filter ->
        val currentYm = YearMonthHelper.currentYearMonth()
        val summaries = repository.buildTenantMonthSummaries(
            tenants = tenants,
            payments = payments,
            targetYearMonth = filter.selectedMonth,
            currentYearMonth = currentYm
        )
        val dueSummaries = summaries.filter { it.dueThisMonth > 0L || it.totalAccumulatedDue > 0L }
        val monthlyArchive = repository.buildAllMonthsLedger(
            tenants = tenants,
            payments = payments,
            currentYearMonth = currentYm
        )
        val selectedMonthLedger = monthlyArchive.firstOrNull { it.yearMonth == filter.selectedMonth }
        val paymentsWithTenant = repository.buildPaymentsWithTenant(tenants, payments)
        val q = filter.searchQuery.trim().lowercase()
        val filteredPayments = paymentsWithTenant.filter { item ->
            val monthOk = filter.monthFilter == null || item.payment.billingYearMonth == filter.monthFilter
            val methodOk = filter.methodFilter == null || item.payment.method == filter.methodFilter
            val queryOk = q.isEmpty() ||
                item.tenantName.lowercase().contains(q) ||
                item.unitLabel.lowercase().contains(q) ||
                item.payment.referenceNote.lowercase().contains(q)
            monthOk && methodOk && queryOk
        }

        RentLedgerUiState(
            activeTab = filter.activeTab,
            selectedMonth = filter.selectedMonth,
            selectedTenantDetailId = filter.selectedTenantId,
            paymentHistoryViewMode = filter.viewMode,
            paymentMonthFilter = filter.monthFilter,
            paymentMethodFilter = filter.methodFilter,
            paymentSearchQuery = filter.searchQuery,
            tenants = tenants,
            allPayments = payments,
            paymentsWithTenant = paymentsWithTenant,
            filteredPayments = filteredPayments,
            tenantMonthSummaries = summaries,
            dueTenantSummaries = dueSummaries,
            monthlyArchive = monthlyArchive,
            selectedMonthSummary = selectedMonthLedger,
            smsLogs = smsLogs,
            settings = settings,
            simStatus = filter.simStatus
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = RentLedgerUiState(simStatus = smsDispatcher.getSimDeviceStatus())
    )

    fun refreshSimStatus() {
        _simStatus.value = smsDispatcher.getSimDeviceStatus()
    }

    fun selectTab(tab: AppTab) {
        _activeTab.value = tab
    }

    fun shiftSelectedMonth(delta: Int) {
        _selectedMonth.value = YearMonthHelper.shift(_selectedMonth.value, delta)
    }

    fun setSelectedMonth(yearMonth: String) {
        _selectedMonth.value = yearMonth
    }

    fun openTenantDetail(tenantId: Long?) {
        _selectedTenantDetailId.value = tenantId
    }

    fun setPaymentHistoryViewMode(mode: PaymentHistoryViewMode) {
        _paymentHistoryViewMode.value = mode
    }

    fun setPaymentMonthFilter(yearMonth: String?) {
        _paymentMonthFilter.value = yearMonth
    }

    fun setPaymentMethodFilter(method: PaymentMethod?) {
        _paymentMethodFilter.value = method
    }

    fun setPaymentSearchQuery(query: String) {
        _paymentSearchQuery.value = query
    }

    fun getTenantBreakdown(tenant: TenantEntity): List<TenantMonthSummary> {
        return repository.buildTenantAllMonthsBreakdown(
            tenant = tenant,
            payments = uiState.value.allPayments
        )
    }

    fun saveTenant(tenant: TenantEntity) {
        viewModelScope.launch {
            repository.saveTenant(tenant)
            val msg = if (uiState.value.settings.isBangla) {
                "${tenant.name} সংরক্ষিত হয়েছে"
            } else {
                "Saved ${tenant.name}"
            }
            _snackbarMessages.tryEmit(msg)
        }
    }

    fun deleteTenant(tenant: TenantEntity) {
        viewModelScope.launch {
            if (_selectedTenantDetailId.value == tenant.id) {
                _selectedTenantDetailId.value = null
            }
            repository.deleteTenant(tenant)
            val msg = if (uiState.value.settings.isBangla) {
                "${tenant.name} মুছে ফেলা হয়েছে"
            } else {
                "Deleted ${tenant.name}"
            }
            _snackbarMessages.tryEmit(msg)
        }
    }

    fun recordPayment(
        tenant: TenantEntity,
        amount: Long,
        method: PaymentMethod,
        billingYearMonth: String,
        paidAtMillis: Long,
        referenceNote: String,
        openConfirmationSmsAfterSave: Boolean
    ) {
        viewModelScope.launch {
            val paymentId = repository.recordPayment(
                PaymentEntity(
                    tenantId = tenant.id,
                    amount = amount,
                    method = method,
                    billingYearMonth = billingYearMonth,
                    paidAtMillis = paidAtMillis,
                    referenceNote = referenceNote.trim(),
                    smsConfirmationSent = false
                )
            )
            val settings = uiState.value.settings
            val msg = if (settings.isBangla) {
                "${tenant.name}: ৳${SmsDispatcher.formatMoney(amount)} (${method.labelEn}) জমা হয়েছে"
            } else {
                "Recorded ৳${SmsDispatcher.formatMoney(amount)} (${method.labelEn}) for ${tenant.name}"
            }
            _snackbarMessages.tryEmit(msg)

            if (openConfirmationSmsAfterSave) {
                val paidInMonthAfter = uiState.value.allPayments
                    .filter { it.tenantId == tenant.id && it.billingYearMonth == billingYearMonth }
                    .sumOf { it.amount } + amount
                val remainingDue = (tenant.monthlyRent - paidInMonthAfter).coerceAtLeast(0L)
                val body = SmsDispatcher.renderTemplate(
                    template = settings.confirmationTemplate,
                    settings = settings,
                    tenant = tenant,
                    yearMonth = billingYearMonth,
                    amountPaid = amount,
                    dueAmount = remainingDue,
                    method = method,
                    paidAtMillis = paidAtMillis
                )
                _pendingSmsDraft.value = SmsDraft(
                    tenant = tenant,
                    smsType = SmsType.PAYMENT_CONFIRMATION,
                    billingYearMonth = billingYearMonth,
                    message = body,
                    relatedPaymentId = paymentId
                )
            }
        }
    }

    fun deletePayment(payment: PaymentEntity) {
        viewModelScope.launch {
            repository.deletePayment(payment)
            val msg = if (uiState.value.settings.isBangla) {
                "পেমেন্ট রেকর্ড মুছে ফেলা হয়েছে"
            } else {
                "Payment deleted"
            }
            _snackbarMessages.tryEmit(msg)
        }
    }

    fun prepareConfirmationSms(item: PaymentWithTenant) {
        val state = uiState.value
        val tenant = state.tenants.firstOrNull { it.id == item.payment.tenantId } ?: return
        val paidInMonth = state.allPayments
            .filter { it.tenantId == tenant.id && it.billingYearMonth == item.payment.billingYearMonth }
            .sumOf { it.amount }
        val due = (tenant.monthlyRent - paidInMonth).coerceAtLeast(0L)
        val body = SmsDispatcher.renderTemplate(
            template = state.settings.confirmationTemplate,
            settings = state.settings,
            tenant = tenant,
            yearMonth = item.payment.billingYearMonth,
            amountPaid = item.payment.amount,
            dueAmount = due,
            method = item.payment.method,
            paidAtMillis = item.payment.paidAtMillis
        )
        _pendingSmsDraft.value = SmsDraft(
            tenant = tenant,
            smsType = SmsType.PAYMENT_CONFIRMATION,
            billingYearMonth = item.payment.billingYearMonth,
            message = body,
            relatedPaymentId = item.payment.id
        )
    }

    fun prepareDueReminderSms(summary: TenantMonthSummary) {
        val state = uiState.value
        val dueAmount = if (summary.dueThisMonth > 0L) summary.dueThisMonth else summary.totalAccumulatedDue
        val body = SmsDispatcher.renderTemplate(
            template = state.settings.dueReminderTemplate,
            settings = state.settings,
            tenant = summary.tenant,
            yearMonth = summary.yearMonth,
            dueAmount = dueAmount
        )
        _pendingSmsDraft.value = SmsDraft(
            tenant = summary.tenant,
            smsType = SmsType.DUE_REMINDER,
            billingYearMonth = summary.yearMonth,
            message = body
        )
    }

    fun prepareMonthStartSms(tenant: TenantEntity, yearMonth: String) {
        val state = uiState.value
        val body = SmsDispatcher.renderTemplate(
            template = state.settings.monthStartTemplate,
            settings = state.settings,
            tenant = tenant,
            yearMonth = yearMonth,
            dueAmount = tenant.monthlyRent
        )
        _pendingSmsDraft.value = SmsDraft(
            tenant = tenant,
            smsType = SmsType.MONTH_START_REMINDER,
            billingYearMonth = yearMonth,
            message = body
        )
    }

    fun dismissSmsDraft() {
        _pendingSmsDraft.value = null
    }

    fun dispatchSingleSms(
        tenant: TenantEntity,
        smsType: SmsType,
        message: String,
        mode: SmsSendMode,
        relatedPaymentId: Long? = null
    ) {
        viewModelScope.launch {
            val isBn = uiState.value.settings.isBangla
            if (mode == SmsSendMode.DIRECT_SIM) {
                val logId = repository.insertSmsLog(
                    SmsLogEntity(
                        tenantId = tenant.id,
                        tenantName = tenant.name,
                        phoneNumber = tenant.phone,
                        smsType = smsType,
                        sendMode = SmsSendMode.DIRECT_SIM,
                        messageBody = message,
                        deliveryStatus = SmsDeliveryStatus.PENDING,
                        statusDetail = "Dispatching via SIM..."
                    )
                )
                val result = smsDispatcher.sendViaSim(
                    logId = logId,
                    phoneNumber = tenant.phone,
                    message = message
                )
                if (result.isSuccess) {
                    if (relatedPaymentId != null) {
                        repository.markPaymentSmsSent(relatedPaymentId, true)
                    }
                    _snackbarMessages.tryEmit(
                        if (isBn) "${tenant.name}-কে SIM দিয়ে SMS পাঠানো হচ্ছে"
                        else "Sending SMS via SIM to ${tenant.name}"
                    )
                } else {
                    val err = result.exceptionOrNull()?.localizedMessage ?: "Failed"
                    repository.updateSmsLogStatus(logId, SmsDeliveryStatus.FAILED, err)
                    _snackbarMessages.tryEmit(
                        if (isBn) "SMS ব্যর্থ: $err" else "SMS failed: $err"
                    )
                }
            } else {
                val logId = repository.insertSmsLog(
                    SmsLogEntity(
                        tenantId = tenant.id,
                        tenantName = tenant.name,
                        phoneNumber = tenant.phone,
                        smsType = smsType,
                        sendMode = SmsSendMode.SMS_APP_INTENT,
                        messageBody = message,
                        deliveryStatus = SmsDeliveryStatus.OPENED_SMS_APP,
                        statusDetail = "Opened device Messages app"
                    )
                )
                val result = smsDispatcher.openSmsApp(tenant.phone, message)
                if (result.isSuccess) {
                    if (relatedPaymentId != null) {
                        repository.markPaymentSmsSent(relatedPaymentId, true)
                    }
                } else {
                    val err = result.exceptionOrNull()?.localizedMessage ?: "No SMS app found"
                    repository.updateSmsLogStatus(logId, SmsDeliveryStatus.FAILED, err)
                    _snackbarMessages.tryEmit(
                        if (isBn) "SMS অ্যাপ খোলা যায়নি: $err" else "Could not open SMS app: $err"
                    )
                }
            }
            _pendingSmsDraft.value = null
        }
    }

    fun sendBatchSmsViaSim(
        recipients: List<TenantMonthSummary>,
        smsType: SmsType,
        yearMonth: String
    ) {
        viewModelScope.launch {
            val state = uiState.value
            val isBn = state.settings.isBangla
            if (!state.simStatus.hasSendSmsPermission) {
                _snackbarMessages.tryEmit(
                    if (isBn) "একাধিক SMS একসাথে পাঠাতে SEND_SMS Permission দিন"
                    else "Grant SEND_SMS permission for batch SIM sending"
                )
                return@launch
            }
            var queuedCount = 0
            recipients.forEach { summary ->
                val tenant = summary.tenant
                val template = when (smsType) {
                    SmsType.DUE_REMINDER -> state.settings.dueReminderTemplate
                    SmsType.MONTH_START_REMINDER -> state.settings.monthStartTemplate
                    SmsType.PAYMENT_CONFIRMATION -> state.settings.confirmationTemplate
                }
                val dueAmt = if (summary.dueThisMonth > 0L) summary.dueThisMonth else summary.totalAccumulatedDue
                val body = SmsDispatcher.renderTemplate(
                    template = template,
                    settings = state.settings,
                    tenant = tenant,
                    yearMonth = yearMonth,
                    dueAmount = dueAmt
                )
                val logId = repository.insertSmsLog(
                    SmsLogEntity(
                        tenantId = tenant.id,
                        tenantName = tenant.name,
                        phoneNumber = tenant.phone,
                        smsType = smsType,
                        sendMode = SmsSendMode.DIRECT_SIM,
                        messageBody = body,
                        deliveryStatus = SmsDeliveryStatus.PENDING,
                        statusDetail = "Batch dispatch via SIM..."
                    )
                )
                val res = smsDispatcher.sendViaSim(logId, tenant.phone, body)
                if (res.isSuccess) {
                    queuedCount++
                } else {
                    repository.updateSmsLogStatus(
                        logId,
                        SmsDeliveryStatus.FAILED,
                        res.exceptionOrNull()?.localizedMessage ?: "Send error"
                    )
                }
            }
            _snackbarMessages.tryEmit(
                if (isBn) "${queuedCount} জন ভাড়াটিয়াকে SIM দিয়ে SMS পাঠানো হচ্ছে"
                else "Sending SMS via SIM to $queuedCount tenants"
            )
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            repository.updateSettings(transform)
        }
    }
}
