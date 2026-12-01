package com.example.ui.components

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.PaymentEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.SmsSendMode
import com.example.data.model.SmsType
import com.example.data.model.TenantEntity
import com.example.data.model.TenantMonthSummary
import com.example.data.model.YearMonthHelper
import com.example.data.sms.SimDeviceStatus
import com.example.data.sms.SmsDispatcher
import com.example.ui.theme.PartialAmberBg
import com.example.ui.theme.PartialAmberFg
import com.example.ui.viewmodel.SmsDraft
import java.util.Calendar

@Composable
fun AddEditTenantDialog(
    initialTenant: TenantEntity?,
    defaultStartMonth: String,
    isBangla: Boolean,
    onDismiss: () -> Unit,
    onSave: (TenantEntity) -> Unit
) {
    var name by remember { mutableStateOf(initialTenant?.name ?: "") }
    var unitLabel by remember { mutableStateOf(initialTenant?.unitLabel ?: "") }
    var phone by remember { mutableStateOf(initialTenant?.phone ?: "") }
    var rentText by remember { mutableStateOf(initialTenant?.monthlyRent?.toString() ?: "") }
    var dueDayText by remember { mutableStateOf((initialTenant?.defaultDueDay ?: 5).toString()) }
    var startMonth by remember { mutableStateOf(initialTenant?.startYearMonth ?: defaultStartMonth) }
    var isActive by remember { mutableStateOf(initialTenant?.isActive ?: true) }
    var notes by remember { mutableStateOf(initialTenant?.notes ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialTenant == null) {
                    if (isBangla) "নতুন ভাড়াটিয়া যোগ করুন" else "Add Tenant"
                } else {
                    if (isBangla) "ভাড়াটিয়ার তথ্য পরিবর্তন" else "Edit Tenant"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text(if (isBangla) "ভাড়াটিয়ার নাম *" else "Tenant Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tenant_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = unitLabel,
                        onValueChange = { unitLabel = it; errorMsg = null },
                        label = { Text(if (isBangla) "ফ্ল্যাট / রুম *" else "Flat / Room *") },
                        placeholder = { Text("2A") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tenant_unit_input")
                    )
                    OutlinedTextField(
                        value = dueDayText,
                        onValueChange = { dueDayText = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text(if (isBangla) "ভাড়ার তারিখ" else "Due Day") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; errorMsg = null },
                    label = { Text(if (isBangla) "মোবাইল নম্বর *" else "Phone Number *") },
                    placeholder = { Text("017XXXXXXXX") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tenant_phone_input")
                )
                OutlinedTextField(
                    value = rentText,
                    onValueChange = { rentText = it.filter { ch -> ch.isDigit() }; errorMsg = null },
                    label = { Text(if (isBangla) "মাসিক ভাড়া (৳) *" else "Monthly Rent (৳) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tenant_rent_input")
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isBangla) "শুরুর মাস:" else "Start Month:",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { startMonth = YearMonthHelper.shift(startMonth, -1) }) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous start month")
                            }
                            Text(
                                text = YearMonthHelper.displayLabel(startMonth, isBangla),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { startMonth = YearMonthHelper.shift(startMonth, 1) }) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next start month")
                            }
                        }
                    }
                }

                if (initialTenant != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isBangla) "বর্তমানে ভাড়া আছেন" else "Currently Active Tenant",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Switch(checked = isActive, onCheckedChange = { isActive = it })
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(if (isBangla) "নোট (ঐচ্ছিক)" else "Notes (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val rent = rentText.toLongOrNull() ?: 0L
                    val dueDay = (dueDayText.toIntOrNull() ?: 5).coerceIn(1, 28)
                    when {
                        name.isBlank() || unitLabel.isBlank() || phone.isBlank() -> {
                            errorMsg = if (isBangla) "নাম, ফ্ল্যাট ও মোবাইল নম্বর দিন" else "Enter name, flat/unit, and phone"
                        }
                        rent <= 0L -> {
                            errorMsg = if (isBangla) "সঠিক মাসিক ভাড়া লিখুন" else "Enter valid monthly rent"
                        }
                        else -> {
                            onSave(
                                TenantEntity(
                                    id = initialTenant?.id ?: 0L,
                                    name = name.trim(),
                                    phone = phone.trim(),
                                    unitLabel = unitLabel.trim(),
                                    monthlyRent = rent,
                                    defaultDueDay = dueDay,
                                    startYearMonth = startMonth,
                                    isActive = isActive,
                                    notes = notes.trim(),
                                    createdAtMillis = initialTenant?.createdAtMillis ?: System.currentTimeMillis()
                                )
                            )
                        }
                    }
                },
                modifier = Modifier.testTag("save_tenant_button")
            ) {
                Text(if (isBangla) "সংরক্ষণ করুন" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isBangla) "বাতিল" else "Cancel")
            }
        }
    )
}

