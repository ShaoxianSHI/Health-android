package io.github.shaoxianshi.health

import android.app.Application
import android.content.Context
import io.github.shaoxianshi.health.core.data.HealthRepository
import io.github.shaoxianshi.health.core.data.cache.SnapshotCache
import io.github.shaoxianshi.health.core.data.garmin.GarminApi
import io.github.shaoxianshi.health.core.data.settings.AppSettings
import io.github.shaoxianshi.health.core.data.settings.CredentialStore

class HealthApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/** 手动依赖容器：项目初期只有一条数据链路，不需要引入 DI 框架。 */
class AppContainer(context: Context) {
    val appSettings = AppSettings(context)
    val credentialStore = CredentialStore(context)
    val repository = HealthRepository(
        api = GarminApi(),
        credentials = credentialStore,
        cache = SnapshotCache(context),
    )
}
