package io.github.muntashirakon.AppManager.main.ui.fragments

import android.content.Intent
import android.content.pm.ActivityInfo
import androidx.lifecycle.lifecycleScope
import com.google.android.material.color.MaterialColors
import io.github.muntashirakon.AppManager.R
import io.github.muntashirakon.AppManager.base.BaseFragmentBinding
import io.github.muntashirakon.AppManager.databinding.FragmentInfoBinding
import io.github.muntashirakon.AppManager.toast
import io.github.muntashirakon.AppManager.utils.ClipboardUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FragmentActivities : BaseFragmentBinding<FragmentInfoBinding>() {
    companion object {
        fun newInstance(packageName: String): FragmentActivities {
            return FragmentActivities().newInstance(FragmentActivities(), packageName)
        }
    }

    override fun loadData() {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val packageInfo = getPackageInfo()
                val activities = packageInfo.activities
                val infoList = mutableListOf<CommonAdapter.InfoItem>()

                if (activities.isNullOrEmpty()) {
                    handleEmptyData("该应用未声明任何 Activity")
                    return@launch
                }

                activities.forEach { activity ->
                    addActivityInfo(infoList, activity)
                }

                withContext(Dispatchers.Main) {
                    commonAdapter.submitList(infoList)
                    commonAdapter.setOnItemClickListener { item ->
                        val targetActivity = activities.firstOrNull { it.name == item.title }
                        targetActivity?.let { openActivity(it) }
                    }
                    commonAdapter.setOnItemLongClickListener { item ->
                        ClipboardUtils.copyToClipboard(requireContext(), "活动类名", item.title)
                        toast("已复制：${item.title}")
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

    private fun openActivity(activityInfo: ActivityInfo) {
        val packageName = activityInfo.packageName
        val activityClassName = activityInfo.name
        val isExported = activityInfo.exported

        if (isExported) {
            try {
                val intent = Intent().apply {
                    setClassName(packageName, activityClassName)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                startActivity(intent)
            } catch (e: Exception) {
                toast("打开失败：${e.message}")
            }
        } else {
            lifecycleScope.launch(Dispatchers.IO) {
                val success = openActivityWithRoot(packageName, activityClassName)
                withContext(Dispatchers.Main) {
                    toast(if (success) "已通过 Root 权限打开 Activity" else "打开失败，请检查 Root 权限")
                }
            }
        }
    }

    private fun openActivityWithRoot(packageName: String, activityClassName: String): Boolean {
        return try {
            val cmd = "am start -n $packageName/$activityClassName"
            val process = Runtime.getRuntime().exec(arrayOf("su", "-c", cmd))
            process.waitFor() == 0
        } catch (e: Exception) {
            false
        }
    }

    private fun addActivityInfo(list: MutableList<CommonAdapter.InfoItem>, info: ActivityInfo) {
        val name = info.name ?: "未知"
        val exported = info.exported
        val color = if (exported) {
            MaterialColors.getColor(binding.root, androidx.appcompat.R.attr.colorPrimary)
        } else {
            MaterialColors.getColor(binding.root, androidx.appcompat.R.attr.colorError)
        }
        val launchMode = when (info.launchMode) {
            0 -> "standard"
            1 -> "singleTop"
            2 -> "singleTask"
            3 -> "singleInstance"
            else -> "未知(${info.launchMode})"
        }
        list.add(CommonAdapter.InfoItem(name, "启动模式：${launchMode}", color))
    }
}