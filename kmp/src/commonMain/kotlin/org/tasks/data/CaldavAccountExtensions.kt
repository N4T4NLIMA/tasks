package org.tasks.data

import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.tasks.data.entity.CaldavAccount
import tasks.kmp.generated.resources.Res
import tasks.kmp.generated.resources.caldav
import tasks.kmp.generated.resources.gtasks_GPr_header
import tasks.kmp.generated.resources.ic_google
import tasks.kmp.generated.resources.ic_outline_cloud_off_24px
import tasks.kmp.generated.resources.ic_webdav_logo
import tasks.kmp.generated.resources.local_lists

data class AccountIcon(val drawable: DrawableResource, val tinted: Boolean)

val CaldavAccount.composeTitle: StringResource?
    get() = when {
        isCaldavAccount -> Res.string.caldav
        isGoogleTasks -> Res.string.gtasks_GPr_header
        isLocalList -> Res.string.local_lists
        else -> null
    }

val CaldavAccount.composeIcon: AccountIcon?
    get() = when {
        isCaldavAccount -> AccountIcon(Res.drawable.ic_webdav_logo, true)
        isGoogleTasks -> AccountIcon(Res.drawable.ic_google, false)
        isLocalList -> AccountIcon(Res.drawable.ic_outline_cloud_off_24px, true)
        else -> null
    }
