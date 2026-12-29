package org.siloserver.admin

import android.app.Application
import android.content.Context
import org.siloserver.admin.data.AdminRepository
import org.siloserver.admin.data.SessionStore
import org.siloserver.admin.data.SiloApi

class AppContainer(context: Context) {
    val store: SessionStore = SessionStore(context)
    val api: SiloApi = SiloApi(store)
    val repository: AdminRepository = AdminRepository(api, store)
}

class SiloAdminApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
