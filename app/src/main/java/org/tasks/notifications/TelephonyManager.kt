package org.tasks.notifications

import android.content.Context
import com.todoroo.andlib.utility.AndroidUtilities
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class TelephonyManager @Inject constructor(@ApplicationContext context: Context) {
    private val telephonyManager =
        context.getSystemService(Context.TELEPHONY_SERVICE) as android.telephony.TelephonyManager

    @Suppress("DEPRECATION")
    fun callStateIdle(): Boolean =
        AndroidUtilities.atLeastS() ||
            telephonyManager.callState == android.telephony.TelephonyManager.CALL_STATE_IDLE
}
