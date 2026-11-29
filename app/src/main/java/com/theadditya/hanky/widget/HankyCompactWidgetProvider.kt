package com.theadditya.hanky.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle

class HankyCompactWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        HankyWidgetRenderer.updateWidgets(context, appWidgetManager, appWidgetIds, isCompact = true)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        HankyWidgetRenderer.updateWidgets(context, appWidgetManager, intArrayOf(appWidgetId), isCompact = true)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        HankyWidgetRenderer.handleIncomingAction(context, intent)
    }
}
