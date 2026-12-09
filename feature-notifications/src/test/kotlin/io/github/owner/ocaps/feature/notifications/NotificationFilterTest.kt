package io.github.owner.ocaps.feature.notifications

import android.app.Notification
import android.app.NotificationManager
import android.service.notification.NotificationListenerService
import io.github.owner.ocaps.core.events.AppFilterMode
import io.github.owner.ocaps.core.events.IslandEventType
import io.github.owner.ocaps.core.events.NotificationRules
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.jupiter.api.Test

class NotificationFilterTest {
    private fun baseCandidate(
        packageName: String = "com.example.msg",
        flags: Int = 0,
        isOngoingFlag: Boolean = false,
        category: String? = Notification.CATEGORY_MESSAGE,
        importance: Int = NotificationManager.IMPORTANCE_DEFAULT,
        matchesInterruptionFilter: Boolean = true,
        isMediaStyle: Boolean = false,
        title: String = "Alex",
        preview: String = "See you at 5!",
    ) = NotificationCandidate(
        packageName = packageName,
        flags = flags,
        isOngoingFlag = isOngoingFlag,
        category = category,
        importance = importance,
        matchesInterruptionFilter = matchesInterruptionFilter,
        isMediaStyle = isMediaStyle,
        title = title,
        preview = preview,
    )

    @Test
    fun `rejects own package, ongoing, group summary, silent, and media notifications`() {
        val rules = NotificationRules()
        val own = "io.github.owner.ocaps"

        NotificationFilter
            .evaluate(
                baseCandidate(packageName = own),
                own,
                rules,
                NotificationListenerService.INTERRUPTION_FILTER_ALL,
            ).shouldBeInstanceOf<NotificationFilterResult.Rejected>()

        NotificationFilter.evaluate(
            baseCandidate(isOngoingFlag = true),
            own,
            rules,
            NotificationListenerService.INTERRUPTION_FILTER_ALL,
        ) shouldBe NotificationFilterResult.Rejected("ongoing")

        NotificationFilter.evaluate(
            baseCandidate(flags = Notification.FLAG_GROUP_SUMMARY),
            own,
            rules,
            NotificationListenerService.INTERRUPTION_FILTER_ALL,
        ) shouldBe NotificationFilterResult.Rejected("group_summary")

        NotificationFilter.evaluate(
            baseCandidate(importance = NotificationManager.IMPORTANCE_LOW),
            own,
            rules,
            NotificationListenerService.INTERRUPTION_FILTER_ALL,
        ) shouldBe NotificationFilterResult.Rejected("silent")

        NotificationFilter.evaluate(
            baseCandidate(isMediaStyle = true),
            own,
            rules,
            NotificationListenerService.INTERRUPTION_FILTER_ALL,
        ) shouldBe NotificationFilterResult.Rejected("media_session_handled")
    }

    @Test
    fun `respects Do Not Disturb interruption filters`() {
        val rules = NotificationRules(respectDoNotDisturb = true)
        val own = "io.github.owner.ocaps"

        NotificationFilter.evaluate(
            baseCandidate(),
            own,
            rules,
            NotificationListenerService.INTERRUPTION_FILTER_NONE,
        ) shouldBe NotificationFilterResult.Rejected("do_not_disturb")

        NotificationFilter.evaluate(
            baseCandidate(matchesInterruptionFilter = false),
            own,
            rules,
            NotificationListenerService.INTERRUPTION_FILTER_PRIORITY,
        ) shouldBe NotificationFilterResult.Rejected("do_not_disturb")

        NotificationFilter
            .evaluate(
                baseCandidate(category = Notification.CATEGORY_ALARM),
                own,
                rules,
                NotificationListenerService.INTERRUPTION_FILTER_ALARMS,
            ).shouldBeInstanceOf<NotificationFilterResult.Accepted>()
    }

    @Test
    fun `applies allow-list, block-list, and per-app priority bonus`() {
        val rules =
            NotificationRules(
                filterMode = AppFilterMode.ALLOW_LIST,
                allowedPackages = setOf("com.vip.app"),
                perAppPriorityBonus = mapOf("com.vip.app" to 120),
            )
        val own = "io.github.owner.ocaps"

        NotificationFilter.evaluate(
            baseCandidate(packageName = "com.other.app"),
            own,
            rules,
            NotificationListenerService.INTERRUPTION_FILTER_ALL,
        ) shouldBe NotificationFilterResult.Rejected("package_filtered")

        val accepted =
            NotificationFilter.evaluate(
                baseCandidate(packageName = "com.vip.app"),
                own,
                rules,
                NotificationListenerService.INTERRUPTION_FILTER_ALL,
            )
        accepted shouldBe
            NotificationFilterResult.Accepted(
                IslandEventType.NOTIFICATION.defaultPriority + 120,
            )
    }
}
