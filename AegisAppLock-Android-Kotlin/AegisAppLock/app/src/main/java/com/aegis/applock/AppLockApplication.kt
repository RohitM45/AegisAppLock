package com.aegis.applock

import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.DataSource
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.memory.MemoryCache
import coil.request.Options
import com.aegis.applock.data.local.AppLockDatabase
import com.aegis.applock.data.repository.AppLockRepositoryImpl
import com.aegis.applock.data.repository.InstalledAppsRepositoryImpl
import com.aegis.applock.data.security.EncryptedPrefsStore
import com.aegis.applock.data.session.UnlockSessionManager
import com.aegis.applock.domain.repository.AppLockRepository
import com.aegis.applock.domain.repository.InstalledAppsRepository
import com.aegis.applock.domain.usecase.ObserveInstalledAppsUseCase
import com.aegis.applock.domain.usecase.ShouldInterceptPackageUseCase
import com.aegis.applock.domain.usecase.VerifyCredentialUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Custom Coil Fetcher that resolves installed application icons asynchronously on Dispatchers.IO
 * and caches decoded bitmaps in Coil's MemoryCache for locked 60/120fps LazyColumn scrolling.
 */
data class AppIconModel(val packageName: String)

class AppIconFetcher(
    private val context: Context,
    private val model: AppIconModel
) : Fetcher {
    override suspend fun fetch(): FetchResult? = withContext(Dispatchers.IO) {
        val drawable: Drawable = runCatching {
            context.packageManager.getApplicationIcon(model.packageName)
        }.getOrNull() ?: return@withContext null

        DrawableResult(
            drawable = drawable,
            isSampled = false,
            dataSource = DataSource.DISK
        )
    }

    class Factory(private val context: Context) : Fetcher.Factory<AppIconModel> {
        override fun create(data: AppIconModel, options: Options, imageLoader: ImageLoader): Fetcher {
            return AppIconFetcher(context.applicationContext, data)
        }
    }
}

class AppContainer(context: Context) {
    private val encryptedPrefsStore = EncryptedPrefsStore(context)
    val database: AppLockDatabase = AppLockDatabase.create(context)
    val sessionManager: UnlockSessionManager = UnlockSessionManager()

    val appLockRepository: AppLockRepository = AppLockRepositoryImpl(encryptedPrefsStore)
    val installedAppsRepository: InstalledAppsRepository = InstalledAppsRepositoryImpl(context)

    val observeInstalledApps = ObserveInstalledAppsUseCase(installedAppsRepository, appLockRepository)
    val shouldInterceptPackage = ShouldInterceptPackageUseCase(appLockRepository, sessionManager)
    val verifyCredential = VerifyCredentialUseCase(appLockRepository, sessionManager)
}

class AppLockApplication : Application(), ImageLoaderFactory {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                add(AppIconFetcher.Factory(this@AppLockApplication))
            }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.20)
                    .build()
            }
            .crossfade(false)
            .build()
    }
}
