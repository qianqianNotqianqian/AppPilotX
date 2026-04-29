package io.github.muntashirakon.AppManager

import android.app.Application
import android.content.Context
import android.os.Build
import androidx.annotation.Keep

import com.topjohnwu.superuser.Shell

import dalvik.system.ZipPathValidator

import io.github.muntashirakon.AppManager.main.AppStore
import io.github.muntashirakon.AppManager.utils.Utils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.lsposed.hiddenapibypass.HiddenApiBypass

class MyApplication : Application() {

    companion object {
        lateinit var context: Application
        init {
            Shell.enableVerboseLogging = BuildConfig.DEBUG
            Shell.setDefaultBuilder(Shell.Builder.create()
                .setFlags(Shell.FLAG_MOUNT_MASTER)
                .setTimeout(10))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                // We don't rely on the system to detect a zip slip attack
                ZipPathValidator.clearCallback()
            }
        }
    }

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        context = this
        AppStore.init(this)
        applicationScope.launch {
            AppStore.loadFromDb() // 你之前想加的后台加载
        }
    }

    @Keep
    protected override fun attachBaseContext(base: Context?) {
        super.attachBaseContext(base)
        if (!Utils.isRoboUnitTest()) {
            HiddenApiBypass.addHiddenApiExemptions("")
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_RUNNING_CRITICAL) {
            StaticDataset.cleanup()
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        StaticDataset.cleanup()
    }

    override fun onTerminate() {
        super.onTerminate()
        StaticDataset.cleanup()
    }
}