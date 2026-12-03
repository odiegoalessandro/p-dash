package dev.personaldashboard.feature.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper

/** Unwraps the hosting [Activity] so permission and consent flows can target it. */
internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
