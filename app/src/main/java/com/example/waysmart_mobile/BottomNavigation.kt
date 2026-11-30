package com.example.waysmart_mobile

import android.app.Activity
import android.content.Intent
import android.view.View
import android.widget.TextView

internal object BottomNavigation {

    fun setup(activity: Activity, selected: String) {
        val destinations = listOf(
            R.id.navHome to (HomeActivity::class.java to "home"),
            R.id.navServices to (ServicesActivity::class.java to "services"),
            R.id.navVehicle to (VehicleActivity::class.java to "vehicle"),
            R.id.navProfile to (ProfileActivity::class.java to "profile"),
            R.id.navSettings to (SettingsActivity::class.java to "settings")
        )

        destinations.forEach { (viewId, destination) ->
            val (activityClass, key) = destination
            val item = activity.findViewById<TextView>(viewId)
            item.setTextColor(
                activity.getColor(
                    if (key == selected) R.color.ws_cyan_400 else R.color.ws_text_secondary
                )
            )
            if (key == selected) {
                item.isSelected = true
                item.contentDescription = "${item.contentDescription}, ${activity.getString(R.string.nav_current)}"
            } else {
                item.setOnClickListener {
                    if (activityClass != activity::class.java) {
                        activity.startActivity(
                            Intent(activity, activityClass).apply {
                                addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                            }
                        )
                    }
                }
            }
        }
    }
}
