package com.example.data.local

import androidx.room.TypeConverter
import com.example.data.model.PaymentMethod
import com.example.data.model.SmsDeliveryStatus
import com.example.data.model.SmsSendMode
import com.example.data.model.SmsType

class Converters {
    @TypeConverter
    fun fromPaymentMethod(value: PaymentMethod): String = value.name

    @TypeConverter
    fun toPaymentMethod(value: String): PaymentMethod =
        enumValues<PaymentMethod>().firstOrNull { it.name == value } ?: PaymentMethod.CASH

    @TypeConverter
    fun fromSmsType(value: SmsType): String = value.name

    @TypeConverter
    fun toSmsType(value: String): SmsType =
        enumValues<SmsType>().firstOrNull { it.name == value } ?: SmsType.PAYMENT_CONFIRMATION

    @TypeConverter
    fun fromSmsSendMode(value: SmsSendMode): String = value.name

    @TypeConverter
    fun toSmsSendMode(value: String): SmsSendMode =
        enumValues<SmsSendMode>().firstOrNull { it.name == value } ?: SmsSendMode.DIRECT_SIM

    @TypeConverter
    fun fromSmsDeliveryStatus(value: SmsDeliveryStatus): String = value.name

    @TypeConverter
    fun toSmsDeliveryStatus(value: String): SmsDeliveryStatus =
        enumValues<SmsDeliveryStatus>().firstOrNull { it.name == value } ?: SmsDeliveryStatus.PENDING
}
