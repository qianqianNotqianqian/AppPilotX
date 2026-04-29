package io.github.muntashirakon.AppManager.main.ui.fragments

import android.content.pm.ActivityInfo
import androidx.lifecycle.lifecycleScope
import com.google.android.material.color.MaterialColors
import io.github.muntashirakon.AppManager.R
import io.github.muntashirakon.AppManager.base.BaseFragmentBinding
import io.github.muntashirakon.AppManager.databinding.FragmentInfoBinding
import io.github.muntashirakon.AppManager.utils.ClipboardUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FragmentReceivers : BaseFragmentBinding<FragmentInfoBinding>() {
    companion object {
        fun newInstance(packageName: String): FragmentReceivers {
            return FragmentReceivers().newInstance(FragmentReceivers(), packageName)
        }
    }

    override fun loadData() {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val packageInfo = getPackageInfo()
                val receivers = packageInfo.receivers
                val infoList = mutableListOf<CommonAdapter.InfoItem>()

                if (receivers.isNullOrEmpty()) {
                    infoList.add(CommonAdapter.InfoItem("提示", "该应用未声明任何 BroadcastReceiver"))
                    withContext(Dispatchers.Main) { commonAdapter.submitList(infoList) }
                    return@launch
                }

                receivers.forEach { addReceiverInfo(infoList, it) }

                withContext(Dispatchers.Main) {
                    commonAdapter.submitList(infoList)
                    commonAdapter.setOnItemLongClickListener { item ->
                        ClipboardUtils.copyToClipboard(requireContext(), "广播接收器", "${item.title}/${item.desc}")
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

    private fun addReceiverInfo(list: MutableList<CommonAdapter.InfoItem>, info: ActivityInfo) {
        val name = info.name ?: "未知"
        val exported = info.exported
        val color = if (exported) {
            MaterialColors.getColor(binding.root, androidx.appcompat.R.attr.colorPrimary)
        } else {
            MaterialColors.getColor(binding.root, androidx.appcompat.R.attr.colorError)
        }
        list.add(CommonAdapter.InfoItem(name, "Receiver权限：${info.permission}", color))
    }
}