package io.github.muntashirakon.AppManager.main.ui.fragments

import androidx.lifecycle.lifecycleScope
import io.github.muntashirakon.AppManager.R
import io.github.muntashirakon.AppManager.base.BaseFragmentBinding
import io.github.muntashirakon.AppManager.databinding.FragmentInfoBinding
import io.github.muntashirakon.AppManager.utils.ClipboardUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FragmentPermissions : BaseFragmentBinding<FragmentInfoBinding>() {
    companion object {
        fun newInstance(packageName: String): FragmentPermissions {
            return FragmentPermissions().newInstance(FragmentPermissions(), packageName)
        }
    }

    override fun loadData() {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val packageInfo = getPackageInfo()
                val permissions = packageInfo.requestedPermissions
                val infoList = mutableListOf<CommonAdapter.InfoItem>()

                if (permissions.isNullOrEmpty()) {
                    withContext(Dispatchers.Main) { handleEmptyData("该应用未申请任何权限") }
                    return@launch
                }

                permissions.forEach { perm ->
                    infoList.add(CommonAdapter.InfoItem(perm, getPermissionLabel(perm)))
                }

                withContext(Dispatchers.Main) {
                    commonAdapter.submitList(infoList)
                    commonAdapter.setOnItemLongClickListener { item ->
                        ClipboardUtils.copyToClipboard(requireContext(), "权限", "${item.title}/${item.desc}")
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

    private fun getPermissionLabel(permName: String): String {
        return try {
            val pm = requireContext().packageManager
            pm.getPermissionInfo(permName, 0).loadLabel(pm).toString()
        } catch (e: Exception) {
            "未知权限"
        }
    }
}