package com.example

import android.app.Application
import com.example.audio.AudioBoosterEngine
import com.example.data.db.TwinSpaceDatabase
import com.example.data.preferences.BoosterPreferencesStore
import com.example.data.repository.TwinSpaceRepository
import com.example.virtual.VirtualSandboxEngine

class AppContainer(application: Application) {
    private val database by lazy { TwinSpaceDatabase.getInstance(application) }
    val boosterStore by lazy { BoosterPreferencesStore(application) }
    val sandboxEngine by lazy { VirtualSandboxEngine(application) }
    val audioBoosterEngine by lazy { AudioBoosterEngine(application) }
    val repository by lazy {
        TwinSpaceRepository(
            context = application,
            cloneDao = database.cloneInstanceDao(),
            boosterStore = boosterStore,
            sandboxEngine = sandboxEngine
        )
    }
}
class TwinSpaceApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun attachBaseContext(base: android.content.Context) {
        super.attachBaseContext(base)
        com.fvbox.lib.FCore.get().init(base)
    }

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
