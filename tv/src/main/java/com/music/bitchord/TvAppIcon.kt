package com.music.bitchord

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * Launcher icon choices for Android TV. The default entry is the `.MainActivity`
 * alias that also carries all the TV intent filters; selecting a Latino icon
 * enables one of the `.LauncherLatino*` aliases and disables that default alias.
 */
enum class TvAppIcon(val alias: String, val iconRes: Int, val title: String) {
    Default("MainActivity", R.mipmap.ic_launcher, "Sol Dorado (Default)"),
    LatinoSol("LauncherLatinoSol", R.mipmap.ic_latino_sol, "Sol Latino"),
    LatinoRosa("LauncherLatinoRosa", R.mipmap.ic_latino_rosa, "Rosa Latina"),
    LatinoTalavera("LauncherLatinoTalavera", R.mipmap.ic_latino_talavera, "Talavera Noche"),
    LatinoCafe("LauncherLatinoCafe", R.mipmap.ic_latino_cafe, "Café con Leche"),
    LatinoFuego("LauncherLatinoFuego", R.mipmap.ic_latino_fuego, "Fuego Tropical");

    private fun component(context: Context) =
        ComponentName(context.packageName, "com.music.bitchord.$alias")

    companion object {
        fun current(context: Context): TvAppIcon {
            val pm = context.packageManager
            return entries.firstOrNull {
                pm.getComponentEnabledSetting(it.component(context)) ==
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } ?: Default
        }

        /** Enables [icon] before disabling the rest so a launcher entry always exists. */
        fun apply(context: Context, icon: TvAppIcon) {
            val pm = context.packageManager
            pm.setComponentEnabledSetting(
                icon.component(context),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP,
            )
            entries.filter { it != icon }.forEach {
                pm.setComponentEnabledSetting(
                    it.component(context),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }
        }
    }
}
