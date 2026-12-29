package org.tasks.compose.settings

import org.tasks.themes.TasksIcons
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.tasks.AppStore
import org.tasks.PlatformConfiguration
import org.tasks.TasksUrls
import tasks.kmp.generated.resources.Res
import tasks.kmp.generated.resources.acalendar
import tasks.kmp.generated.resources.android
import tasks.kmp.generated.resources.caldav_server_nextcloud
import tasks.kmp.generated.resources.desktop
import tasks.kmp.generated.resources.google_tasks_selection_description
import tasks.kmp.generated.resources.gtasks_GPr_header
import tasks.kmp.generated.resources.ios
import tasks.kmp.generated.resources.ic_google
import tasks.kmp.generated.resources.ic_xandikos
import tasks.kmp.generated.resources.kvaesitso
import tasks.kmp.generated.resources.mcp_server
import tasks.kmp.generated.resources.radicale
import tasks.kmp.generated.resources.tasker
import tasks.kmp.generated.resources.todoagenda
import tasks.kmp.generated.resources.works_with_acalendar_description
import tasks.kmp.generated.resources.works_with_automation
import tasks.kmp.generated.resources.works_with_calendars
import tasks.kmp.generated.resources.works_with_content_provider
import tasks.kmp.generated.resources.works_with_content_provider_description
import tasks.kmp.generated.resources.works_with_developers
import tasks.kmp.generated.resources.works_with_kvaesitso_description
import tasks.kmp.generated.resources.works_with_launchers
import tasks.kmp.generated.resources.works_with_mcp_description
import tasks.kmp.generated.resources.works_with_nextcloud_description
import tasks.kmp.generated.resources.works_with_radicale_description
import tasks.kmp.generated.resources.works_with_tag_official
import tasks.kmp.generated.resources.works_with_tag_sync
import tasks.kmp.generated.resources.works_with_servers
import tasks.kmp.generated.resources.works_with_services
import tasks.kmp.generated.resources.works_with_tasker_description
import tasks.kmp.generated.resources.works_with_todoagenda_description
import tasks.kmp.generated.resources.works_with_xandikos_description
import tasks.kmp.generated.resources.xandikos

data class WorksWithLinks(
    val web: String,
    val play: String? = null,
    val fdroid: String? = null,
) {
    fun url(store: AppStore): String = when (store) {
        AppStore.GOOGLE_PLAY -> play?.let { "market://details?id=$it" }
        AppStore.FDROID -> fdroid?.let { "https://f-droid.org/packages/$it/" }
        AppStore.APP_STORE, AppStore.NONE -> null
    } ?: web
}

enum class WorksWithTag(val label: StringResource) {
    OFFICIAL(Res.string.works_with_tag_official),
    ANDROID(Res.string.android),
    IOS(Res.string.ios),
    DESKTOP(Res.string.desktop),
    SYNC(Res.string.works_with_tag_sync),
}

data class WorksWithEntry(
    val title: StringResource,
    val description: StringResource,
    val libreDescription: StringResource? = null,
    val links: WorksWithLinks? = null,
    val icon: String? = null,
    val iconDrawable: DrawableResource? = null,
    val tintIcon: Boolean = true,
    val tags: Set<WorksWithTag> = setOf(WorksWithTag.ANDROID),
    val available: (PlatformConfiguration) -> Boolean = { true },
    val requiresStore: AppStore? = null,
    val requiresStoreDescription: StringResource? = null,
    val showPricingIfUnsubscribed: Boolean = false,
    val openMcpSettingsOnDesktop: Boolean = false,
)


data class WorksWithGroup(
    val title: StringResource,
    val entries: List<WorksWithEntry>,
    val available: (PlatformConfiguration) -> Boolean = { true },
)

