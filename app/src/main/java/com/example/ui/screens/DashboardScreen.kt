package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CourseCategory
import com.example.data.CustomerProfile
import com.example.data.DownloadStatus
import com.example.data.EmailDelivery
import com.example.data.Order
import com.example.data.SecureDownload
import com.example.data.formatCurrency
import com.example.data.formatExpiryCountdown
import com.example.data.formatTimestamp
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    displayName: String,
    userEmail: String,
    profile: CustomerProfile?,
    orders: List<Order>,
    downloads: List<SecureDownload>,
    emailDeliveries: List<EmailDelivery>,
    isVerifiedAdmin: Boolean,
    initialTab: Int = 0,
    isBusy: Boolean,
    onCopyLink: (String) -> Unit,
    onRotateLink: (SecureDownload) -> Unit,
    onRevokeLink: (SecureDownload) -> Unit,
    onResendEmail: (EmailDelivery, String) -> Unit,
    onOpenInMailApp: (EmailDelivery) -> Unit,
    onUpdateProfile: (String, String, String, Boolean, () -> Unit) -> Unit,
    onPublishCourse: (String, String, CourseCategory, Double, Long, String, String, () -> Unit) -> Unit,
    onSignOut: () -> Unit,
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showPublishDialog by remember { mutableStateOf(false) }
    var previewEmail by remember { mutableStateOf<EmailDelivery?>(null) }

    val effectiveName = profile?.displayName?.ifBlank { displayName } ?: displayName
    val effectiveDeliveryEmail = profile?.deliveryEmail?.ifBlank { userEmail } ?: userEmail
    val totalSpent = remember(orders) { orders.sumOf { it.amountTotal } }
    val activeLinks = remember(downloads) { downloads.count { it.usable } }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header + Sign Out
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "CUSTOMER PORTAL",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Dashboard",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("sign_out_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sign Out")
                    }
                }
            }

            // Profile Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .background(MaterialTheme.colorScheme.primary, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = effectiveName.take(1).uppercase(),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = effectiveName,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = "Google verified",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Text(
                                    text = "Delivery: $effectiveDeliveryEmail",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (!profile?.companyName.isNullOrBlank()) {
                                    Text(
                                        text = profile?.companyName.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showEditProfileDialog = true },
                                modifier = Modifier.testTag("edit_profile_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Edit customer profile",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }

                        if (isVerifiedAdmin) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                StatusPill(
                                    text = "Store Owner",
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                                Button(
                                    onClick = { showPublishDialog = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("admin_publish_course_button"),
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Publish PDF Guide")
                                }
                            }
                        }
                    }
                }
            }

            // 2x2 KPI Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiMetricCard(
                            label = "Orders Placed",
                            value = "${orders.size}",
                            icon = Icons.Filled.ReceiptLong,
                            modifier = Modifier.weight(1f),
                        )
                        KpiMetricCard(
                            label = "Active Links",
                            value = "$activeLinks",
                            icon = Icons.Filled.Lock,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiMetricCard(
                            label = "Total Spent",
                            value = formatCurrency(totalSpent),
                            icon = Icons.Filled.Verified,
                            modifier = Modifier.weight(1f),
                        )
                        KpiMetricCard(
                            label = "Emails Sent",
                            value = "${emailDeliveries.size}",
                            icon = Icons.Filled.MarkEmailRead,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Segmented Tabs
            item {
                val tabs = listOf("Orders", "Secure Links", "Emails")
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    tabs.forEachIndexed { index, title ->
                        SegmentedButton(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                            modifier = Modifier.testTag("dashboard_tab_$index"),
                        ) {
                            Text(title, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }

            // Tab Body
            when (selectedTab) {
                0 -> {
                    if (orders.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.ReceiptLong,
                                title = "No orders yet",
                                subtitle = "Completed purchases and sandbox payment receipts will appear here.",
                            )
                        }
                    } else {
                        items(orders, key = { it.id }) { order ->
                            OrderHistoryCard(order = order)
                        }
                    }
                }

                1 -> {
                    if (downloads.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.Lock,
                                title = "No secure links yet",
                                subtitle = "Every purchased PDF generates a tokenized expiring link you can rotate or revoke anytime.",
                            )
                        }
                    } else {
                        items(downloads, key = { it.id }) { download ->
                            SecureLinkCard(
                                download = download,
                                isBusy = isBusy,
                                onCopy = { onCopyLink(download.secureUrl) },
                                onRotate = { onRotateLink(download) },
                                onRevoke = { onRevokeLink(download) },
                            )
                        }
                    }
                }

                2 -> {
                    if (emailDeliveries.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.MarkEmailRead,
                                title = "No automated emails yet",
                                subtitle = "Purchase confirmations with your secure download link are logged automatically here.",
                            )
                        }
                    } else {
                        items(emailDeliveries, key = { it.id }) { delivery ->
                            EmailDeliveryCard(
                                delivery = delivery,
                                isBusy = isBusy,
                                onInspect = { previewEmail = delivery },
                                onResend = { onResendEmail(delivery, effectiveDeliveryEmail) },
                                onOpenMail = { onOpenInMailApp(delivery) },
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showEditProfileDialog) {
        EditProfileDialog(
            initialName = effectiveName,
            initialDeliveryEmail = effectiveDeliveryEmail,
            initialCompany = profile?.companyName.orEmpty(),
            initialAutoEmail = profile?.autoEmailReceipts ?: true,
            onDismiss = { showEditProfileDialog = false },
            onSave = { name, email, company, autoEmail ->
                onUpdateProfile(name, email, company, autoEmail) {
                    showEditProfileDialog = false
                }
            },
        )
    }

    if (showPublishDialog) {
        PublishCourseDialog(
            onDismiss = { showPublishDialog = false },
            onPublish = { title, subtitle, category, price, pages, desc, cover ->
                onPublishCourse(title, subtitle, category, price, pages, desc, cover) {
                    showPublishDialog = false
                }
            },
        )
    }

    previewEmail?.let { delivery ->
        AlertDialog(
            onDismissRequest = { previewEmail = null },
            title = { Text(delivery.subject, style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("From: ${delivery.senderEmail}", style = MaterialTheme.typography.labelSmall)
                    Text("To: ${delivery.recipientEmail}", style = MaterialTheme.typography.labelSmall)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(delivery.bodyPreview, style = MaterialTheme.typography.bodyMedium)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = delivery.secureUrl,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { onOpenInMailApp(delivery); previewEmail = null }) {
                    Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open Mail App")
                }
            },
            dismissButton = {
                TextButton(onClick = { previewEmail = null }) { Text("Close") }
            },
        )
    }
}

@Composable
private fun KpiMetricCard(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun OrderHistoryCard(order: Order) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(order.orderNumber, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                StatusPill(
                    text = "${order.status} • TEST",
                    containerColor = SuccessContainer,
                    contentColor = SuccessEmerald,
                )
            }
            Text(order.courseTitle, style = MaterialTheme.typography.titleMedium)
            Text(
                text = "${formatTimestamp(order.createdAt)} • ${order.paymentMethod}${order.paymentLast4?.let { " ($it)" }.orEmpty()}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Receipt sent to ${order.recipientEmail}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = formatCurrency(order.amountTotal),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun SecureLinkCard(
    download: SecureDownload,
    isBusy: Boolean,
    onCopy: () -> Unit,
    onRotate: () -> Unit,
    onRevoke: () -> Unit,
) {
    val active = download.statusEnum == DownloadStatus.ACTIVE && !download.expiredByClock
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(download.courseTitle, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                StatusPill(
                    text = if (active) formatExpiryCountdown(download.expiresAtEpochMs) else download.statusEnum.label,
                    containerColor = if (active) SuccessContainer else WarningContainer,
                    contentColor = if (active) SuccessEmerald else WarningAmber,
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = download.secureUrl,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                    )
                    IconButton(onClick = onCopy, modifier = Modifier.testTag("copy_link_btn_${download.id}")) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy secure link", modifier = Modifier.size(18.dp))
                    }
                }
            }
            Text(
                text = "Downloads used: ${download.downloadCount} / ${download.maxDownloads} • Ref ${download.orderNumber}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onRotate,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("rotate_link_btn_${download.id}"),
                ) {
                    Icon(Icons.Filled.Autorenew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Rotate Token")
                }
                if (download.statusEnum == DownloadStatus.ACTIVE) {
                    OutlinedButton(
                        onClick = onRevoke,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("revoke_link_btn_${download.id}"),
                    ) {
                        Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Revoke")
                    }
                }
            }
        }
    }
}

