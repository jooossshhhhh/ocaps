package io.github.owner.ocaps.feature.notifications

import android.app.Notification
import android.app.NotificationManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import io.github.owner.ocaps.core.events.IslandEventType
import io.github.owner.ocaps.core.events.NotificationRules

/**
 * Snapshot of metadata extracted from a [StatusBarNotification] and [NotificationListenerService.Ranking]
 * so filtering logic stays pure, fast, and unit-testable.
 */
data class NotificationCandidate(
    val packageName: String,
    val flags: Int,
    val isOngoingFlag: Boolean,
    val category: String?,
    val importance: Int,
    val matchesInterruptionFilter: Boolean,
    val isMediaStyle: Boolean,
    val title: String,
    val preview: String,
)

/**
 * Result of evaluating a [NotificationCandidate] against [NotificationRules] and DND state.
 */
sealed interface NotificationFilterResult {
    data class Accepted(
        val priority: Int,
    ) : NotificationFilterResult

    data class Rejected(
        val reason: String,
    ) : NotificationFilterResult
}

/**
 * Evaluates incoming notifications against Ocaps privacy, noise-reduction, DND, and per-app rules.
 */
object NotificationFilter {
    fun evaluate(
        candidate: NotificationCandidate,
        ownPackageName: String,
        rules: NotificationRules,
        interruptionFilter: Int,
    ): NotificationFilterResult {
        val rejection = findRejectionReason(candidate, ownPackageName, rules, interruptionFilter)
        if (rejection != null) {
            return NotificationFilterResult.Rejected(rejection)
        }
        val priority =
            rules.effectivePriority(
                packageName = candidate.packageName,
                basePriority = IslandEventType.NOTIFICATION.defaultPriority,
            )
        return NotificationFilterResult.Accepted(priority)
    }

    private fun findRejectionReason(
        candidate: NotificationCandidate,
        ownPackageName: String,
        rules: NotificationRules,
        interruptionFilter: Int,
    ): String? =
        when {
            candidate.packageName.isBlank() || candidate.packageName == ownPackageName -> "self_or_blank"
            !rules.isPackageAllowed(candidate.packageName) -> "package_filtered"
            candidate.isMediaStyle -> "media_session_handled"
            rules.ignoreOngoing && isOngoing(candidate) -> "ongoing"
            rules.ignoreGroupSummaries && (candidate.flags and Notification.FLAG_GROUP_SUMMARY) != 0 -> "group_summary"
            rules.ignoreSilent && candidate.importance <= NotificationManager.IMPORTANCE_LOW -> "silent"
            rules.respectDoNotDisturb && isBlockedByDnd(candidate, interruptionFilter) -> "do_not_disturb"
            candidate.title.isBlank() && candidate.preview.isBlank() -> "empty_content"
            else -> null
        }

    private fun isOngoing(candidate: NotificationCandidate): Boolean =
        candidate.isOngoingFlag ||
            (candidate.flags and Notification.FLAG_ONGOING_EVENT) != 0 ||
            (candidate.flags and Notification.FLAG_FOREGROUND_SERVICE) != 0

    private fun isBlockedByDnd(
        candidate: NotificationCandidate,
        interruptionFilter: Int,
    ): Boolean =
        when (interruptionFilter) {
            NotificationListenerService.INTERRUPTION_FILTER_NONE -> true
            NotificationListenerService.INTERRUPTION_FILTER_ALARMS ->
                candidate.category != Notification.CATEGORY_ALARM

            NotificationListenerService.INTERRUPTION_FILTER_PRIORITY ->
                !candidate.matchesInterruptionFilter

            else -> false
        }

    fun fromStatusBarNotification(
        sbn: StatusBarNotification,
        ranking: NotificationListenerService.Ranking?,
    ): NotificationCandidate {
        val notification = sbn.notification
        val extras = notification?.extras
        val title =
            extras
                ?.getCharSequence(Notification.EXTRA_TITLE)
                ?.toString()
                ?.trim()
                .orEmpty()
        val text =
            extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()
                ?: extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()
                ?: ""
        val hasMediaSession = extras?.containsKey(Notification.EXTRA_MEDIA_SESSION) == true
        val isMedia =
            hasMediaSession ||
                notification?.category == Notification.CATEGORY_TRANSPORT

        val importance = ranking?.importance ?: NotificationManager.IMPORTANCE_DEFAULT
        val matchesDnd = ranking?.matchesInterruptionFilter() ?: true

        return NotificationCandidate(
            packageName = sbn.packageName.orEmpty(),
            flags = notification?.flags ?: 0,
            isOngoingFlag = sbn.isOngoing,
            category = notification?.category,
            importance = importance,
            matchesInterruptionFilter = matchesDnd,
            isMediaStyle = isMedia,
            title = title,
            preview =
                text
                    .lineSequence()
                    .firstOrNull()
                    ?.trim()
                    .orEmpty(),
        )
    }
}