@Composable
fun RecordPaymentDialog(
    tenants: List<TenantEntity>,
    allPayments: List<PaymentEntity>,
    initialTenant: TenantEntity?,
    initialBillingMonth: String,
    settings: AppSettings,
    onDismiss: () -> Unit,
    onSavePayment: (
        tenant: TenantEntity,
        amount: Long,
        method: PaymentMethod,
        billingMonth: String,
        paidAtMillis: Long,
        note: String,
        sendSmsAfter: Boolean
    ) -> Unit
) {
    val isBn = settings.isBangla
    val context = LocalContext.current
    var selectedTenant by remember { mutableStateOf(initialTenant ?: tenants.firstOrNull()) }
    var billingMonth by remember { mutableStateOf(initialBillingMonth) }

    fun suggestedDue(t: TenantEntity?, ym: String): Long {
        if (t == null) return 0L
        val alreadyPaid = allPayments.filter { it.tenantId == t.id && it.billingYearMonth == ym }.sumOf { it.amount }
        return (t.monthlyRent - alreadyPaid).coerceAtLeast(0L).let { if (it > 0L) it else t.monthlyRent }
    }

    var amountText by remember { mutableStateOf(suggestedDue(selectedTenant, billingMonth).takeIf { it > 0L }?.toString() ?: "") }
    var selectedMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var paidAtMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var note by remember { mutableStateOf("") }
    var sendSmsAfter by remember { mutableStateOf(settings.autoPromptSmsOnPayment) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isBn) "ভাড়া জমা (Record Payment)" else "Record Rent Payment",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isBn) "ভাড়াটিয়া নির্বাচন করুন" else "Select Tenant",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tenants.forEach { t ->
                        FilterChip(
                            selected = selectedTenant?.id == t.id,
                            onClick = {
                                selectedTenant = t
                                val due = suggestedDue(t, billingMonth)
                                if (due > 0L) amountText = due.toString()
                            },
                            label = { Text("${t.unitLabel} • ${t.name}") }
                        )
                    }
                }

                // Billing month picker
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isBn) "কোন মাসের ভাড়া:" else "Billing Month:",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                billingMonth = YearMonthHelper.shift(billingMonth, -1)
                                val due = suggestedDue(selectedTenant, billingMonth)
                                if (due > 0L) amountText = due.toString()
                            }) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous billing month")
                            }
                            Text(
                                text = YearMonthHelper.displayLabel(billingMonth, isBn),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = {
                                billingMonth = YearMonthHelper.shift(billingMonth, 1)
                                val due = suggestedDue(selectedTenant, billingMonth)
                                if (due > 0L) amountText = due.toString()
                            }) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next billing month")
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() }; errorMsg = null },
                    label = { Text(if (isBn) "টাকার পরিমাণ (৳) *" else "Amount Paid (৳) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payment_amount_input")
                )

                Text(
                    text = if (isBn) "পেমেন্ট মাধ্যম (Cash / Bank / bKash)" else "Payment Method",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    PaymentMethod.entries.forEachIndexed { idx, method ->
                        SegmentedButton(
                            selected = selectedMethod == method,
                            onClick = { selectedMethod = method },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = PaymentMethod.entries.size),
                            modifier = Modifier.testTag("payment_method_${method.name.lowercase()}")
                        ) {
                            Text(method.labelEn)
                        }
                    }
                }

                // Exact Date & Time selector
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val cal = Calendar.getInstance().apply { timeInMillis = paidAtMillis }
                            DatePickerDialog(
                                context,
                                { _, year, month, day ->
                                    cal.set(Calendar.YEAR, year)
                                    cal.set(Calendar.MONTH, month)
                                    cal.set(Calendar.DAY_OF_MONTH, day)
                                    TimePickerDialog(
                                        context,
                                        { _, hour, minute ->
                                            cal.set(Calendar.HOUR_OF_DAY, hour)
                                            cal.set(Calendar.MINUTE, minute)
                                            paidAtMillis = cal.timeInMillis
                                        },
                                        cal.get(Calendar.HOUR_OF_DAY),
                                        cal.get(Calendar.MINUTE),
                                        false
                                    ).show()
                                },
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        }
                        .testTag("payment_datetime_picker")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = if (isBn) "টাকা দেওয়ার তারিখ ও সময়" else "Payment Date & Time",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = YearMonthHelper.formatDateTime(paidAtMillis),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Text(
                            text = if (isBn) "বদলান" else "Change",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = {
                        Text(
                            when (selectedMethod) {
                                PaymentMethod.BKASH -> if (isBn) "bKash TrxID / নম্বর (ঐচ্ছিক)" else "bKash TrxID / Note (optional)"
                                PaymentMethod.BANK -> if (isBn) "ব্যাংক রেফারেন্স (ঐচ্ছিক)" else "Bank Reference (optional)"
                                PaymentMethod.CASH -> if (isBn) "মন্তব্য (ঐচ্ছিক)" else "Note (optional)"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isBn) "জমার পর Confirmation SMS খুলুন" else "Send Confirmation SMS after saving",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = sendSmsAfter,
                        onCheckedChange = { sendSmsAfter = it },
                        modifier = Modifier.testTag("payment_sms_switch")
                    )
                }

                if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val tenant = selectedTenant
                    val amount = amountText.toLongOrNull() ?: 0L
                    when {
                        tenant == null -> errorMsg = if (isBn) "ভাড়াটিয়া নির্বাচন করুন" else "Select a tenant"
                        amount <= 0L -> errorMsg = if (isBn) "সঠিক টাকা লিখুন" else "Enter valid amount"
                        else -> onSavePayment(tenant, amount, selectedMethod, billingMonth, paidAtMillis, note, sendSmsAfter)
                    }
                },
                modifier = Modifier.testTag("save_payment_button")
            ) {
                Text(if (isBn) "জমা সংরক্ষণ করুন" else "Save Payment")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isBn) "বাতিল" else "Cancel")
            }
        }
    )
}

