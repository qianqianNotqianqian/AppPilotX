package io.github.muntashirakon.AppManager.main.ui

import android.content.Context
import androidx.fragment.app.Fragment
import io.github.muntashirakon.AppManager.R
import io.github.muntashirakon.AppManager.main.ui.fragments.FragmentActivities
import io.github.muntashirakon.AppManager.main.ui.fragments.FragmentAppInfo
import io.github.muntashirakon.AppManager.main.ui.fragments.FragmentLibraries
import io.github.muntashirakon.AppManager.main.ui.fragments.FragmentPermissions
import io.github.muntashirakon.AppManager.main.ui.fragments.FragmentProviders
import io.github.muntashirakon.AppManager.main.ui.fragments.FragmentReceivers
import io.github.muntashirakon.AppManager.main.ui.fragments.FragmentServices
import io.github.muntashirakon.AppManager.main.ui.fragments.FragmentSignatures

object AppInfoPages {
    fun getPages(context: Context) = listOf(
        PageConfig(context.getString(R.string.tab_info)) { packageName ->
            FragmentAppInfo.newInstance(packageName)
        },
        PageConfig(context.getString(R.string.tab_activity)) { packageName ->
            FragmentActivities.newInstance(packageName)
        },
        PageConfig(context.getString(R.string.tab_service)) { packageName ->
            FragmentServices.newInstance(packageName)
        },
        PageConfig(context.getString(R.string.tab_receiver)) { packageName ->
            FragmentReceivers.newInstance(packageName)
        },
        PageConfig(context.getString(R.string.tab_provider)) { packageName ->
            FragmentProviders.newInstance(packageName)
        },
        PageConfig(context.getString(R.string.tab_permission)) { packageName ->
            FragmentPermissions.newInstance(packageName)
        },
        PageConfig(context.getString(R.string.tab_signature)) { packageName ->
            FragmentSignatures.newInstance(packageName)
        },
        PageConfig(context.getString(R.string.tab_libs)) { packageName ->
            FragmentLibraries.newInstance(packageName)
        }
    )

    data class PageConfig(
        val title: String,
        val createFragment: (packageName: String) -> Fragment
    )

}