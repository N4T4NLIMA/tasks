package org.tasks.data

import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.tasks.data.entity.CaldavAccount
import tasks.kmp.generated.resources.Res
import tasks.kmp.generated.resources.caldav
import tasks.kmp.generated.resources.gtasks_GPr_header
import tasks.kmp.generated.resources.ic_google
import tasks.kmp.generated.resources.ic_outline_cloud_off_24px
import tasks.kmp.generated.resources.ic_round_icon
import tasks.kmp.generated.resources.ic_webdav_logo
import tasks.kmp.generated.resources.local_lists
import tasks.kmp.generated.resources.tasks_org_account

data class AccountIcon(val drawable: DrawableResource, val tinted: Boolean)

val CaldavAccount.composeTitle: StringResource?
    get() = when {
        isTasksOrg -> Res.string.tasks_org_account
        isCaldavAccount -> Res.string.caldav
        isGoogleTasks -> Res.string.gtasks_GPr_header
        isLocalList -> Res.string.local_lists
        else -> null
    }

val CaldavAccount.composeIcon: AccountIcon?
    get() = when {
        isTasksOrg -> AccountIcon(Res.drawable.ic_round_icon, false)
        isCaldavAccount -> AccountIcon(Res.drawable.ic_webdav_logo, true)
        isGoogleTasks -> AccountIcon(Res.drawable.ic_google, false)
        isLocalList -> AccountIcon(Res.drawable.ic_outline_cloud_off_24px, true)
        else -> null
    }