@Composable
fun SmsPreviewSendDialog(
    draft: SmsDraft,
    settings: AppSettings,
    simStatus: SimDeviceStatus,
    onRefreshSimStatus: () -> Unit,
    onSend: (message: String, mode: SmsSendMode) -> Unit,
    onDismiss: () -> Unit
) {
    val isBn = settings.isBangla
    var message by remember(draft) { mutableStateOf(draft.message) }
    var chosenMode by remember(settings.preferredSmsMode) { mutableStateOf(settings.preferredSmsMode) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onRefreshSimStatus()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = if (isBn) draft.smsType.labelBn else draft.smsType.labelEn,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${draft.tenant.name} (${draft.tenant.unitLabel}) • ${draft.tenant.phone}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text(if (isBn) "SMS বার্তা (প্রয়োজনে সম্পাদনা করুন)" else "SMS Message (editable)") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sms_draft_message_input")
                )

                Text(
                    text = if (isBn) "পাঠানোর মাধ্যম" else "Send Method",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SmsSendMode.entries.forEachIndexed { idx, mode ->
                        SegmentedButton(
                            selected = chosenMode == mode,
                            onClick = { chosenMode = mode },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = SmsSendMode.entries.size)
                        ) {
                            Text(if (isBn) mode.labelBn else mode.labelEn)
                        }
                    }
                }

                if (chosenMode == SmsSendMode.DIRECT_SIM && !simStatus.hasSendSmsPermission) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = PartialAmberBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (isBn) {
                                    "নিজের SIM দিয়ে সরাসরি পাঠাতে SEND_SMS Permission দিন অথবা 'ফোনের SMS অ্যাপ' বেছে নিন।"
                                } else {
                                    "Grant SEND_SMS permission for direct SIM sending, or switch to Phone SMS App."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = PartialAmberFg
                            )
                            OutlinedButton(
                                onClick = { permissionLauncher.launch(Manifest.permission.SEND_SMS) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.SimCard, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isBn) "Permission দিন" else "Grant Permission")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSend(message.trim(), chosenMode) },
                enabled = message.isNotBlank() &&
                    (chosenMode == SmsSendMode.SMS_APP_INTENT || simStatus.hasSendSmsPermission),
                modifier = Modifier.testTag("sms_confirm_send_button")
            ) {
                Icon(
                    imageVector = if (chosenMode == SmsSendMode.DIRECT_SIM) Icons.AutoMirrored.Filled.Send else Icons.Filled.Sms,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    if (chosenMode == SmsSendMode.DIRECT_SIM) {
                        if (isBn) "SIM দিয়ে পাঠান" else "Send via SIM"
                    } else {
                        if (isBn) "SMS অ্যাপে খুলুন" else "Open SMS App"
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isBn) "বাতিল" else "Cancel")
            }
        }
    )
}

