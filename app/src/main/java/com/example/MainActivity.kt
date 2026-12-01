package com.example

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.SmsType
import com.example.data.model.TenantEntity
import com.example.data.model.YearMonthHelper
import com.example.ui.components.AddEditTenantDialog
import com.example.ui.components.MonthStartBatchDialog
import com.example.ui.components.RecordPaymentDialog
import com.example.ui.components.SettingsAndTemplatesDialog
import com.example.ui.components.SmsPreviewSendDialog
import com.example.ui.components.uiCopy
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.PaymentHistoryScreen
import com.example.ui.screens.SmsSystemScreen
import com.example.ui.screens.TenantDetailScreen
import com.example.ui.theme.RentLedgerTheme
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.RentLedgerViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RentLedgerTheme {
                RentLedgerApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RentLedgerApp(
    viewModel: RentLedgerViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val pendingSmsDraft by viewModel.pendingSmsDraft.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    // Refresh SIM/permission status when returning from system Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSimStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    var showTenantDialog by remember { mutableStateOf(false) }
    var editingTenant by remember { mutableStateOf<TenantEntity?>(null) }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var paymentTargetTenant by remember { mutableStateOf<TenantEntity?>(null) }
    var paymentTargetMonth by remember { mutableStateOf(YearMonthHelper.currentYearMonth()) }
    var showMonthStartBatchDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshSimStatus()
    }

    val isBn = state.settings.isBangla
    val copy = uiCopy(isBn)

    val detailTenant = state.selectedTenantDetailId?.let { id ->
        state.tenants.firstOrNull { it.id == id }
    }

    if (detailTenant != null) {
        val breakdown = remember(detailTenant, state.allPayments) {
            viewModel.getTenantBreakdown(detailTenant)
        }
        val tenantPayments = remember(detailTenant, state.allPayments) {
            state.allPayments.filter { it.tenantId == detailTenant.id }
        }
        TenantDetailScreen(
            tenant = detailTenant,
            isBangla = isBn,
            monthlyBreakdown = breakdown,
            tenantPayments = tenantPayments,
            onBack = { viewModel.openTenantDetail(null) },
            onEditTenant = { tenant ->
                editingTenant = tenant
                showTenantDialog = true
            },
            onDeleteTenant = { tenant ->
                viewModel.deleteTenant(tenant)
            },
            onRecordPaymentForMonth = { tenant, month ->
                paymentTargetTenant = tenant
                paymentTargetMonth = month
                showPaymentDialog = true
            },
            onSendDueReminder = { summary ->
                viewModel.prepareDueReminderSms(summary)
            },
            onSendConfirmationSms = { item ->
                viewModel.prepareConfirmationSms(item)
            },
            onDeletePayment = { payment ->
                viewModel.deletePayment(payment)
            }
        )
    } else {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = copy.appTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        ),
                        actions = {
                            IconButton(
                                onClick = { showSettingsDialog = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("top_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Settings,
                                    contentDescription = copy.editTemplates
                                )
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar {
                            AppTab.entries.forEach { tab ->
                                val selected = state.activeTab == tab
                                val (label, icon) = tabInfo(tab, selected, copy)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = { Icon(icon, contentDescription = label) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail {
                            AppTab.entries.forEach { tab ->
                                val selected = state.activeTab == tab
                                val (label, icon) = tabInfo(tab, selected, copy)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = { Icon(icon, contentDescription = label) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        val contentModifier = Modifier.widthIn(max = 760.dp)
                        when (state.activeTab) {
                            AppTab.OVERVIEW -> OverviewScreen(
                                state = state,
                                onPreviousMonth = { viewModel.shiftSelectedMonth(-1) },
                                onNextMonth = { viewModel.shiftSelectedMonth(1) },
                                onAddTenantClick = {
                                    editingTenant = null
                                    showTenantDialog = true
                                },
                                onRecordPaymentClick = { tenant ->
                                    paymentTargetTenant = tenant
                                    paymentTargetMonth = state.selectedMonth
                                    showPaymentDialog = true
                                },
                                onOpenTenantDetail = { id -> viewModel.openTenantDetail(id) },
                                onQuickSmsClick = { summary ->
                                    if (summary.dueThisMonth > 0L) {
                                        viewModel.prepareDueReminderSms(summary)
                                    } else {
                                        val latestPayment = summary.paymentsInMonth.firstOrNull()
                                        if (latestPayment != null) {
                                            viewModel.prepareConfirmationSms(
                                                com.example.data.model.PaymentWithTenant(
                                                    payment = latestPayment,
                                                    tenantName = summary.tenant.name,
                                                    unitLabel = summary.tenant.unitLabel,
                                                    phone = summary.tenant.phone
                                                )
                                            )
                                        } else {
                                            viewModel.prepareMonthStartSms(summary.tenant, state.selectedMonth)
                                        }
                                    }
                                },
                                onMonthStartReminderAllClick = { showMonthStartBatchDialog = true },
                                modifier = contentModifier
                            )

                            AppTab.PAYMENTS -> PaymentHistoryScreen(
                                state = state,
                                onViewModeChange = viewModel::setPaymentHistoryViewMode,
                                onMonthFilterChange = viewModel::setPaymentMonthFilter,
                                onMethodFilterChange = viewModel::setPaymentMethodFilter,
                                onSearchChange = viewModel::setPaymentSearchQuery,
                                onRecordPaymentClick = {
                                    paymentTargetTenant = null
                                    paymentTargetMonth = state.selectedMonth
                                    showPaymentDialog = true
                                },
                                onSendConfirmationSms = viewModel::prepareConfirmationSms,
                                onDeletePayment = viewModel::deletePayment,
                                modifier = contentModifier
                            )

                            AppTab.SMS -> SmsSystemScreen(
                                state = state,
                                onRefreshSimStatus = viewModel::refreshSimStatus,
                                onSelectSmsMode = { mode ->
                                    viewModel.updateSettings { it.copy(preferredSmsMode = mode) }
                                },
                                onOpenSimSettings = { viewModel.smsDispatcher.openSimNetworkSettings() },
                                onOpenAppSettings = { viewModel.smsDispatcher.openAppSettings() },
                                onOpenTemplatesSettings = { showSettingsDialog = true },
                                onSendDueSingle = viewModel::prepareDueReminderSms,
                                onSendDueAll = { dueList ->
                                    if (state.simStatus.hasSendSmsPermission) {
                                        viewModel.sendBatchSmsViaSim(
                                            recipients = dueList,
                                            smsType = SmsType.DUE_REMINDER,
                                            yearMonth = state.selectedMonth
                                        )
                                    } else {
                                        dueList.firstOrNull()?.let { viewModel.prepareDueReminderSms(it) }
                                    }
                                },
                                onOpenMonthStartBatch = { showMonthStartBatchDialog = true },
                                onSendMonthStartSingle = { tenant ->
                                    viewModel.prepareMonthStartSms(tenant, state.selectedMonth)
                                },
                                onSendPaymentConfirmation = viewModel::prepareConfirmationSms,
                                modifier = contentModifier
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTenantDialog) {
        AddEditTenantDialog(
            initialTenant = editingTenant,
            defaultStartMonth = state.selectedMonth,
            isBangla = isBn,
            onDismiss = {
                showTenantDialog = false
                editingTenant = null
            },
            onSave = { tenant ->
                viewModel.saveTenant(tenant)
                showTenantDialog = false
                editingTenant = null
            }
        )
    }

    if (showPaymentDialog && state.tenants.isNotEmpty()) {
        RecordPaymentDialog(
            tenants = state.tenants,
            allPayments = state.allPayments,
            initialTenant = paymentTargetTenant,
            initialBillingMonth = paymentTargetMonth,
            settings = state.settings,
            onDismiss = { showPaymentDialog = false },
            onSavePayment = { tenant, amount, method, month, paidAtMillis, note, sendSmsAfter ->
                showPaymentDialog = false
                viewModel.recordPayment(
                    tenant = tenant,
                    amount = amount,
                    method = method,
                    billingYearMonth = month,
                    paidAtMillis = paidAtMillis,
                    referenceNote = note,
                    openConfirmationSmsAfterSave = sendSmsAfter
                )
            }
        )
    }

    pendingSmsDraft?.let { draft ->
        SmsPreviewSendDialog(
            draft = draft,
            settings = state.settings,
            simStatus = state.simStatus,
            onRefreshSimStatus = viewModel::refreshSimStatus,
            onSend = { message, mode ->
                viewModel.dispatchSingleSms(
                    tenant = draft.tenant,
                    smsType = draft.smsType,
                    message = message,
                    mode = mode,
                    relatedPaymentId = draft.relatedPaymentId
                )
            },
            onDismiss = viewModel::dismissSmsDraft
        )
    }

    if (showMonthStartBatchDialog) {
        val activeSummaries = state.tenantMonthSummaries.filter { it.tenant.isActive }
        MonthStartBatchDialog(
            summaries = activeSummaries,
            selectedMonth = state.selectedMonth,
            isBangla = isBn,
            hasSimPermission = state.simStatus.hasSendSmsPermission,
            onGrantPermission = { smsPermissionLauncher.launch(Manifest.permission.SEND_SMS) },
            onSendBatchViaSim = { chosen ->
                showMonthStartBatchDialog = false
                viewModel.sendBatchSmsViaSim(
                    recipients = chosen,
                    smsType = SmsType.MONTH_START_REMINDER,
                    yearMonth = state.selectedMonth
                )
            },
            onOpenSingleDraft = { tenant ->
                showMonthStartBatchDialog = false
                viewModel.prepareMonthStartSms(tenant, state.selectedMonth)
            },
            onDismiss = { showMonthStartBatchDialog = false }
        )
    }

    if (showSettingsDialog) {
        SettingsAndTemplatesDialog(
            settings = state.settings,
            onSaveSettings = { updated ->
                viewModel.updateSettings { updated }
                showSettingsDialog = false
            },
            onDismiss = { showSettingsDialog = false }
        )
    }
}

private fun tabInfo(
    tab: AppTab,
    selected: Boolean,
    copy: com.example.ui.components.UiCopy
) = when (tab) {
    AppTab.OVERVIEW -> copy.tabOverview to if (selected) Icons.Filled.Home else Icons.Outlined.Home
    AppTab.PAYMENTS -> copy.tabPayments to if (selected) Icons.Filled.ReceiptLong else Icons.Outlined.ReceiptLong
    AppTab.SMS -> copy.tabSms to if (selected) Icons.Filled.Sms else Icons.Outlined.Sms
}