val worksWithCatalog = listOf(
    WorksWithGroup(
        title = Res.string.works_with_services,
        entries = listOf(
            WorksWithEntry(
                title = Res.string.gtasks_GPr_header,
                description = Res.string.google_tasks_selection_description,
                iconDrawable = Res.drawable.ic_google,
                tintIcon = false,
                tags = setOf(WorksWithTag.SYNC),
                available = { it.supportsGoogleTasks },
                links = WorksWithLinks(web = TasksUrls.GOOGLE_TASKS),
            ),
        ),
    ),
    WorksWithGroup(
        title = Res.string.works_with_servers,
        entries = listOf(
            WorksWithEntry(
                title = Res.string.caldav_server_nextcloud,
                description = Res.string.works_with_nextcloud_description,
                icon = TasksIcons.CLOUD,
                tags = setOf(WorksWithTag.SYNC),
                links = WorksWithLinks(web = "https://nextcloud.com/"),
            ),
            WorksWithEntry(
                title = Res.string.radicale,
                description = Res.string.works_with_radicale_description,
                icon = TasksIcons.DNS,
                tags = setOf(WorksWithTag.SYNC),
                links = WorksWithLinks(web = "https://radicale.org/"),
            ),
            WorksWithEntry(
                title = Res.string.xandikos,
                description = Res.string.works_with_xandikos_description,
                iconDrawable = Res.drawable.ic_xandikos,
                tintIcon = false,
                tags = setOf(WorksWithTag.SYNC),
                links = WorksWithLinks(web = "https://www.xandikos.org/"),
            ),
        ),
    ),
    WorksWithGroup(
        title = Res.string.works_with_launchers,
        entries = listOf(
            WorksWithEntry(
                title = Res.string.kvaesitso,
                description = Res.string.works_with_kvaesitso_description,
                icon = TasksIcons.APPS,
                tags = setOf(WorksWithTag.ANDROID),
                links = WorksWithLinks(web = "https://kvaesitso.mm20.de/"),
            ),
        ),
    ),
    WorksWithGroup(
        title = Res.string.works_with_calendars,
        entries = listOf(
            WorksWithEntry(
                title = Res.string.acalendar,
                description = Res.string.works_with_acalendar_description,
                icon = TasksIcons.CALENDAR_MONTH,
                tags = setOf(WorksWithTag.ANDROID),
                links = WorksWithLinks(
                    web = "https://play.google.com/store/apps/details?id=org.withouthat.acalendarplus",
                    play = "org.withouthat.acalendarplus",
                ),
            ),
            WorksWithEntry(
                title = Res.string.todoagenda,
                description = Res.string.works_with_todoagenda_description,
                icon = TasksIcons.WIDGETS,
                tags = setOf(WorksWithTag.ANDROID),
                links = WorksWithLinks(
                    web = "https://github.com/andstatus/todoagenda",
                    play = "org.andstatus.todoagenda",
                    fdroid = "org.andstatus.todoagenda",
                ),
            ),
        ),
    ),
    WorksWithGroup(
        title = Res.string.works_with_automation,
        entries = listOf(
            WorksWithEntry(
                title = Res.string.tasker,
                description = Res.string.works_with_tasker_description,
                icon = TasksIcons.BOLT,
                tags = setOf(WorksWithTag.ANDROID),
                links = WorksWithLinks(
                    web = TasksUrls.TASKER,
                    play = "net.dinglisch.android.taskerm",
                ),
            ),
            WorksWithEntry(
                title = Res.string.mcp_server,
                description = Res.string.works_with_mcp_description,
                icon = TasksIcons.SMART_TOY,
                tags = setOf(WorksWithTag.DESKTOP),
                openMcpSettingsOnDesktop = true,
                links = WorksWithLinks(web = TasksUrls.DOWNLOAD),
            ),
        ),
    ),
    WorksWithGroup(
        title = Res.string.works_with_developers,
        entries = listOf(
            WorksWithEntry(
                title = Res.string.works_with_content_provider,
                description = Res.string.works_with_content_provider_description,
                icon = TasksIcons.API,
                tags = setOf(WorksWithTag.ANDROID),
                links = WorksWithLinks(web = TasksUrls.CONTENT_PROVIDER),
            ),
        ),
    ),
)

fun worksWithGroups(
    configuration: PlatformConfiguration,
    tag: WorksWithTag? = null,
): List<WorksWithGroup> = worksWithCatalog.mapNotNull { group ->
    if (!group.available(configuration)) return@mapNotNull null
    val entries = group.entries.filter { entry ->
        entry.available(configuration) && (tag == null || tag in entry.tags)
    }
    group.takeIf { entries.isNotEmpty() }?.copy(entries = entries)
}
