package com.financas.app.core.launcher

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.financas.app.domain.model.AppDesign

object LauncherIconSwitcher {
    private const val PACKAGE = "com.financas.app"

    fun aliasFor(design: AppDesign): String = when (design) {
        AppDesign.BLOCKS -> "$PACKAGE.MainActivity"
        AppDesign.CLASSIC -> "$PACKAGE.LauncherClassic"
        AppDesign.STATEMENT -> "$PACKAGE.LauncherStatement"
        AppDesign.LEVEL -> "$PACKAGE.LauncherLevel"
    }

    fun apply(context: Context, design: AppDesign) {
        val ordered = listOf(design) + AppDesign.entries.filter { it != design }
        try {
            ordered.forEach { setEnabled(context, it, it == design) }
        } catch (_: Exception) {
        }
    }

    private fun setEnabled(context: Context, design: AppDesign, enabled: Boolean) {
        val component = ComponentName(context.packageName, aliasFor(design))
        val current = context.packageManager.getComponentEnabledSetting(component)
        val isEnabled = current == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
            (current == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && design == AppDesign.DEFAULT)
        if (isEnabled == enabled) return
        context.packageManager.setComponentEnabledSetting(
            component,
            if (enabled) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP
        )
    }
}
