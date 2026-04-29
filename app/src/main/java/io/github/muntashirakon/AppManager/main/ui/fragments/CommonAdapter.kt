package io.github.muntashirakon.AppManager.main.ui.fragments

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.updateLayoutParams
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView
import com.google.android.material.color.MaterialColors
import io.github.muntashirakon.AppManager.R
import io.github.muntashirakon.AppManager.dpToPx
import io.github.muntashirakon.util.UiUtils

class CommonAdapter :
    ListAdapter<CommonAdapter.InfoItem, CommonAdapter.InfoViewHolder>(DiffCallback()) {

    // 列表点击事件
    private var onItemClickListener: ((InfoItem) -> Unit)? = null
    private var onItemLongClickListener: ((InfoItem) -> Boolean)? = null

    fun setOnItemClickListener(listener: (InfoItem) -> Unit) {
        onItemClickListener = listener
    }

    fun setOnItemLongClickListener(listener: (InfoItem) -> Boolean) {
        onItemLongClickListener = listener
    }

    class DiffCallback : DiffUtil.ItemCallback<InfoItem>() {
        override fun areItemsTheSame(oldItem: InfoItem, newItem: InfoItem): Boolean {
            return oldItem.title == newItem.title
        }

        override fun areContentsTheSame(oldItem: InfoItem, newItem: InfoItem): Boolean {
            return oldItem == newItem
        }
    }

    class InfoViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        val tvDesc: TextView = itemView.findViewById(R.id.tvDesc)
        val infoCardView: MaterialCardView = itemView.findViewById(R.id.infoCardView)

        init {
            val layoutParams = infoCardView.layoutParams as ViewGroup.MarginLayoutParams
            val context = itemView.context
            layoutParams.marginStart = UiUtils.dpToPx(context, 12)
            layoutParams.marginEnd = UiUtils.dpToPx(context, 12)
            layoutParams.topMargin = UiUtils.dpToPx(context, 4)
            layoutParams.bottomMargin = UiUtils.dpToPx(context, 4)
            infoCardView.layoutParams = layoutParams
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): InfoViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_info, parent, false)
        return InfoViewHolder(view)
    }

    override fun onBindViewHolder(holder: InfoViewHolder, position: Int) {
        val item = getItem(position)

        holder.tvTitle.text = item.title
        holder.tvDesc.text = item.desc
        val defaultColor = MaterialColors.getColor(
            holder.itemView,
            com.google.android.material.R.attr.colorOnSurfaceVariant
        )
        holder.tvTitle.setTextColor(item.valueColor ?: defaultColor)
        // 🔥 这里已经不需要再设置 margin 了！移到 ViewHolder.init 里了
        holder.itemView.setOnClickListener {
            onItemClickListener?.invoke(item)
        }
        holder.itemView.setOnLongClickListener {
            onItemLongClickListener?.invoke(item) == true
        }
    }

    data class InfoItem(
        val title: String,
        val desc: String,
        val valueColor: Int? = null
    )
}