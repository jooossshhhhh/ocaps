package io.github.owner.ocaps.core.events

import kotlinx.coroutines.flow.StateFlow

/**
 * Mode controlling how per-app notification filtering is evaluated.
 */
enum class AppFilterMode {
    /** Show notifications from all apps except those in [blockedPackages]. */
    BLOCK_LIST,

    /** Show notifications only from apps explicitly listed in [allowedPackages]. */
    ALLOW_LIST,
}

/**
 * Per-app notification filtering, display presentation, and priority override policy.
 */
data class NotificationRules(
    val filterMode: AppFilterMode = AppFilterMode.BLOCK_LIST,
    val blockedPackages: Set<String> = emptySet(),
    val allowedPackages: Set<String> = emptySet(),
    val perAppPriorityBonus: Map<String, Int> = emptyMap(),
    val ignoreOngoing: Boolean = true,
    val ignoreSilent: Boolean = true,
    val ignoreGroupSummaries: Boolean = true,
    val respectDoNotDisturb: Boolean = true,
    val showActionButtons: Boolean = true,
    val maxTextLines: Int = 3,
    val displayDurationSec: Int = 6,
    val skipDuplicates: Boolean = true,
    val showFromOpenApp: Boolean = false,
    val notificationStyle: NotificationStyleMode = NotificationStyleMode.CARD,
    val buttonAccentArgb: Long = 0xFF00C896L,
    val useAppIconAccent: Boolean = true,
) {
    /**
     * Returns true when notifications from [packageName] are permitted under the active rule set.
     */
    fun isPackageAllowed(packageName: String): Boolean =
        when (filterMode) {
            AppFilterMode.BLOCK_LIST -> packageName !in blockedPackages
            AppFilterMode.ALLOW_LIST -> packageName in allowedPackages
        }

    /**
     * Computes effective priority score for [packageName] given a baseline [basePriority].
     */
    fun effectivePriority(
        packageName: String,
        basePriority: Int,
    ): Int = basePriority + (perAppPriorityBonus[packageName] ?: 0)
}

/**
 * Read-only provider of [NotificationRules] shared between settings storage and notification feature.
 */
interface NotificationRulesProvider {
    val rules: StateFlow<NotificationRules>
}
