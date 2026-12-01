package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.PaymentEntity
import com.example.data.model.PaymentWithTenant
import com.example.data.model.TenantEntity
import com.example.data.model.TenantMonthSummary
import com.example.data.model.YearMonthHelper
import com.example.data.sms.SmsDispatcher
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.PaymentMethodChip
import com.example.ui.components.RentStatusBadge
import com.example.ui.theme.DueRedFg

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TenantDetailScreen(
    tenant: TenantEntity,
    isBangla: Boolean,
    monthlyBreakdown: List<TenantMonthSummary>,
    tenantPayments: List<PaymentEntity>,
    onBack: () -> Unit,
    onEditTenant: (TenantEntity) -> Unit,
    onDeleteTenant: (TenantEntity) -> Unit,
    onRecordPaymentForMonth: (TenantEntity, String) -> Unit,
    onSendDueReminder: (TenantMonthSummary) -> Unit,
    onSendConfirmationSms: (PaymentWithTenant) -> Unit,
    onDeletePayment: (PaymentEntity) -> Unit
) {
    BackHandler(onBack = onBack)

    var showDeleteTenantConfirm by remember { mutableStateOf(false) }
    var paymentToDelete by remember { mutableStateOf<PaymentEntity?>(null) }

    val totalDueAllMonths = monthlyBreakdown.sumOf { it.dueThisMonth }
    val totalPaidAllMonths = tenantPayments.sumOf { it.amount }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(tenant.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "${tenant.unitLabel} • ${tenant.phone}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("tenant_detail_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { onEditTenant(tenant) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("edit_tenant_button")
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit tenant")
                    }
                    IconButton(
                        onClick = { showDeleteTenantConfirm = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("delete_tenant_button")
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete tenant", tint = MaterialTheme.colorScheme.error)
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = if (isBangla) "মাসিক ভাড়া" else "Monthly Rent",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "৳${SmsDispatcher.formatMoney(tenant.monthlyRent)}",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (isBangla) "মোট জমা" else "Total Paid",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "৳${SmsDispatcher.formatMoney(totalPaidAllMonths)}",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (isBangla) "সর্বমোট বকেয়া" else "Total Due",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "৳${SmsDispatcher.formatMoney(totalDueAllMonths)}",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (totalDueAllMonths > 0L) DueRedFg else MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val firstDueMonth = monthlyBreakdown.lastOrNull { it.dueThisMonth > 0L }?.yearMonth
                                        ?: YearMonthHelper.currentYearMonth()
                                    onRecordPaymentForMonth(tenant, firstDueMonth)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isBangla) "ভাড়া জমা নিন" else "Record Payment")
                            }
                            val latestDueSummary = monthlyBreakdown.firstOrNull { it.dueThisMonth > 0L }
                            if (latestDueSummary != null) {
                                OutlinedButton(
                                    onClick = { onSendDueReminder(latestDueSummary) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isBangla) "Due SMS" else "Due SMS")
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = if (isBangla) "আগের সব মাসের হিসাব (Month-by-Month)" else "All Months Accounting",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(monthlyBreakdown, key = { it.yearMonth }) { monthItem ->
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = YearMonthHelper.displayLabel(monthItem.yearMonth, isBangla),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                RentStatusBadge(status = monthItem.status, isBangla = isBangla)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isBangla) {
                                    "ভাড়া ৳${SmsDispatcher.formatMoney(monthItem.expectedRent)} • জমা ৳${SmsDispatcher.formatMoney(monthItem.paidThisMonth)} • বাকি ৳${SmsDispatcher.formatMoney(monthItem.dueThisMonth)}"
                                } else {
                                    "Rent ৳${SmsDispatcher.formatMoney(monthItem.expectedRent)} • Paid ৳${SmsDispatcher.formatMoney(monthItem.paidThisMonth)} • Due ৳${SmsDispatcher.formatMoney(monthItem.dueThisMonth)}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (monthItem.dueThisMonth > 0L) {
                            FilledTonalButton(
                                onClick = { onRecordPaymentForMonth(tenant, monthItem.yearMonth) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(if (isBangla) "জমা" else "Pay")
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = if (isBangla) "টাকা দেওয়ার সম্পূর্ণ ইতিহাস (${tenantPayments.size})" else "Payment History (${tenantPayments.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            if (tenantPayments.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isBangla) "এই ভাড়াটিয়ার এখনও কোনো পেমেন্ট জমা হয়নি।" else "No payments recorded for this tenant yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(tenantPayments, key = { it.id }) { payment ->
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
                                    text = "৳${SmsDispatcher.formatMoney(payment.amount)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                PaymentMethodChip(method = payment.method)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${YearMonthHelper.formatDateTime(payment.paidAtMillis)} • ${YearMonthHelper.displayLabel(payment.billingYearMonth, isBangla)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (payment.referenceNote.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = payment.referenceNote,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        onSendConfirmationSms(
                                            PaymentWithTenant(
                                                payment = payment,
                                                tenantName = tenant.name,
                                                unitLabel = tenant.unitLabel,
                                                phone = tenant.phone
                                            )
                                        )
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isBangla) "Confirmation SMS" else "Confirmation SMS")
                                }
                                IconButton(
                                    onClick = { paymentToDelete = payment },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete payment", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteTenantConfirm) {
        ConfirmDeleteDialog(
            title = if (isBangla) "ভাড়াটিয়া মুছে ফেলবেন?" else "Delete Tenant?",
            message = if (isBangla) {
                "${tenant.name}-এর প্রোফাইল ও সকল পেমেন্ট হিস্ট্রি মুছে যাবে।"
            } else {
                "This removes ${tenant.name} and all their payment records."
            },
            confirmLabel = if (isBangla) "মুছে ফেলুন" else "Delete",
            dismissLabel = if (isBangla) "বাতিল" else "Cancel",
            onConfirm = {
                showDeleteTenantConfirm = false
                onDeleteTenant(tenant)
            },
            onDismiss = { showDeleteTenantConfirm = false }
        )
    }

    paymentToDelete?.let { target ->
        ConfirmDeleteDialog(
            title = if (isBangla) "পেমেন্ট মুছে ফেলবেন?" else "Delete Payment?",
            message = if (isBangla) {
                "৳${SmsDispatcher.formatMoney(target.amount)} পেমেন্ট রেকর্ডটি মুছে ফেলা হবে।"
            } else {
                "Remove payment record of ৳${SmsDispatcher.formatMoney(target.amount)}?"
            },
            confirmLabel = if (isBangla) "মুছে ফেলুন" else "Delete",
            dismissLabel = if (isBangla) "বাতিল" else "Cancel",
            onConfirm = {
                paymentToDelete = null
                onDeletePayment(target)
            },
            onDismiss = { paymentToDelete = null }
        )
    }
}
