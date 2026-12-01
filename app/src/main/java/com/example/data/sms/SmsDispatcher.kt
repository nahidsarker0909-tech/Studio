package com.example.data.sms

import android.Manifest
import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.telephony.SmsManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.example.data.model.AppSettings
import com.example.data.model.PaymentMethod
import com.example.data.model.SmsDeliveryStatus
import com.example.data.model.TenantEntity
import com.example.data.model.YearMonthHelper
import java.text.NumberFormat
import java.util.Locale

data class SimDeviceStatus(
    val hasSendSmsPermission: Boolean,
    val hasTelephonyHardware: Boolean,
    val isSimReady: Boolean,
    val operatorName: String
)

class SmsDispatcher(
    private val context: Context,
    private val onStatusUpdate: (logId: Long, status: SmsDeliveryStatus, detail: String) -> Unit
) {
    private var receiverRegistered = false

    private val smsStatusReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent == null) return
            val logId = intent.getLongExtra(EXTRA_LOG_ID, -1L)
            if (logId <= 0L) return

            when (intent.action) {
                ACTION_SMS_SENT -> {
                    when (resultCode) {
                        Activity.RESULT_OK -> onStatusUpdate(
                            logId,
                            SmsDeliveryStatus.SENT,
                            "Sent via device SIM"
                        )
                        SmsManager.RESULT_ERROR_GENERIC_FAILURE -> onStatusUpdate(
                            logId,
                            SmsDeliveryStatus.FAILED,
                            "Generic failure (check SIM balance or number)"
                        )
                        SmsManager.RESULT_ERROR_NO_SERVICE -> onStatusUpdate(
                            logId,
                            SmsDeliveryStatus.FAILED,
                            "No mobile network service"
                        )
                        SmsManager.RESULT_ERROR_NULL_PDU -> onStatusUpdate(
                            logId,
                            SmsDeliveryStatus.FAILED,
                            "PDU encoding failure"
                        )
                        SmsManager.RESULT_ERROR_RADIO_OFF -> onStatusUpdate(
                            logId,
                            SmsDeliveryStatus.FAILED,
                            "Mobile radio is off (Airplane mode?)"
                        )
                        else -> onStatusUpdate(
                            logId,
                            SmsDeliveryStatus.FAILED,
                            "SMS send failed (code $resultCode)"
                        )
                    }
                }

                ACTION_SMS_DELIVERED -> {
                    if (resultCode == Activity.RESULT_OK) {
                        onStatusUpdate(
                            logId,
                            SmsDeliveryStatus.DELIVERED,
                            "Confirmed delivered by carrier"
                        )
                    }
                }
            }
        }
    }

    fun registerReceiver() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(ACTION_SMS_SENT)
            addAction(ACTION_SMS_DELIVERED)
        }
        ContextCompat.registerReceiver(
            context,
            smsStatusReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        receiverRegistered = true
    }

    fun unregisterReceiver() {
        if (!receiverRegistered) return
        runCatching { context.unregisterReceiver(smsStatusReceiver) }
        receiverRegistered = false
    }

    fun getSimDeviceStatus(): SimDeviceStatus {
        val permissionGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED

        val hasTelephony = context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)
        val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        val simState = telephonyManager?.simState ?: TelephonyManager.SIM_STATE_UNKNOWN
        val isSimReady = simState == TelephonyManager.SIM_STATE_READY
        val operator = telephonyManager?.networkOperatorName?.takeIf { it.isNotBlank() }
            ?: telephonyManager?.simOperatorName?.takeIf { it.isNotBlank() }
            ?: if (isSimReady) "SIM Ready" else "No active SIM"

        return SimDeviceStatus(
            hasSendSmsPermission = permissionGranted,
            hasTelephonyHardware = hasTelephony,
            isSimReady = isSimReady,
            operatorName = operator
        )
    }

    fun sendViaSim(
        logId: Long,
        phoneNumber: String,
        message: String
    ): Result<Unit> {
        val sanitized = phoneNumber.trim()
        if (sanitized.isEmpty()) {
            return Result.failure(IllegalArgumentException("Phone number is empty"))
        }
        val status = getSimDeviceStatus()
        if (!status.hasSendSmsPermission) {
            return Result.failure(SecurityException("SEND_SMS permission is not granted"))
        }

        return runCatching {
            val smsManager: SmsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }

            val parts = smsManager.divideMessage(message)
            val sentIntents = ArrayList<PendingIntent>(parts.size)
            val deliveredIntents = ArrayList<PendingIntent>(parts.size)

            parts.indices.forEach { partIndex ->
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                val sentIntent = Intent(ACTION_SMS_SENT).apply {
                    setPackage(context.packageName)
                    putExtra(EXTRA_LOG_ID, logId)
                }
                val deliveredIntent = Intent(ACTION_SMS_DELIVERED).apply {
                    setPackage(context.packageName)
                    putExtra(EXTRA_LOG_ID, logId)
                }
                sentIntents.add(
                    PendingIntent.getBroadcast(
                        context,
                        (logId * 100 + partIndex).toInt(),
                        sentIntent,
                        flags
                    )
                )
                deliveredIntents.add(
                    PendingIntent.getBroadcast(
                        context,
                        (logId * 100 + partIndex + 50).toInt(),
                        deliveredIntent,
                        flags
                    )
                )
            }

            if (parts.size <= 1) {
                smsManager.sendTextMessage(
                    sanitized,
                    null,
                    message,
                    sentIntents.firstOrNull(),
                    deliveredIntents.firstOrNull()
                )
            } else {
                smsManager.sendMultipartTextMessage(
                    sanitized,
                    null,
                    parts,
                    sentIntents,
                    deliveredIntents
                )
            }
        }
    }

    fun openSmsApp(phoneNumber: String, message: String): Result<Unit> {
        val sanitized = phoneNumber.trim()
        if (sanitized.isEmpty()) {
            return Result.failure(IllegalArgumentException("Phone number is empty"))
        }
        return runCatching {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("smsto:${Uri.encode(sanitized)}")
                putExtra("sms_body", message)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openAppSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openSimNetworkSettings() {
        val intent = Intent(Settings.ACTION_WIRELESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    companion object {
        private const val ACTION_SMS_SENT = "com.example.rentledger.SMS_SENT"
        private const val ACTION_SMS_DELIVERED = "com.example.rentledger.SMS_DELIVERED"
        private const val EXTRA_LOG_ID = "extra_sms_log_id"

        fun formatMoney(amount: Long): String {
            return NumberFormat.getNumberInstance(Locale.US).format(amount)
        }

        fun renderTemplate(
            template: String,
            settings: AppSettings,
            tenant: TenantEntity,
            yearMonth: String,
            amountPaid: Long = 0L,
            dueAmount: Long = 0L,
            method: PaymentMethod? = null,
            paidAtMillis: Long = System.currentTimeMillis()
        ): String {
            val monthText = YearMonthHelper.displayLabel(yearMonth, settings.isBangla)
            val methodText = method?.let {
                if (settings.isBangla) it.labelBn else it.labelEn
            } ?: ""
            val dateText = YearMonthHelper.formatDateOnly(paidAtMillis)

            return template
                .replace("{name}", tenant.name)
                .replace("{flat}", tenant.unitLabel)
                .replace("{amount}", formatMoney(amountPaid))
                .replace("{rent}", formatMoney(tenant.monthlyRent))
                .replace("{due}", formatMoney(dueAmount))
                .replace("{month}", monthText)
                .replace("{method}", methodText)
                .replace("{date}", dateText)
                .replace("{due_day}", tenant.defaultDueDay.toString())
                .replace("{building}", settings.buildingName)
        }
    }
}
