package org.tasks.data

import android.net.Uri
import org.tasks.data.entity.UserActivity

fun UserActivity.setPicture(uri: Uri?) {
    picture = uri?.toString()
}

val UserActivity.pictureUri: Uri?
    get() = if (picture.isNullOrBlank()) null else Uri.parse(picture)
