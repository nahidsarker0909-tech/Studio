package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.MonthlyLedgerSummary
import com.example.data.model.PaymentEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentWithTenant
import com.example.data.model.YearMonthHelper
import com.example.data.sms.SmsDispatcher
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyLedgerStateCard
import com.example.ui.components.PaymentMethodChip
import com.example.ui.components.uiCopy
import com.example.ui.theme.BankMethodFg
import com.example.ui.theme.BkashMethodFg
import com.example.ui.theme.CashMethodFg
import com.example.ui.theme.DueRedFg
import com.example.ui.theme.PaidGreenBg
import com.example.ui.theme.PaidGreenFg
import com.example.ui.viewmodel.PaymentHistoryViewMode
import com.example.ui.viewmodel.RentLedgerUiState

@Composable
fun PaymentHistoryScreen(
    state: RentLedgerUiState,
    onViewModeChange: (PaymentHistoryViewMode) -> Unit,
    onMonthFilterChange: (String?) -> Unit,
    onMethodFilterChange: (PaymentMethod?) -> Unit,
    onSearchChange: (String) -> Unit,
    onRecordPaymentClick: () -> Unit,
    onSendConfirmationSms: (PaymentWithTenant) -> Unit,
    onDeletePayment: (PaymentEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val isBn = state.settings.isBangla
    val copy = uiCopy(isBn)
    var paymentToDelete by remember { mutableStateOf<PaymentEntity?>(null) }

    val totalFiltered = state.filteredPayments.sumOf { it.payment.amount }
    val cashFiltered = state.filteredPayments.filter { it.payment.method == PaymentMethod.CASH }.sumOf { it.payment.amount }
    val bankFiltered = state.filteredPayments.filter { it.payment.method == PaymentMethod.BANK }.sumOf { it.payment.amount }
    val bkashFiltered = state.filteredPayments.filter { it.payment.method == PaymentMethod.BKASH }.sumOf { it.payment.amount }

    val availableMonths = remember(state.monthlyArchive) {
        state.monthlyArchive.map { it.yearMonth }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isBn) "৩. পেমেন্ট হিস্ট্রি ও মাসভিত্তিক হিসাব" else "Payment History & Monthly Ledger",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = onRecordPaymentClick,
                    enabled = state.tenants.isNotEmpty(),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("payments_add_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isBn) "জমা" else "Add")
                }
            }
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = state.paymentHistoryViewMode == PaymentHistoryViewMode.TIMELINE,
                    onClick = { onViewModeChange(PaymentHistoryViewMode.TIMELINE) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("history_mode_timeline")
                ) {
                    Text(copy.timelineTab, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                SegmentedButton(
                    selected = state.paymentHistoryViewMode == PaymentHistoryViewMode.MONTHLY_ARCHIVE,
                    onClick = { onViewModeChange(PaymentHistoryViewMode.MONTHLY_ARCHIVE) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("history_mode_archive")
                ) {
                    Text(copy.previousMonthsTab, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        if (state.paymentHistoryViewMode == PaymentHistoryViewMode.TIMELINE) {
            item {
                OutlinedTextField(
                    value = state.paymentSearchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text(copy.searchPlaceholder) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payment_search_input")
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = state.paymentMethodFilter == null,
                            onClick = { onMethodFilterChange(null) },
                            label = { Text(copy.allMethods) },
                            modifier = Modifier.testTag("filter_method_all")
                        )
                        PaymentMethod.entries.forEach { method ->
                            FilterChip(
                                selected = state.paymentMethodFilter == method,
                                onClick = {
                                    onMethodFilterChange(if (state.paymentMethodFilter == method) null else method)
                                },
                                label = { Text(method.labelEn) },
                                modifier = Modifier.testTag("filter_method_${method.name.lowercase()}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = state.paymentMonthFilter == null,
                            onClick = { onMonthFilterChange(null) },
                            label = { Text(copy.allMonths) },
                            modifier = Modifier.testTag("filter_month_all")
                        )
                        availableMonths.forEach { ym ->
                            FilterChip(
                                selected = state.paymentMonthFilter == ym,
                                onClick = {
                                    onMonthFilterChange(if (state.paymentMonthFilter == ym) null else ym)
                                },
                                label = { Text(YearMonthHelper.displayLabel(ym, isBangla = false)) }
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isBn) "মোট আদায় (${state.filteredPayments.size}টি লেনদেন)" else "Total Collected (${state.filteredPayments.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "৳${SmsDispatcher.formatMoney(totalFiltered)}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MethodMiniTotal("Cash", cashFiltered, CashMethodFg)
                            MethodMiniTotal("Bank", bankFiltered, BankMethodFg)
                            MethodMiniTotal("bKash", bkashFiltered, BkashMethodFg)
                        }
                    }
                }
            }

            if (state.filteredPayments.isEmpty()) {
                item {
                    EmptyLedgerStateCard(
                        title = copy.emptyPaymentsTitle,
                        subtitle = copy.emptyPaymentsSubtitle,
                        primaryButtonLabel = if (state.tenants.isNotEmpty()) copy.recordPayment else null,
                        onPrimaryClick = if (state.tenants.isNotEmpty()) onRecordPaymentClick else null
                    )
                }
            } else {
                items(state.filteredPayments, key = { it.payment.id }) { item ->
                    PaymentTimelineCard(
                        item = item,
                        isBangla = isBn,
                        onSendConfirmationSms = { onSendConfirmationSms(item) },
                        onDeleteClick = { paymentToDelete = item.payment }
                    )
                }
            }
        } else {
            items(state.monthlyArchive, key = { it.yearMonth }) { monthItem ->
                MonthlyArchiveCard(
                    summary = monthItem,
                    isBangla = isBn,
                    onInspectMonthClick = {
                        onMonthFilterChange(monthItem.yearMonth)
                        onViewModeChange(PaymentHistoryViewMode.TIMELINE)
                    }
                )
            }
        }
    }

    paymentToDelete?.let { target ->
        ConfirmDeleteDialog(
            title = if (isBn) "পেমেন্ট মুছে ফেলবেন?" else "Delete Payment?",
            message = if (isBn) {
                "৳${SmsDispatcher.formatMoney(target.amount)} লেনদেনটি মুছে ফেলা হবে।"
            } else {
                "Remove payment of ৳${SmsDispatcher.formatMoney(target.amount)}?"
            },
            confirmLabel = if (isBn) "মুছে ফেলুন" else "Delete",
            dismissLabel = if (isBn) "বাতিল" else "Cancel",
            onConfirm = {
                paymentToDelete = null
                onDeletePayment(target)
            },
            onDismiss = { paymentToDelete = null }
        )
    }
}

@Composable
private fun MethodMiniTotal(
    label: String,
    amount: Long,
    color: androidx.compose.ui.graphics.Color
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "৳${SmsDispatcher.formatMoney(amount)}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun PaymentTimelineCard(
    item: PaymentWithTenant,
    isBangla: Boolean,
    onSendConfirmationSms: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val payment = item.payment
    val copy = uiCopy(isBangla)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("payment_card_${payment.id}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${item.tenantName} (${item.unitLabel})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = YearMonthHelper.formatDateTime(payment.paidAtMillis),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "৳${SmsDispatcher.formatMoney(payment.amount)}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(4.dp))
                    PaymentMethodChip(method = payment.method)
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${copy.billingMonth}: ${YearMonthHelper.displayLabel(payment.billingYearMonth, isBangla)}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                if (payment.smsConfirmationSent) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = PaidGreenBg
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = PaidGreenFg, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = copy.confirmationSentBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = PaidGreenFg,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            if (payment.referenceNote.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = payment.referenceNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onSendConfirmationSms,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("payment_sms_confirm_button_${payment.id}")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(copy.sendConfirmationSms)
                }

                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete payment", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun MonthlyArchiveCard(
    summary: MonthlyLedgerSummary,
    isBangla: Boolean,
    onInspectMonthClick: () -> Unit
) {
    val pct = if (summary.expectedTotal > 0L) {
        (summary.collectedTotal.toFloat() / summary.expectedTotal.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("archive_month_${summary.yearMonth}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = YearMonthHelper.displayLabel(summary.yearMonth, isBangla),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isBangla) "${summary.paymentCount}টি পেমেন্ট" else "${summary.paymentCount} payments",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = if (isBangla) "মোট ভাড়া" else "Expected",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "৳${SmsDispatcher.formatMoney(summary.expectedTotal)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (isBangla) "আদায়" else "Collected",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "৳${SmsDispatcher.formatMoney(summary.collectedTotal)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (isBangla) "বকেয়া" else "Due",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "৳${SmsDispatcher.formatMoney(summary.dueTotal)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (summary.dueTotal > 0L) DueRedFg else MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { pct },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
            )
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MethodMiniTotal("Cash", summary.cashTotal, CashMethodFg)
                MethodMiniTotal("Bank", summary.bankTotal, BankMethodFg)
                MethodMiniTotal("bKash", summary.bkashTotal, BkashMethodFg)
            }

            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onInspectMonthClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
            ) {
                Text(if (isBangla) "এই মাসের সব লেনদেন দেখুন" else "View Transactions for This Month")
            }
        }
    }
}
