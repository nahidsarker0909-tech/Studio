package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.RentStatus
import com.example.data.model.TenantEntity
import com.example.data.model.TenantMonthSummary
import com.example.data.sms.SmsDispatcher
import com.example.ui.components.EmptyLedgerStateCard
import com.example.ui.components.MoneyMetricBlock
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.RentStatusBadge
import com.example.ui.components.uiCopy
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.DueRedFg
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.PaidGreenBg
import com.example.ui.viewmodel.RentLedgerUiState

@Composable
fun OverviewScreen(
    state: RentLedgerUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onAddTenantClick: () -> Unit,
    onRecordPaymentClick: (TenantEntity?) -> Unit,
    onOpenTenantDetail: (Long) -> Unit,
    onQuickSmsClick: (TenantMonthSummary) -> Unit,
    onMonthStartReminderAllClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isBn = state.settings.isBangla
    val copy = uiCopy(isBn)
    val monthSummary = state.selectedMonthSummary
    val expected = monthSummary?.expectedTotal ?: 0L
    val collected = monthSummary?.collectedTotal ?: 0L
    val due = monthSummary?.dueTotal ?: 0L
    val progress = if (expected > 0L) (collected.toFloat() / expected.toFloat()).coerceIn(0f, 1f) else 0f

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = EmeraldPrimary),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_ledger),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .alpha(0.14f)
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        EmeraldPrimary.copy(alpha = 0.88f),
                                        Color(0xFF083A22).copy(alpha = 0.96f)
                                    )
                                )
                            )
                    )
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.settings.buildingName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFFA7F3D0),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isBn) "মাসিক ভাড়ার হিসাব" else "Monthly Rent Summary",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            MonthSelectorBar(
                                selectedMonth = state.selectedMonth,
                                isBangla = isBn,
                                onPrevious = onPreviousMonth,
                                onNext = onNextMonth
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MoneyMetricBlock(
                                label = copy.expectedRent,
                                amount = expected,
                                accentColor = Color(0xFFA7F3D0),
                                modifier = Modifier.weight(1f)
                            )
                            MoneyMetricBlock(
                                label = copy.collectedRent,
                                amount = collected,
                                accentColor = Color(0xFF34D399),
                                modifier = Modifier.weight(1f)
                            )
                            MoneyMetricBlock(
                                label = copy.dueRent,
                                amount = due,
                                accentColor = Color(0xFFFBBF24),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                            color = Color(0xFF34D399),
                            trackColor = Color.White.copy(alpha = 0.2f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        val pct = (progress * 100).toInt()
                        Text(
                            text = if (isBn) {
                                "আদায় হয়েছে $pct% • পরিশোধিত ${monthSummary?.paidTenantCount ?: 0} জন • বাকি ${monthSummary?.dueTenantCount ?: 0} জন"
                            } else {
                                "$pct% collected • ${monthSummary?.paidTenantCount ?: 0} paid • ${monthSummary?.dueTenantCount ?: 0} due"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onAddTenantClick,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("add_tenant_button"),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(copy.addTenant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                FilledTonalButton(
                    onClick = { onRecordPaymentClick(null) },
                    enabled = state.tenants.isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("record_payment_quick_button"),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(copy.recordPayment, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        if (state.tenantMonthSummaries.isNotEmpty()) {
            item {
                OutlinedButton(
                    onClick = onMonthStartReminderAllClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("month_start_reminder_banner_button"),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = AmberTertiary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isBn) {
                            "মাসের শুরুতে সব ভাড়াটিয়াকে Rent Reminder SMS পাঠান"
                        } else {
                            "Send Start-of-Month Rent Reminder SMS to Tenants"
                        }
                    )
                }
            }
        }

        if (state.tenantMonthSummaries.isEmpty()) {
            item {
                EmptyLedgerStateCard(
                    title = copy.emptyTenantsTitle,
                    subtitle = copy.emptyTenantsSubtitle,
                    primaryButtonLabel = copy.addTenant,
                    onPrimaryClick = onAddTenantClick
                )
            }
        } else {
            items(state.tenantMonthSummaries, key = { it.tenant.id }) { summary ->
                TenantSummaryCard(
                    summary = summary,
                    isBangla = isBn,
                    onCardClick = { onOpenTenantDetail(summary.tenant.id) },
                    onPayClick = { onRecordPaymentClick(summary.tenant) },
                    onSmsClick = { onQuickSmsClick(summary) }
                )
            }
        }
    }
}

@Composable
private fun TenantSummaryCard(
    summary: TenantMonthSummary,
    isBangla: Boolean,
    onCardClick: () -> Unit,
    onPayClick: () -> Unit,
    onSmsClick: () -> Unit
) {
    val copy = uiCopy(isBangla)
    val tenant = summary.tenant
    val previousDueExtra = (summary.totalAccumulatedDue - summary.dueThisMonth).coerceAtLeast(0L)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick)
            .testTag("tenant_card_${tenant.id}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Home,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = tenant.unitLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tenant.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Phone,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = tenant.phone,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                RentStatusBadge(status = summary.status, isBangla = isBangla)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = if (isBangla) "মাসিক ভাড়া" else "Monthly Rent",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "৳${SmsDispatcher.formatMoney(summary.expectedRent)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isBangla) "জমা" else "Paid",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "৳${SmsDispatcher.formatMoney(summary.paidThisMonth)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = if (isBangla) "এই মাসে বাকি" else "Month Due",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "৳${SmsDispatcher.formatMoney(summary.dueThisMonth)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (summary.dueThisMonth > 0L) DueRedFg else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (previousDueExtra > 0L) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (isBangla) {
                        "আগের মাসসহ মোট বকেয়া: ৳${SmsDispatcher.formatMoney(summary.totalAccumulatedDue)}"
                    } else {
                        "Total due incl. previous months: ৳${SmsDispatcher.formatMoney(summary.totalAccumulatedDue)}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = AmberTertiary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onPayClick,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("tenant_pay_button_${tenant.id}"),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (summary.status == RentStatus.PAID) PaidGreenBg else MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(copy.payAction)
                }

                OutlinedButton(
                    onClick = onSmsClick,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("tenant_sms_button_${tenant.id}")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (summary.dueThisMonth > 0L) {
                            if (isBangla) "বকেয়া SMS" else "Due SMS"
                        } else {
                            if (isBangla) "রসিদ SMS" else "Receipt SMS"
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
