package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.PaymentWithTenant
import com.example.data.model.SmsSendMode
import com.example.data.model.SmsType
import com.example.data.model.TenantEntity
import com.example.data.model.TenantMonthSummary
import com.example.data.model.YearMonthHelper
import com.example.data.sms.SmsDispatcher
import com.example.ui.components.PaymentMethodChip
import com.example.ui.components.SmsDeliveryBadge
import com.example.ui.components.uiCopy
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.DueRedFg
import com.example.ui.theme.PaidGreenBg
import com.example.ui.theme.PaidGreenFg
import com.example.ui.theme.PartialAmberBg
import com.example.ui.theme.PartialAmberFg
import com.example.ui.viewmodel.RentLedgerUiState

@Composable
fun SmsSystemScreen(
    state: RentLedgerUiState,
    onRefreshSimStatus: () -> Unit,
    onSelectSmsMode: (SmsSendMode) -> Unit,
    onOpenSimSettings: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenTemplatesSettings: () -> Unit,
    onSendDueSingle: (TenantMonthSummary) -> Unit,
    onSendDueAll: (List<TenantMonthSummary>) -> Unit,
    onOpenMonthStartBatch: () -> Unit,
    onSendMonthStartSingle: (TenantEntity) -> Unit,
    onSendPaymentConfirmation: (PaymentWithTenant) -> Unit,
    modifier: Modifier = Modifier
) {
    val isBn = state.settings.isBangla
    val copy = uiCopy(isBn)
    var setupExpanded by remember { mutableStateOf(!state.simStatus.hasSendSmsPermission) }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onRefreshSimStatus()
        if (granted) {
            onSelectSmsMode(SmsSendMode.DIRECT_SIM)
        }
    }

    val activeTenants = remember(state.tenants) { state.tenants.filter { it.isActive } }
    val recentPayments = remember(state.paymentsWithTenant) { state.paymentsWithTenant.take(6) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isBn) "৪. SMS System ও SIM সেটআপ" else "4. SMS System & SIM Setup",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = onOpenTemplatesSettings,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("sms_templates_button")
                ) {
                    Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(copy.editTemplates, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { setupExpanded = !setupExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SimCard,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = copy.simSetupTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (state.simStatus.hasSendSmsPermission) copy.permissionGranted else copy.permissionNeeded,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (state.simStatus.hasSendSmsPermission) PaidGreenFg else AmberTertiary
                                )
                            }
                        }
                        Icon(
                            imageVector = if (setupExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = "Toggle SIM setup guide"
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (state.simStatus.hasSendSmsPermission) PaidGreenBg else PartialAmberBg,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (state.simStatus.hasSendSmsPermission) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = if (state.simStatus.hasSendSmsPermission) PaidGreenFg else PartialAmberFg,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (state.simStatus.hasSendSmsPermission) "SEND_SMS OK" else "SEND_SMS Off",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (state.simStatus.hasSendSmsPermission) PaidGreenFg else PartialAmberFg,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Sms,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (state.simStatus.isSimReady) state.simStatus.operatorName else copy.simNotReady,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SmsSendMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                selected = state.settings.preferredSmsMode == mode,
                                onClick = { onSelectSmsMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = SmsSendMode.entries.size),
                                modifier = Modifier.testTag("sms_mode_${mode.name.lowercase()}")
                            ) {
                                Text(
                                    text = if (isBn) mode.labelBn else mode.labelEn,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = setupExpanded) {
                        Column(
                            modifier = Modifier.padding(top = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = copy.setupGuideTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isBn) {
                                    "১. নিজের SIM দিয়ে সরাসরি SMS পাঠাতে নিচের বাটন থেকে Android SEND_SMS Permission দিন।\n" +
                                        "২. ডুয়াল-SIM ফোনে ফোনের Settings > SIM cards > Default SMS SIM ঠিক করে নিন।\n" +
                                        "৩. SIM-এ পর্যাপ্ত ব্যালেন্স বা SMS প্যাক থাকতে হবে।\n" +
                                        "৪. Android 13+ ফোনে Permission ব্লক হলে App Info > Allow Restricted Settings চালু করুন অথবা 'ফোনের SMS অ্যাপ' মোড ব্যবহার করুন।"
                                } else {
                                    "1. Tap 'Grant SMS Permission' to allow direct sending via your SIM.\n" +
                                        "2. On Dual-SIM phones, set your Default SMS SIM in Phone Settings > SIM cards.\n" +
                                        "3. Ensure your SIM has active SMS balance or an SMS bundle.\n" +
                                        "4. If blocked on Android 13+, enable Restricted Settings in App Info or switch to Phone SMS App mode."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (!state.simStatus.hasSendSmsPermission) {
                                Button(
                                    onClick = { smsPermissionLauncher.launch(Manifest.permission.SEND_SMS) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("grant_sms_permission_button")
                                ) {
                                    Text(copy.grantPermissionBtn)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onOpenSimSettings,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(copy.openSimSettings, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = onOpenAppSettings,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                ) {
                                    Text(copy.openAppSettings, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 1. Due Reminder Section
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = copy.dueRemindersTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${YearMonthHelper.displayLabel(state.selectedMonth, isBn)} • ${state.dueTenantSummaries.size} ${if (isBn) "জনের বাকি" else "due"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (state.dueTenantSummaries.isNotEmpty()) {
                            FilledTonalButton(
                                onClick = { onSendDueAll(state.dueTenantSummaries) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("send_due_all_button")
                            ) {
                                Text(copy.sendDueToAll)
                            }
                        }
                    }

                    if (state.dueTenantSummaries.isEmpty()) {
                        Text(
                            text = if (isBn) "এই মাসে কারো ভাড়া বাকি নেই।" else "No unpaid rent due for this month.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        state.dueTenantSummaries.forEach { summary ->
                            val dueAmt = if (summary.dueThisMonth > 0L) summary.dueThisMonth else summary.totalAccumulatedDue
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${summary.tenant.name} (${summary.tenant.unitLabel})",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (isBn) "বকেয়া: ৳${SmsDispatcher.formatMoney(dueAmt)}" else "Due: ৳${SmsDispatcher.formatMoney(dueAmt)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = DueRedFg,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onSendDueSingle(summary) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isBn) "Due SMS" else "Remind")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Start of Month Rent Reminder Section
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = copy.monthStartRemindersTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isBn) {
                                    "মাসের ১–৫ তারিখে ভাড়াটিয়াদের মাসিক ভাড়ার রিমাইন্ডার পাঠান"
                                } else {
                                    "Notify active tenants at the start of ${YearMonthHelper.displayLabel(state.selectedMonth, false)}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (activeTenants.isEmpty()) {
                        Text(
                            text = if (isBn) "প্রথমে ভাড়াটিয়া যোগ করুন।" else "Add tenants first to send month-start reminders.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Button(
                            onClick = onOpenMonthStartBatch,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("open_month_start_batch_button")
                        ) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("${copy.sendMonthStartBtn} (${activeTenants.size})")
                        }

                        activeTenants.take(4).forEach { tenant ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${tenant.name} (${tenant.unitLabel}) • ৳${SmsDispatcher.formatMoney(tenant.monthlyRent)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                TextButton(onClick = { onSendMonthStartSingle(tenant) }) {
                                    Text(if (isBn) "পাঠান" else "Send")
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Payment Confirmation SMS Section
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = copy.paymentConfirmationsTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (recentPayments.isEmpty()) {
                        Text(
                            text = if (isBn) "ভাড়া জমা নিলে এখান থেকেও Confirmation SMS পাঠানো যাবে।" else "Recent payments appear here for confirmation SMS.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        recentPayments.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "${item.tenantName} • ৳${SmsDispatcher.formatMoney(item.payment.amount)}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        PaymentMethodChip(method = item.payment.method)
                                    }
                                    Text(
                                        text = YearMonthHelper.formatDateTime(item.payment.paidAtMillis),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onSendPaymentConfirmation(item) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(if (item.payment.smsConfirmationSent) (if (isBn) "আবার পাঠান" else "Resend") else (if (isBn) "Confirm SMS" else "Confirm"))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. SMS Delivery Log
        item {
            Text(
                text = "${copy.smsLogTitle} (${state.smsLogs.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (state.smsLogs.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isBn) "এখনও কোনো SMS পাঠানো হয়নি।" else "No SMS messages logged yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(state.smsLogs, key = { it.id }) { log ->
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${log.tenantName} (${log.phoneNumber})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            SmsDeliveryBadge(status = log.deliveryStatus, isBangla = isBn)
                        }
                        Text(
                            text = "${if (isBn) log.smsType.labelBn else log.smsType.labelEn} • ${if (isBn) log.sendMode.labelBn else log.sendMode.labelEn}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = log.messageBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = YearMonthHelper.formatDateTime(log.sentAtMillis),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (log.statusDetail.isNotBlank()) {
                                Text(
                                    text = log.statusDetail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
