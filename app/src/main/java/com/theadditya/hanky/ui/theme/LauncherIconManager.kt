package com.theadditya.hanky.ui.theme

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.theadditya.hanky.R

/**
 * Synchronizes Android's home/app-menu launcher icon (<activity-alias>) and in-app
 * brand logo drawables with the active [ColorThemePalette], keeping Volcanic Ember default.
 */
object LauncherIconManager {

    private const val ALIAS_PREFIX = "com.theadditya.hanky.Launcher"

    private val aliasSuffixByPalette: Map<ColorThemePalette, String> = mapOf(
        ColorThemePalette.CRIMSON_EMBER to "VolcanicEmber",
        ColorThemePalette.HANKY_ORCHID to "VelvetPlum",
        ColorThemePalette.CYBER_INDIGO to "CobaltBlueprint",
        ColorThemePalette.SOLAR_AMBER to "Terracotta",
        ColorThemePalette.MONOCHROME to "EditorialInk",
        ColorThemePalette.EMERALD_SAGE to "BotanicalPine"
    )

    fun aliasClassNameFor(paletteId: String): String {
        val palette = ColorThemePalette.fromId(paletteId)
        val suffix = aliasSuffixByPalette[palette] ?: "VolcanicEmber"
        return "$ALIAS_PREFIX$suffix"
    }

    fun themeLogoDrawableRes(paletteId: String): Int {
        return when (ColorThemePalette.fromId(paletteId)) {
            ColorThemePalette.CRIMSON_EMBER -> R.drawable.ic_launcher_foreground_volcanic_ember
            ColorThemePalette.HANKY_ORCHID -> R.drawable.ic_launcher_foreground_velvet_plum
            ColorThemePalette.CYBER_INDIGO -> R.drawable.ic_launcher_foreground_cobalt_blueprint
            ColorThemePalette.SOLAR_AMBER -> R.drawable.ic_launcher_foreground_terracotta
            ColorThemePalette.MONOCHROME -> R.drawable.ic_launcher_foreground_editorial_ink
            ColorThemePalette.EMERALD_SAGE -> R.drawable.ic_launcher_foreground_botanical_pine
        }
    }

    fun needsSync(context: Context, paletteId: String): Boolean {
        val appContext = context.applicationContext
        val pm = appContext.packageManager ?: return false
        val pkg = appContext.packageName
        val targetPalette = ColorThemePalette.fromId(paletteId)
        val targetClass = aliasClassNameFor(paletteId)

        return runCatching {
            val targetState = pm.getComponentEnabledSetting(ComponentName(pkg, targetClass))
            val isTargetActive = targetState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                (targetPalette == ColorThemePalette.CRIMSON_EMBER &&
                    targetState == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
            if (!isTargetActive) return@runCatching true

            aliasSuffixByPalette.any { (palette, suffix) ->
                val cls = "$ALIAS_PREFIX$suffix"
                if (cls == targetClass) {
                    false
                } else {
                    val state = pm.getComponentEnabledSetting(ComponentName(pkg, cls))
                    val isDisabled = state == PackageManager.COMPONENT_ENABLED_STATE_DISABLED ||
                        (palette != ColorThemePalette.CRIMSON_EMBER &&
                            state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
                    !isDisabled
                }
            }
        }.getOrDefault(false)
    }

    fun syncLauncherIcon(context: Context, paletteId: String) {
        val appContext = context.applicationContext
        val pm = appContext.packageManager ?: return
        val pkg = appContext.packageName
        val targetClass = aliasClassNameFor(paletteId)

        if (!needsSync(appContext, paletteId)) return

        runCatching {
            // Enable target alias first so Android always sees a valid LAUNCHER entry.
            pm.setComponentEnabledSetting(
                ComponentName(pkg, targetClass),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )

            for ((_, suffix) in aliasSuffixByPalette) {
                val cls = "$ALIAS_PREFIX$suffix"
                if (cls != targetClass) {
                    pm.setComponentEnabledSetting(
                        ComponentName(pkg, cls),
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }
        }
    }
}
