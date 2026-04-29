package io.github.muntashirakon.AppManager.main.ui

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter

class ViewPager2Adapter(
    activity: FragmentActivity,
    private val pages: List<AppInfoPages.PageConfig>,
    private val packageName: String
) : FragmentStateAdapter(activity) {

    override fun getItemCount(): Int = pages.size

    override fun createFragment(position: Int): Fragment {
        return pages[position].createFragment(packageName)
    }
}