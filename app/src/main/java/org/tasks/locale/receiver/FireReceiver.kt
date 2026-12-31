package org.tasks.locale.receiver

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import timber.log.Timber
import com.twofortyfouram.locale.api.Intent as LocaleIntent

class FireReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Timber.d("Received %s", intent)
        if (intent.action != LocaleIntent.ACTION_FIRE_SETTING) {
            Timber.e("Intent action is not %s", LocaleIntent.ACTION_FIRE_SETTING)
            return
        }
        if (context.packageName != intent.`package` &&
            ComponentName(context, javaClass.name) != intent.component
        ) {
            Timber.e("Intent is not explicit")
            return
        }
        val bundle = intent.getBundleExtra(LocaleIntent.EXTRA_BUNDLE)
        if (bundle == null) {
            Timber.e("%s is missing", LocaleIntent.EXTRA_BUNDLE)
            return
        }
        TaskerWork.enqueueWork(context, bundle)
    }
}
