package com.mirageforge.manager

import android.app.Application
import android.content.pm.ApplicationInfo
import com.mirageforge.manager.data.AppPreferences
import com.mirageforge.manager.data.MirageRepository
import com.mirageforge.manager.ipc.MirageIpcClient
import com.topjohnwu.superuser.Shell

class MirageApp : Application() {

    lateinit var preferences: AppPreferences
        private set

    lateinit var ipcClient: MirageIpcClient
        private set

    lateinit var repository: MirageRepository
        private set

    override fun onCreate() {
        super.onCreate()
        runCatching {
            val isDebug = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
            Shell.enableVerboseLogging = isDebug
            Shell.setDefaultBuilder(
                Shell.Builder.create()
                    .setFlags(Shell.FLAG_MOUNT_MASTER)
                    .setTimeout(10L)
            )
        }

        preferences = AppPreferences(this)
        ipcClient = MirageIpcClient(this)
        repository = MirageRepository(this, ipcClient)
    }

    override fun onTerminate() {
        runCatching { ipcClient.disconnect() }
        super.onTerminate()
    }
}
