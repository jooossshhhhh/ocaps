package io.github.owner.ocaps.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.owner.ocaps.core.events.AppFilterMode
import io.github.owner.ocaps.core.events.NotificationRules
import io.github.owner.ocaps.ui.apps.InstalledAppInfo

/**
 * Searchable per-app allow/block list and per-app notification priority editor.
 */
@Composable
fun AppRulesScreen(
    apps: List<InstalledAppInfo>,
    isLoading: Boolean,
    rules: NotificationRules,
    onRequestLoad: () -> Unit,
    onFilterModeChange: (AppFilterMode) -> Unit,
    onTogglePackage: (packageName: String, enabled: Boolean) -> Unit,
    onPriorityChange: (packageName: String, bonus: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(Unit) {
        onRequestLoad()
    }

    var searchQuery by remember { mutableStateOf("") }
    val filteredApps =
        remember(apps, searchQuery) {
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) {
                apps
            } else {
                apps.filter {
                    it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
                }
            }
        }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AppFilterHeader(
            filterMode = rules.filterMode,
            searchQuery = searchQuery,
            onFilterModeChange = onFilterModeChange,
            onSearchChange = { searchQuery = it },
        )

        if (isLoading && apps.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                items(filteredApps, key = { it.packageName }) { app ->
                    AppRuleItemCard(
                        app = app,
                        enabled = rules.isPackageAllowed(app.packageName),
                        priorityBonus = rules.perAppPriorityBonus[app.packageName] ?: 0,
                        onToggle = { checked -> onTogglePackage(app.packageName, checked) },
                        onPriorityChange = { bonus -> onPriorityChange(app.packageName, bonus) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AppFilterHeader(
    filterMode: AppFilterMode,
    searchQuery: String,
    onFilterModeChange: (AppFilterMode) -> Unit,
    onSearchChange: (String) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = filterMode == AppFilterMode.BLOCK_LIST,
            onClick = { onFilterModeChange(AppFilterMode.BLOCK_LIST) },
            label = { Text("Allow all except blocked") },
        )
        FilterChip(
            selected = filterMode == AppFilterMode.ALLOW_LIST,
            onClick = { onFilterModeChange(AppFilterMode.ALLOW_LIST) },
            label = { Text("Only allowed apps") },
        )
    }

    OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchChange,
        placeholder = { Text("Search apps or package name") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = {
            if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { onSearchChange("") }) {
                    Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                }
            }
        },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppRuleItemCard(
    app: InstalledAppInfo,
    enabled: Boolean,
    priorityBonus: Int,
    onToggle: (Boolean) -> Unit,
    onPriorityChange: (Int) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (app.icon != null) {
                    Image(
                        bitmap = app.icon,
                        contentDescription = null,
                        modifier =
                            Modifier
                                .size(36.dp)
                                .clip(CircleShape),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = null,
                        modifier = Modifier.size(36.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Switch(checked = enabled, onCheckedChange = onToggle)
            }

            if (enabled) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PRIORITY_PRESETS.forEach { (bonus, label) ->
                        FilterChip(
                            selected = priorityBonus == bonus,
                            onClick = { onPriorityChange(bonus) },
                            label = { Text(label) },
                        )
                    }
                }
            }
        }
    }
}

private val PRIORITY_PRESETS =
    listOf(
        -100 to "Low",
        0 to "Normal",
        150 to "High",
        250 to "VIP",
    )
