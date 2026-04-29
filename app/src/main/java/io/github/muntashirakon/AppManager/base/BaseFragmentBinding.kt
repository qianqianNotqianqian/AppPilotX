package io.github.muntashirakon.AppManager.base

import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.viewbinding.ViewBinding
import io.github.muntashirakon.AppManager.databinding.FragmentInfoBinding
import io.github.muntashirakon.AppManager.enableEdgeToEdgePaddingListener
import io.github.muntashirakon.AppManager.main.ui.fragments.CommonAdapter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

abstract class BaseFragmentBinding<VB : ViewBinding> : Fragment(), IBinding<VB> {
    // 通用属性
    protected lateinit var packageName: String
    protected lateinit var commonAdapter: CommonAdapter
    protected var isDataLoaded = false
    private val ARG_PACKAGE_NAME = "packageName"

    // 耗时 PackageInfo 获取，放到协程里
    protected suspend fun getPackageInfo(): PackageInfo = withContext(Dispatchers.IO) {
        requireContext().packageManager.getPackageInfo(
            packageName,
            PackageManager.GET_ACTIVITIES
                    or PackageManager.GET_SERVICES
                    or PackageManager.GET_RECEIVERS
                    or PackageManager.GET_PROVIDERS
                    or PackageManager.GET_META_DATA
                    or PackageManager.GET_PERMISSIONS
                    or PackageManager.GET_SIGNING_CERTIFICATES
        )
    }

    private var _binding: VB? = null
    override val binding: VB get() = checkNotNull(_binding) { "Binding has been destroyed" }

    // 抽象方法：子类实现，内部会自动运行在协程中
    protected abstract fun loadData()

    // 可选重写：自定义错误提示文本
    protected open fun getErrorTip(): String = "加载失败"

    // 可选重写：自定义空数据提示文本
    protected open fun getEmptyTip(): String = "暂无数据"

    // 创建实例通用方法（子类可直接调用）
    protected fun <T : BaseFragmentBinding<*>> newInstance(
        fragment: T,
        packageName: String
    ): T {
        val args = Bundle()
        args.putString(ARG_PACKAGE_NAME, packageName)
        fragment.arguments = args
        return fragment
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = inflateBinding(layoutInflater)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        packageName = arguments?.getString(ARG_PACKAGE_NAME).orEmpty()
        initRecyclerView()
        initView()
    }

    // 可选重写：子类自定义View初始化
    protected open fun initView() {}

    // 通用RecyclerView初始化
    private fun initRecyclerView() {
        commonAdapter = CommonAdapter()
        val infoBinding = binding as FragmentInfoBinding
        infoBinding.recyclerView.layoutManager = LinearLayoutManager(context)
        infoBinding.recyclerView.adapter = commonAdapter
    }

    override fun onResume() {
        super.onResume()
        if (!isDataLoaded && packageName.isNotEmpty()) {
            lifecycleScope.launch {
                try {
                    loadData()
                    isDataLoaded = true
                } catch (e: Exception) {
                    handleException("加载数据失败", e)
                }
            }
        }
    }

    // 通用异常处理
    protected fun handleException(defaultMsg: String, e: Exception) {
        e.printStackTrace()
        val errorMsg = "$defaultMsg：${e.message}"
        lifecycleScope.launch(Dispatchers.Main) {
            Toast.makeText(context, errorMsg, Toast.LENGTH_SHORT).show()
            val errorList = mutableListOf<CommonAdapter.InfoItem>()
            errorList.add(CommonAdapter.InfoItem(getErrorTip(), errorMsg))
            commonAdapter.submitList(errorList)
        }
    }

    // 通用空数据处理
    protected fun handleEmptyData(tip: String = getEmptyTip()) {
        lifecycleScope.launch(Dispatchers.Main) {
            val emptyList = mutableListOf<CommonAdapter.InfoItem>()
            emptyList.add(CommonAdapter.InfoItem("提示", tip))
            commonAdapter.submitList(emptyList)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}