package com.theadditya.hanky.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager

class PhoneCallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == TelephonyManager.ACTION_PHONE_STATE_CHANGED) {
            val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE)
            if (state == TelephonyManager.EXTRA_STATE_RINGING ||
                state == TelephonyManager.EXTRA_STATE_OFFHOOK
            ) {
                // Incoming or ongoing call -> auto-pause focus session & silence ringing morning alarm
                FocusForegroundService.pauseFocus(context)
                WakeAlarmService.silenceForCall(context)
            }
        }
    }
}