@Composable
fun MonthStartBatchDialog(
    summaries: List<TenantMonthSummary>,
    selectedMonth: String,
    isBangla: Boolean,
    hasSimPermission: Boolean,
    onGrantPermission: () -> Unit,
    onSendBatchViaSim: (List<TenantMonthSummary>) -> Unit,
    onOpenSingleDraft: (TenantEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedIds by remember(summaries) { mutableStateOf(summaries.map { it.tenant.id }.toSet()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isBangla) {
                    "মাসের শুরুতে Rent Reminder (${YearMonthHelper.displayLabel(selectedMonth, true)})"
                } else {
                    "Month-Start Rent Reminder (${YearMonthHelper.displayLabel(selectedMonth, false)})"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!hasSimPermission) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = PartialAmberBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (isBangla) {
                                    "সবাইকে একসাথে SIM দিয়ে SMS পাঠাতে SEND_SMS Permission দিন। নাহলে প্রতিটি ভাড়াটিয়ার পাশে 'অ্যাপ' চাপুন।"
                                } else {
                                    "Grant SEND_SMS permission to send to all via SIM at once, or tap 'Open' per tenant."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = PartialAmberFg
                            )
                            OutlinedButton(onClick = onGrantPermission) {
                                Text(if (isBangla) "Permission দিন" else "Grant Permission")
                            }
                        }
                    }
                }

                summaries.forEach { s ->
                    val checked = s.tenant.id in selectedIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedIds = if (checked) selectedIds - s.tenant.id else selectedIds + s.tenant.id
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    selectedIds = if (it) selectedIds + s.tenant.id else selectedIds - s.tenant.id
                                }
                            )
                            Column {
                                Text("${s.tenant.name} (${s.tenant.unitLabel})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("৳${SmsDispatcher.formatMoney(s.tenant.monthlyRent)} • ${s.tenant.phone}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        if (!hasSimPermission) {
                            TextButton(onClick = { onOpenSingleDraft(s.tenant) }) {
                                Text(if (isBangla) "অ্যাপ" else "Open")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val chosen = summaries.filter { it.tenant.id in selectedIds }
                    onSendBatchViaSim(chosen)
                },
                enabled = hasSimPermission && selectedIds.isNotEmpty()
            ) {
                Text(if (isBangla) "SIM দিয়ে পাঠান (${selectedIds.size})" else "Send via SIM (${selectedIds.size})")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isBangla) "বন্ধ করুন" else "Close")
            }
        }
    )
}

@Composable
fun SettingsAndTemplatesDialog(
    settings: AppSettings,
    onSaveSettings: (AppSettings) -> Unit,
    onDismiss: () -> Unit
) {
    var buildingName by remember { mutableStateOf(settings.buildingName) }
    var isBangla by remember { mutableStateOf(settings.isBangla) }
    var autoPromptSms by remember { mutableStateOf(settings.autoPromptSmsOnPayment) }
    var confirmTemplate by remember { mutableStateOf(settings.confirmationTemplate) }
    var dueTemplate by remember { mutableStateOf(settings.dueReminderTemplate) }
    var monthStartTemplate by remember { mutableStateOf(settings.monthStartTemplate) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isBangla) "সেটিংস ও SMS টেমপ্লেট" else "Settings & SMS Templates",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = buildingName,
                    onValueChange = { buildingName = it },
                    label = { Text(if (isBangla) "বাড়ি / প্রোপার্টির নাম" else "Building / House Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (isBangla) "ভাষা: বাংলা (Bangla UI)" else "Language: English", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isBangla, onCheckedChange = { isBangla = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isBangla) "ভাড়া জমার পর SMS Confirmation পপ-আপ" else "Prompt Confirmation SMS after payment",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = autoPromptSms, onCheckedChange = { autoPromptSms = it })
                }

                Text(
                    text = "Variables: {name}, {flat}, {amount}, {method}, {date}, {month}, {due}, {rent}, {due_day}, {building}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = confirmTemplate,
                    onValueChange = { confirmTemplate = it },
                    label = { Text(if (isBangla) "Confirmation SMS টেমপ্লেট" else "Confirmation Template") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dueTemplate,
                    onValueChange = { dueTemplate = it },
                    label = { Text(if (isBangla) "Due Reminder টেমপ্লেট" else "Due Reminder Template") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = monthStartTemplate,
                    onValueChange = { monthStartTemplate = it },
                    label = { Text(if (isBangla) "মাসের শুরু Rent Reminder টেমপ্লেট" else "Month-Start Template") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSaveSettings(
                        settings.copy(
                            buildingName = buildingName.trim().ifEmpty { settings.buildingName },
                            isBangla = isBangla,
                            autoPromptSmsOnPayment = autoPromptSms,
                            confirmationTemplate = confirmTemplate,
                            dueReminderTemplate = dueTemplate,
                            monthStartTemplate = monthStartTemplate
                        )
                    )
                },
                modifier = Modifier.testTag("save_settings_button")
            ) {
                Text(if (isBangla) "সংরক্ষণ করুন" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isBangla) "বাতিল" else "Cancel")
            }
        }
    )
}
