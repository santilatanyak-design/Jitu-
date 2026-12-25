package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CatalogSeedData
import com.example.data.Course
import com.example.data.DownloadStatus
import com.example.data.SecureDownload
import com.example.data.formatExpiryCountdown
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer

@Composable
fun LibraryScreen(
    downloads: List<SecureDownload>,
    isBusy: Boolean,
    onBrowseStore: () -> Unit,
    onReadInApp: (SecureDownload) -> Unit,
    onDownloadAndOpenPdf: (SecureDownload) -> Unit,
    onSaveToDevice: (SecureDownload) -> Unit,
    onSharePdf: (SecureDownload) -> Unit,
    onRotateLink: (SecureDownload) -> Unit,
) {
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
            item {
                Column {
                    Text(
                        text = "MY PDF VAULT",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Purchased Library",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Read playbooks offline, export licensed PDFs, or rotate expiring links.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (downloads.isEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(12.dp))
                    EmptyStateCard(
                        icon = Icons.Filled.MenuBook,
                        title = "Your PDF library is empty",
                        subtitle = "Purchase a digital marketing playbook to unlock instant reader access, secure download links, and automated email delivery.",
                        action = {
                            Button(
                                onClick = onBrowseStore,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("library_browse_store_button"),
                            ) {
                                Text("Browse Playbooks")
                            }
                        },
                    )
                }
            } else {
                items(downloads, key = { it.id }) { download ->
                    val statusColor = when {
                        download.statusEnum == DownloadStatus.REVOKED -> MaterialTheme.colorScheme.error to MaterialTheme.colorScheme.errorContainer
                        download.expiredByClock || download.quotaExhausted -> WarningAmber to WarningContainer
                        else -> SuccessEmerald to SuccessContainer
                    }
                    val statusLabel = when {
                        download.statusEnum == DownloadStatus.REVOKED -> "Revoked"
                        download.expiredByClock -> "Expired"
                        download.quotaExhausted -> "Limit Reached"
                        else -> formatExpiryCountdown(download.expiresAtEpochMs)
                    }
                    val progress = (download.downloadCount.toFloat() / download.maxDownloads.coerceAtLeast(1L)).coerceIn(0f, 1f)

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("library_item_${download.id}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CourseCoverImage(
                                    coverKey = download.coverKey,
                                    contentDescription = download.courseTitle,
                                    modifier = Modifier.width(86.dp),
                                    aspectRatio = 4f / 3f,
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    StatusPill(
                                        text = statusLabel,
                                        containerColor = statusColor.second,
                                        contentColor = statusColor.first,
                                        icon = Icons.Filled.Lock,
                                    )
                                    Text(
                                        text = download.courseTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "Order ${download.orderNumber}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Secure Link Quota",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "${download.downloadCount} / ${download.maxDownloads} downloads",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { progress },
                                    color = if (download.usable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = { onReadInApp(download) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("read_pdf_btn_${download.id}"),
                                ) {
                                    Icon(Icons.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Read", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (download.usable) onDownloadAndOpenPdf(download) else onRotateLink(download)
                                    },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .testTag("download_pdf_btn_${download.id}"),
                                ) {
                                    Icon(
                                        imageVector = if (download.usable) Icons.Filled.Download else Icons.Filled.Autorenew,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (download.usable) "Open PDF" else "Refresh Link", maxLines = 1)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { onSaveToDevice(download) },
                                    enabled = !isBusy && download.statusEnum == DownloadStatus.ACTIVE,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Filled.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Save File", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onSharePdf(download) },
                                    enabled = !isBusy && download.statusEnum == DownloadStatus.ACTIVE,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Share PDF", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfReaderScreen(
    course: Course,
    download: SecureDownload,
    recipientEmail: String,
    onBack: () -> Unit,
    onExportPdf: () -> Unit,
) {
    val highlights = CatalogSeedData.chapterHighlightsFor(course)
    val totalPages = highlights.size + 1
    val pagerState = rememberPagerState(pageCount = { totalPages })

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = course.title,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                        )
                        Text(
                            text = "Page ${pagerState.currentPage + 1} of $totalPages • Swipe to turn",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("reader_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close reader")
                    }
                },
                actions = {
                    IconButton(onClick = onExportPdf, modifier = Modifier.testTag("reader_export_button")) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = "Export PDF")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            )
        },
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            pageSpacing = 14.dp,
        ) { page ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 3.dp,
                modifier = Modifier.fillMaxSize(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (page == 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(EmeraldPrimary, RoundedCornerShape(14.dp))
                                .padding(20.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "JITU DIGITAL • ${course.edition.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFFDEA8),
                                )
                                Text(
                                    text = course.title,
                                    style = MaterialTheme.typography.displayMedium,
                                    color = Color.White,
                                )
                                Text(
                                    text = course.subtitle,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color(0xFFD6EDE3),
                                )
                            }
                        }
                        CourseCoverImage(
                            coverKey = course.coverKey,
                            contentDescription = course.title,
                            modifier = Modifier.fillMaxWidth(),
                            aspectRatio = 16f / 9f,
                        )
                        Text(
                            text = course.description,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            text = "Licensed Copy: $recipientEmail",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Order: ${download.orderNumber} • Token: ${download.secureToken.take(16)}…",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        val (moduleTitle, summary) = highlights[page - 1]
                        Text(
                            text = "MODULE $page OF ${highlights.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                        Text(
                            text = moduleTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f))
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "Action Takeaway",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "Document your current conversion baseline, apply one focused iteration from this chapter this week, and track impact inside your weekly scorecard.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = "Personal PDF License • $recipientEmail • ${download.orderNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
