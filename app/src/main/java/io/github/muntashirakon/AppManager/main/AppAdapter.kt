package io.github.muntashirakon.AppManager.main

import android.content.Context
import android.text.Spannable
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.view.updateLayoutParams
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView
import com.google.android.material.color.MaterialColors
import io.github.muntashirakon.AppManager.R
import io.github.muntashirakon.util.UiUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class AppAdapter(
    val context: Context
) : ListAdapter<AppInfo, AppAdapter.ViewHolder>(Diff()) {

    private val iconScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var searchQuery = ""

    // 🔥 ViewHolder 不再持有 binding，直接持有控件
    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        var iconJob: Job? = null

        // 手动声明所有控件
        val appIcon: ImageView = itemView.findViewById(R.id.appIcon)
        val appName: TextView = itemView.findViewById(R.id.appName)
        val packageName: TextView = itemView.findViewById(R.id.packageName)
        val versionInfo: TextView = itemView.findViewById(R.id.versionInfo)
        val systemTag: TextView = itemView.findViewById(R.id.systemTag)
//        val ivMenu: ImageView = itemView.findViewById(R.id.ivMenu)
        val appListCardView: MaterialCardView = itemView.findViewById(R.id.appListCardView)
        init {
            // 🔥 只在创建时设置一次边距，性能更好
            val layoutParams = appListCardView.layoutParams as ViewGroup.MarginLayoutParams
            layoutParams.marginStart = UiUtils.dpToPx(itemView.context, 12)
            layoutParams.marginEnd = UiUtils.dpToPx(itemView.context, 12)
            layoutParams.topMargin = UiUtils.dpToPx(itemView.context, 4)
            layoutParams.bottomMargin = UiUtils.dpToPx(itemView.context, 4)
            appListCardView.layoutParams = layoutParams
        }
    }

    class Diff : DiffUtil.ItemCallback<AppInfo>() {
        override fun areItemsTheSame(oldItem: AppInfo, newItem: AppInfo): Boolean {
            return oldItem.packageName == newItem.packageName
        }

        override fun areContentsTheSame(oldItem: AppInfo, newItem: AppInfo): Boolean {
            return oldItem == newItem
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        // 加载布局，不使用 binding
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_app_list, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val app = getItem(position)

        holder.iconJob?.cancel()
        holder.itemView.setOnClickListener {
            onItemClick?.invoke(app)
        }
        holder.itemView.setOnLongClickListener {
            onItemLongClick?.invoke(app)
            true
        }
//        holder.ivMenu.setOnClickListener {
//            onMenuClick?.invoke(app)
//        }
        holder.appIcon.setImageResource(android.R.drawable.sym_def_app_icon)
        holder.iconJob = iconScope.launch {
            val icon = try {
                context.packageManager.getApplicationIcon(app.packageName)
            } catch (e: Exception) {
                AppCompatResources.getDrawable(context, android.R.drawable.sym_def_app_icon)
            }

            icon?.let {
                launch(Dispatchers.Main) {
                    if (holder.bindingAdapterPosition == RecyclerView.NO_POSITION) return@launch
                    val currentApp = getItem(holder.bindingAdapterPosition)
                    if (currentApp.packageName == app.packageName) {
                        holder.appIcon.setImageDrawable(it)
                    }
                }
            }
        }
        holder.appName.text = highlightText(app.appName, searchQuery)
        holder.packageName.text = highlightText(app.packageName, searchQuery)
        holder.versionInfo.text =
            context.getString(R.string.version_name_with_code, app.versionName, app.versionCode)
        holder.systemTag.visibility = if (app.isSystem) View.VISIBLE else View.GONE
    }

    private fun highlightText(text: String, query: String): CharSequence {
        if (query.isEmpty()) return text
        val spannable = SpannableString(text)
        val lowerText = text.lowercase()
        val lowerQuery = query.lowercase()
        var start = 0

        val colorPrimary = MaterialColors.getColor(
            context,
            androidx.appcompat.R.attr.colorPrimary,
            0xFF6200EE.toInt()
        )

        while (true) {
            val index = lowerText.indexOf(lowerQuery, start)
            if (index == -1) break
            spannable.setSpan(
                ForegroundColorSpan(colorPrimary),
                index, index + query.length,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            start = index + query.length
        }
        return spannable
    }

    fun setSearchQuery(query: String) {
        if (searchQuery == query) return
        searchQuery = query
        notifyItemRangeChanged(0, itemCount)
    }

    var onItemClick: ((AppInfo) -> Unit)? = null
    var onItemLongClick: ((AppInfo) -> Unit)? = null
    var onMenuClick: ((AppInfo) -> Unit)? = null

    override fun onDetachedFromRecyclerView(recyclerView: RecyclerView) {
        super.onDetachedFromRecyclerView(recyclerView)
        iconScope.cancel()
    }

    // dp 转 px（如果项目里有工具类可以替换成你自己的）
    private fun dpToPx(dp: Int): Int {
        val density = context.resources.displayMetrics.density
        return (dp * density).toInt()
    }
}