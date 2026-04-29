package io.github.muntashirakon.AppManager.main.ui.fragments

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.view.View
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import io.github.muntashirakon.AppManager.R
import io.github.muntashirakon.AppManager.base.BaseFragmentBinding
import io.github.muntashirakon.AppManager.databinding.FragmentInfoBinding
import io.github.muntashirakon.AppManager.details.manifest.ManifestViewerActivity
import io.github.muntashirakon.AppManager.formatTime
import io.github.muntashirakon.AppManager.logs.Log
import io.github.muntashirakon.AppManager.main.AppInfo.CREATOR.getPrimaryCpuAbi
import io.github.muntashirakon.AppManager.scanner.ScannerActivity
import io.github.muntashirakon.AppManager.toast
import io.github.muntashirakon.AppManager.utils.ClipboardUtils
import io.github.muntashirakon.AppManager.utils.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class FragmentAppInfo : BaseFragmentBinding<FragmentInfoBinding>() {
    companion object {
        fun newInstance(packageName: String): FragmentAppInfo {
            return FragmentAppInfo().newInstance(FragmentAppInfo(), packageName)
        }
    }

    override fun loadData() {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val packageInfo = getPackageInfo()
                val appInfo = packageInfo.applicationInfo!!

                val infoList = mutableListOf<CommonAdapter.InfoItem>()
                val flags = mutableListOf<String>()

                infoList.add(CommonAdapter.InfoItem(getString(R.string.info_min_sdk), appInfo.minSdkVersion.toString()))
                infoList.add(CommonAdapter.InfoItem(getString(R.string.info_target_sdk), appInfo.targetSdkVersion.toString()))
                infoList.add(CommonAdapter.InfoItem(getString(R.string.info_source_dir), appInfo.sourceDir))
                infoList.add(CommonAdapter.InfoItem(getString(R.string.info_data_dir), appInfo.dataDir))
                infoList.add(CommonAdapter.InfoItem(getString(R.string.info_protected_data_dir), appInfo.deviceProtectedDataDir))
                infoList.add(CommonAdapter.InfoItem(getString(R.string.info_native_lib_dir), appInfo.nativeLibraryDir))

                val isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                infoList.add(CommonAdapter.InfoItem(getString(R.string.info_app_type), if (isSystemApp) getString(R.string.info_system_app) else getString(R.string.info_user_app)))
                infoList.add(CommonAdapter.InfoItem(getString(R.string.info_install_time), DateUtils.formatLongDateTime(requireContext(), packageInfo.firstInstallTime)))
                infoList.add(CommonAdapter.InfoItem(getString(R.string.info_update_time), DateUtils.formatLongDateTime(requireContext(), packageInfo.lastUpdateTime)))
                infoList.add(CommonAdapter.InfoItem(getString(R.string.info_uid), appInfo.uid.toString()))

                if ((appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0) flags.add("SYSTEM")
                if ((appInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0) flags.add("DEBUGGABLE")
                if ((appInfo.flags and ApplicationInfo.FLAG_TEST_ONLY) != 0) flags.add("TEST_ONLY")
                if ((appInfo.flags and ApplicationInfo.FLAG_MULTIARCH) != 0) flags.add("MULTIARCH")
                if ((appInfo.flags and ApplicationInfo.FLAG_HARDWARE_ACCELERATED) != 0) flags.add("HW_ACCELERATED")

                val flagText = if (flags.isEmpty()) getString(R.string.info_none) else flags.joinToString(" | ")
                infoList.add(CommonAdapter.InfoItem(getString(R.string.info_flags), flagText))
                infoList.add(CommonAdapter.InfoItem(getString(R.string.info_primary_abi), getPrimaryCpuAbi(appInfo)))

                val mainActivity = requireContext().packageManager.getLaunchIntentForPackage(packageInfo.packageName)?.component?.className ?: getString(R.string.info_none)
                infoList.add(CommonAdapter.InfoItem(getString(R.string.info_main_activity), mainActivity))

                withContext(Dispatchers.Main) {
                    listOf(binding.infoLayout, binding.tagCloud, binding.horiLayout).forEach { it.visibility = View.VISIBLE }
                    binding.icon.setImageDrawable(appInfo.loadIcon(requireContext().packageManager))
                    binding.label.text = appInfo.loadLabel(requireContext().packageManager)
                    binding.packageName.text = packageInfo.packageName
                    binding.version.text = requireContext().getString(R.string.version_name_with_code, packageInfo.versionName, packageInfo.longVersionCode)
                    setupHorizontalActionButtons(packageInfo.packageName)

                    commonAdapter.submitList(infoList)
                    commonAdapter.setOnItemLongClickListener { item ->
                        ClipboardUtils.copyToClipboard(requireContext(), "应用信息", "${item.title}/${item.desc}")
                        true
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    handleException(getString(R.string.msg_failed_get_info), e)
                }
            }
        }
    }

    private fun setupHorizontalActionButtons(packageName: String) {
        lifecycleScope.launch {
            val layout = binding.horizontalLayout
            layout.removeAllViews()
            val buttons = mutableListOf<ActionItem>()

            withContext(Dispatchers.IO) {
                val launchIntent = requireContext().packageManager.getLaunchIntentForPackage(packageName)
                if (launchIntent != null) {
                    buttons.add(ActionItem(R.string.action_launch, R.drawable.ic_launch) {
                        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        startActivity(launchIntent)
                        toast("已启动应用")
                    })
                }
                buttons.add(ActionItem(R.string.action_uninstall, R.drawable.ic_trash_can) {
                    val intent = Intent(Intent.ACTION_DELETE).setData("package:$packageName".toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    requireContext().startActivity(intent)
                })
                buttons.add(ActionItem(R.string.action_info_setting, R.drawable.ic_settings) {
                    val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).setData(Uri.fromParts("package", packageName, null))
                    startActivity(intent)
                })
                buttons.add(ActionItem(R.string.action_view_manifest, R.drawable.ic_package) {
                    lifecycleScope.launch { selectApkFile {
                        val intent = Intent(requireActivity(), ManifestViewerActivity::class.java).putExtra("apkPath", it).putExtra(ManifestViewerActivity.EXTRA_PACKAGE_NAME, packageName)
                        startActivity(intent)
                    } }
                })
                buttons.add(ActionItem(R.string.action_scanner, R.drawable.ic_settings) {
                    lifecycleScope.launch { selectApkFile {
                        val intent = Intent(requireContext(), ScannerActivity::class.java).setData(Uri.fromFile(File(it)))
                        startActivity(intent)
                    } }
                })
            }

            withContext(Dispatchers.Main) {
                buttons.forEach { layout.addView(it.toActionButton(requireContext(), layout)) }
            }
        }
    }

    private suspend fun selectApkFile(onApkSelected: (String) -> Unit) {
        val appInfo = getPackageInfo().applicationInfo ?: return
        val paths = mutableListOf<String>()
        val names = mutableListOf<String>()
        paths.add(appInfo.sourceDir)
        names.add(File(appInfo.sourceDir).name)
        appInfo.splitSourceDirs?.forEach {
            paths.add(it)
            names.add(File(it).name)
        }
        if (paths.size > 1) {
            var selected = 0
            MaterialAlertDialogBuilder(requireContext()).setTitle(R.string.choose_split_apk)
                .setSingleChoiceItems(names.toTypedArray(), 0) { _, i -> selected = i }
                .setPositiveButton(R.string.action_confirm) { _, _ -> onApkSelected(paths[selected]) }
                .setNegativeButton(R.string.action_cancel, null).show()
        } else {
            onApkSelected(appInfo.sourceDir)
        }
    }
}