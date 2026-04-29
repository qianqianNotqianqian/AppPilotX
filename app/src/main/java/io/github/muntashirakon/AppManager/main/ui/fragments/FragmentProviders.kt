package io.github.muntashirakon.AppManager.main.ui.fragments

import android.content.pm.ProviderInfo
import androidx.lifecycle.lifecycleScope
import com.google.android.material.color.MaterialColors
import io.github.muntashirakon.AppManager.R
import io.github.muntashirakon.AppManager.base.BaseFragmentBinding
import io.github.muntashirakon.AppManager.databinding.FragmentInfoBinding
import io.github.muntashirakon.AppManager.utils.ClipboardUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FragmentProviders : BaseFragmentBinding<FragmentInfoBinding>() {
    companion object {
        fun newInstance(packageName: String): FragmentProviders {
            return FragmentProviders().newInstance(FragmentProviders(), packageName)
        }
    }

    override fun loadData() {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val packageInfo = getPackageInfo()
                val providers = packageInfo.providers
                val infoList = mutableListOf<CommonAdapter.InfoItem>()

                if (providers.isNullOrEmpty()) {
                    infoList.add(CommonAdapter.InfoItem("提示", "该应用未声明任何 ContentProvider"))
                    withContext(Dispatchers.Main) { commonAdapter.submitList(infoList) }
                    return@launch
                }

                providers.forEach { addProviderInfo(infoList, it) }

                withContext(Dispatchers.Main) {
                    commonAdapter.submitList(infoList)
                    commonAdapter.setOnItemLongClickListener { item ->
                        ClipboardUtils.copyToClipboard(requireContext(), "内容提供器", "${item.title}/${item.desc}")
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

    private fun addProviderInfo(list: MutableList<CommonAdapter.InfoItem>, info: ProviderInfo) {
        val name = info.name ?: "未知"
        val exported = info.exported
        val color = if (exported) {
            MaterialColors.getColor(binding.root, androidx.appcompat.R.attr.colorPrimary)
        } else {
            MaterialColors.getColor(binding.root, androidx.appcompat.R.attr.colorError)
        }
        list.add(CommonAdapter.InfoItem(name, "Provider授权标识：${info.authority}", color))
    }
}