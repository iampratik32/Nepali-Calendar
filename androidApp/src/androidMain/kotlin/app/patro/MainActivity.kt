package app.patro

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.patro.data.utils.DataUpdate
import app.patro.data.utils.DataUpdateBus
import app.patro.widgets.Widgets

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { App() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Widget tap while the app is open. A fresh start already opens at today.
        if (intent.getBooleanExtra(EXTRA_TODAY, false)) DataUpdateBus.publish(DataUpdate.SHOW_TODAY)
    }

    override fun onResume() {
        super.onResume()
        // Opening the app is one of the widgets' refresh triggers.
        Widgets.updateAllAsync(this)
    }

    companion object {
        const val EXTRA_TODAY = "app.patro.TODAY"
    }
}
