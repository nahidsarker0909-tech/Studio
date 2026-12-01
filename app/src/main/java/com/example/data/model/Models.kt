package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class PaymentMethod(val labelEn: String, val labelBn: String) {
    CASH("Cash", "নগদ (Cash)"),
    BANK("Bank", "ব্যাংক (Bank)"),
    BKASH("bKash", "বিকাশ (bKash)")
}

enum class SmsType(val labelEn: String, val labelBn: String) {
    PAYMENT_CONFIRMATION("Payment Confirmation", "ভাড়া কনফার্মেশন"),
    DUE_REMINDER("Due Reminder", "বকেয়া রিমাইন্ডার"),
    MONTH_START_REMINDER("Rent Reminder", "মাসের শুরু রিমাইন্ডার")
}

enum class SmsSendMode(val labelEn: String, val labelBn: String) {
    DIRECT_SIM("Own SIM (Direct)", "নিজের SIM (সরাসরি)"),
    SMS_APP_INTENT("Phone SMS App", "ফোনের SMS অ্যাপ")
}

enum class SmsDeliveryStatus(val labelEn: String, val labelBn: String) {
    PENDING("Sending...", "পাঠানো হচ্ছে..."),
    SENT("Sent via SIM", "SIM দিয়ে পাঠানো হয়েছে"),
    DELIVERED("Delivered", "ডেলিভার হয়েছে"),
    OPENED_SMS_APP("Opened SMS App", "SMS অ্যাপে খোলা হয়েছে"),
    FAILED("Failed", "ব্যর্থ হয়েছে")
}

@Entity(tableName = "tenants")
data class TenantEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val phone: String,
    val unitLabel: String,
    val monthlyRent: Long,
    val defaultDueDay: Int = 5,
    val startYearMonth: String = YearMonthHelper.currentYearMonth(),
    val isActive: Boolean = true,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = TenantEntity::class,
            parentColumns = ["id"],
            childColumns = ["tenantId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["tenantId"]), Index(value = ["billingYearMonth"])]
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val tenantId: Long,
    val amount: Long,
    val method: PaymentMethod,
    val billingYearMonth: String,
    val paidAtMillis: Long,
    val referenceNote: String = "",
    val smsConfirmationSent: Boolean = false
)

@Entity(tableName = "sms_logs")
data class SmsLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val tenantId: Long? = null,
    val tenantName: String,
    val phoneNumber: String,
    val smsType: SmsType,
    val sendMode: SmsSendMode,
    val messageBody: String,
    val deliveryStatus: SmsDeliveryStatus,
    val statusDetail: String = "",
    val sentAtMillis: Long = System.currentTimeMillis()
)

data class PaymentWithTenant(
    val payment: PaymentEntity,
    val tenantName: String,
    val unitLabel: String,
    val phone: String
)

enum class RentStatus {
    PAID,
    PARTIAL,
    DUE
}

data class TenantMonthSummary(
    val tenant: TenantEntity,
    val yearMonth: String,
    val expectedRent: Long,
    val paidThisMonth: Long,
    val dueThisMonth: Long,
    val totalAccumulatedDue: Long,
    val paymentsInMonth: List<PaymentEntity>,
    val status: RentStatus
)

data class MonthlyLedgerSummary(
    val yearMonth: String,
    val expectedTotal: Long,
    val collectedTotal: Long,
    val dueTotal: Long,
    val cashTotal: Long,
    val bankTotal: Long,
    val bkashTotal: Long,
    val paymentCount: Int,
    val paidTenantCount: Int,
    val dueTenantCount: Int
)

data class AppSettings(
    val buildingName: String = "আমার বাড়ি",
    val isBangla: Boolean = true,
    val preferredSmsMode: SmsSendMode = SmsSendMode.DIRECT_SIM,
    val autoPromptSmsOnPayment: Boolean = true,
    val confirmationTemplate: String =
        "প্রিয় {name} ({flat}), {month} মাসের ভাড়া ৳{amount} ({method}) {date} তারিখে জমা হয়েছে। বকেয়া: ৳{due}। ধন্যবাদ - {building}",
    val dueReminderTemplate: String =
        "প্রিয় {name} ({flat}), আপনার {month} মাসের ভাড়া ৳{due} বকেয়া রয়েছে। অনুগ্রহ করে দ্রুত পরিশোধ করুন। - {building}",
    val monthStartTemplate: String =
        "আসসালামু আলাইকুম {name} ({flat}), নতুন মাস {month}-এর বাড়ি ভাড়া ৳{rent}। অনুগ্রহ করে মাসের {due_day} তারিখের মধ্যে পরিশোধ করুন। - {building}"
)

object YearMonthHelper {
    fun currentYearMonth(): String {
        val cal = Calendar.getInstance()
        return format(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }

    fun format(year: Int, month1To12: Int): String =
        String.format(Locale.US, "%04d-%02d", year, month1To12)

    fun parse(yearMonth: String): Pair<Int, Int> {
        val parts = yearMonth.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)
        val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(1, 12) ?: (Calendar.getInstance().get(Calendar.MONTH) + 1)
        return y to m
    }

    fun toIndex(yearMonth: String): Int {
        val (y, m) = parse(yearMonth)
        return y * 12 + (m - 1)
    }

    fun fromIndex(index: Int): String {
        val y = index / 12
        val m = (index % 12) + 1
        return format(y, m)
    }

    fun shift(yearMonth: String, deltaMonths: Int): String {
        return fromIndex(toIndex(yearMonth) + deltaMonths)
    }

    fun rangeInclusive(startYearMonth: String, endYearMonth: String): List<String> {
        val startIdx = toIndex(startYearMonth)
        val endIdx = toIndex(endYearMonth)
        if (endIdx < startIdx) return emptyList()
        return (startIdx..endIdx).map { fromIndex(it) }
    }

    fun displayLabel(yearMonth: String, isBangla: Boolean = false): String {
        val (y, m) = parse(yearMonth)
        val enMonths = listOf(
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
        )
        val bnMonths = listOf(
            "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
            "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
        )
        val name = if (isBangla) bnMonths[m - 1] else enMonths[m - 1]
        return "$name $y"
    }

    fun formatDateTime(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.US)
        return sdf.format(Date(millis))
    }

    fun formatDateOnly(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.US)
        return sdf.format(Date(millis))
    }

    fun formatTimeOnly(millis: Long): String {
        val sdf = SimpleDateFormat("hh:mm a", Locale.US)
        return sdf.format(Date(millis))
    }
}
