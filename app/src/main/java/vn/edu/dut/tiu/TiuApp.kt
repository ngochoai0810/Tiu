package vn.edu.dut.tiu

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import vn.edu.dut.tiu.di.AppContainer
import vn.edu.dut.tiu.worker.ReminderManager

class TiuApp : Application() {
    lateinit var container: AppContainer
        private set

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    companion object {
        lateinit var instance: TiuApp
            private set
    }
    
    override fun onCreate() {
        super.onCreate()
        instance = this
        container = AppContainer()
        ReminderManager.ensureNotificationChannels(this)
    }
}
