package io.github.muntashirakon.AppManager.main.ui.fragments

import androidx.lifecycle.lifecycleScope
import io.github.muntashirakon.AppManager.base.BaseFragmentBinding
import io.github.muntashirakon.AppManager.databinding.FragmentInfoBinding
import io.github.muntashirakon.AppManager.utils.ClipboardUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FragmentLibraries : BaseFragmentBinding<FragmentInfoBinding>() {
    companion object {
        fun newInstance(packageName: String): FragmentLibraries {
            return FragmentLibraries().newInstance(FragmentLibraries(), packageName)
        }
    }

    override fun loadData() {
        lifecycleScope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                commonAdapter.setOnItemLongClickListener { item ->
                    ClipboardUtils.copyToClipboard(requireContext(), "共享库", "${item.title}/${item.desc}")
                    true
                }
                handleEmptyData("该应用无原生库(SO)文件")
            }
        }
    }
}