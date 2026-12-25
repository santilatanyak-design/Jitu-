package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.Course
import com.example.data.CourseCategory
import com.example.ui.theme.EmeraldPrimary

@Composable
fun StorefrontScreen(
    courses: List<Course>,
    ownedCourseIds: Set<String>,
    bookmarkedIds: Set<String>,
    selectedCategory: CourseCategory?,
    searchQuery: String,
    userFirstName: String,
    onSelectCategory: (CourseCategory?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenCourse: (Course) -> Unit,
    onToggleBookmark: (Course, Boolean) -> Unit,
    onOpenBundle: () -> Unit,
) {
    val filteredCourses = remember(courses, selectedCategory, searchQuery) {
        courses.filter { course ->
            val matchesCat = selectedCategory == null || course.categoryEnum == selectedCategory
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                course.title.lowercase().contains(q) ||
                course.subtitle.lowercase().contains(q) ||
                course.categoryEnum.label.lowercase().contains(q)
            matchesCat && matchesQuery
        }
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_banner_1798220924572)
    } else null

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Greeting Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "JITU DIGITAL",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Welcome, $userFirstName",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    StatusPill(
                        text = "${ownedCourseIds.size} Owned",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        icon = Icons.Filled.MenuBook,
                    )
                }
            }

            // Editorial Hero Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(onClick = onOpenBundle)
                        .testTag("hero_bundle_banner"),
                ) {
                    AsyncImage(
                        model = R.drawable.img_hero_banner_1798220924572,
                        contentDescription = "Complete Growth Marketing PDF Bundle banner",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        EmeraldPrimary.copy(alpha = 0.96f),
                                        EmeraldPrimary.copy(alpha = 0.80f),
                                        Color.Transparent,
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxWidth(0.70f)
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatusPill(
                            text = "2026 ALL-ACCESS PACK",
                            containerColor = Color(0xFFE8B45E),
                            contentColor = Color(0xFF281900),
                        )
                        Text(
                            text = "5 PDF Playbooks.\nOne Growth System.",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                        )
                        Text(
                            text = "Use code JITU20 at checkout for 20% off.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD6EDE3),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Button(
                            onClick = onOpenBundle,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = EmeraldPrimary,
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("explore_bundle_button"),
                        ) {
                            Text("Explore Bundle", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Trust Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TrustTile(
                        icon = Icons.Filled.Lock,
                        label = "Secure Links",
                        modifier = Modifier.weight(1f),
                    )
                    TrustTile(
                        icon = Icons.Filled.MarkEmailRead,
                        label = "Auto Email",
                        modifier = Modifier.weight(1f),
                    )
                    TrustTile(
                        icon = Icons.Filled.MenuBook,
                        label = "PDF Export",
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Search Field
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Search SEO, ads, email, analytics guides…") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search guides",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear search",
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("catalog_search_input"),
                )
            }

            // Category Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { onSelectCategory(null) },
                        label = { Text("All Guides") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier.testTag("chip_all"),
                    )
                    CourseCategory.entries.forEach { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { onSelectCategory(category) },
                            label = { Text(category.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier.testTag("chip_${category.name.lowercase()}"),
                        )
                    }
                }
            }

            // Catalog Section Title
            item {
                SectionHeader(
                    title = selectedCategory?.label ?: "Featured Playbooks",
                    subtitle = "${filteredCourses.size} downloadable PDF course${if (filteredCourses.size == 1) "" else "s"}",
                )
            }

            if (filteredCourses.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.Search,
                        title = "No matching PDF guides",
                        subtitle = "Try clearing your search term or switching categories.",
                    )
                }
            } else {
                items(filteredCourses, key = { it.id }) { course ->
                    CourseCatalogCard(
                        course = course,
                        owned = course.id in ownedCourseIds,
                        bookmarked = course.id in bookmarkedIds,
                        onOpenDetail = { onOpenCourse(course) },
                        onToggleBookmark = { onToggleBookmark(course, course.id in bookmarkedIds) },
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun TrustTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}
