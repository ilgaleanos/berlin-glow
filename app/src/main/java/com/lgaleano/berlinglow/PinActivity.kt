package com.lgaleano.berlinglow

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Bundle
import android.widget.Toast

/** Launcher entry point: its only job is to ask the launcher to pin the widget
 *  to the home screen, since MIUI/HyperOS hides the widget drawer in different
 *  places per launcher version. */
class PinActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val mgr = AppWidgetManager.getInstance(this)
        val provider = ComponentName(this, BerlinWidgetProvider::class.java)
        if (mgr.isRequestPinAppWidgetSupported) {
            mgr.requestPinAppWidget(provider, null, null)
        } else {
            Toast.makeText(this, "Agrega el widget 'Berlin Glow' desde el selector de widgets de tu pantalla de inicio.", Toast.LENGTH_LONG).show()
        }
        finish()
    }
}