@Composable
private fun EmailDeliveryCard(
    delivery: EmailDelivery,
    isBusy: Boolean,
    onInspect: () -> Unit,
    onResend: () -> Unit,
    onOpenMail: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onInspect),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Email,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Attempt #${delivery.attemptNumber}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                StatusPill(
                    text = delivery.statusEnum.label,
                    containerColor = SuccessContainer,
                    contentColor = SuccessEmerald,
                )
            }
            Text(delivery.subject, style = MaterialTheme.typography.titleMedium)
            Text(
                text = "To: ${delivery.recipientEmail} • ${formatTimestamp(delivery.createdAt)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = delivery.bodyPreview,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onResend,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("resend_email_btn_${delivery.id}"),
                ) {
                    Icon(Icons.Filled.Autorenew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Resend")
                }
                Button(
                    onClick = onOpenMail,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Mail App")
                }
            }
        }
    }
}

@Composable
private fun EditProfileDialog(
    initialName: String,
    initialDeliveryEmail: String,
    initialCompany: String,
    initialAutoEmail: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Boolean) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var email by remember { mutableStateOf(initialDeliveryEmail) }
    var company by remember { mutableStateOf(initialCompany) }
    var autoEmail by remember { mutableStateOf(initialAutoEmail) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Customer Preferences") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Delivery Email") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = company,
                    onValueChange = { company = it },
                    label = { Text("Company / Agency (optional)") },
                    singleLine = true,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Auto-email purchase receipts", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = autoEmail, onCheckedChange = { autoEmail = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, email, company, autoEmail) },
                enabled = name.isNotBlank() && email.contains("@"),
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun PublishCourseDialog(
    onDismiss: () -> Unit,
    onPublish: (String, String, CourseCategory, Double, Long, String, String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("29") }
    var pages by remember { mutableStateOf("96") }
    var description by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(CourseCategory.SEO) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Publish PDF Guide") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Subtitle") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("Price ($)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = pages, onValueChange = { pages = it }, label = { Text("Pages") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(CourseCategory.SEO, CourseCategory.PAID_ADS, CourseCategory.EMAIL).forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.name.take(4)) },
                        )
                    }
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (10+ chars)") },
                    minLines = 2,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cover = when (selectedCategory) {
                        CourseCategory.PAID_ADS -> "ads"
                        CourseCategory.EMAIL -> "email"
                        else -> "seo"
                    }
                    onPublish(
                        title,
                        subtitle,
                        selectedCategory,
                        price.toDoubleOrNull() ?: 29.0,
                        pages.toLongOrNull() ?: 96L,
                        description,
                        cover,
                    )
                },
                enabled = title.trim().length >= 3 && subtitle.trim().length >= 3 && description.trim().length >= 10,
            ) { Text("Publish") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
