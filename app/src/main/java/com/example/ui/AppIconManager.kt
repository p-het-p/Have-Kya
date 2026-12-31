package com.example.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.example.data.AppIconStyle

/**
 * Safely switches between the Dark and Light launcher icon activity-aliases
 * defined in AndroidManifest.xml without force-closing the active screen.
 */
object AppIconManager {
  private const val ALIAS_DARK = "com.example.LauncherDark"
  private const val ALIAS_LIGHT = "com.example.LauncherLight"

  fun applyIconStyle(context: Context, style: AppIconStyle) {
    val pm = context.packageManager
    val pkg = context.packageName
    val darkComponent = ComponentName(pkg, ALIAS_DARK)
    val lightComponent = ComponentName(pkg, ALIAS_LIGHT)

    val enableTarget = if (style == AppIconStyle.LIGHT) lightComponent else darkComponent
    val disableOther = if (style == AppIconStyle.LIGHT) darkComponent else lightComponent

    runCatching {
      val targetState = pm.getComponentEnabledSetting(enableTarget)
      if (targetState != PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
        pm.setComponentEnabledSetting(
          enableTarget,
          PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
          PackageManager.DONT_KILL_APP
        )
      }
      val otherState = pm.getComponentEnabledSetting(disableOther)
      if (otherState != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
        pm.setComponentEnabledSetting(
          disableOther,
          PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
          PackageManager.DONT_KILL_APP
        )
      }
    }
  }
}
