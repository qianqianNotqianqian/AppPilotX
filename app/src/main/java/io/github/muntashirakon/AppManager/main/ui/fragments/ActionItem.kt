package io.github.muntashirakon.AppManager.main.ui.fragments

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import com.google.android.material.button.MaterialButton
import com.google.android.material.color.MaterialColors
import io.github.muntashirakon.AppManager.R

class ActionItem(
    private val titleRes: Int,
    private val iconRes: Int,
    private val onClick: (() -> Unit)? = null
) {
    fun toActionButton(context: Context, parent: ViewGroup): MaterialButton {
        val button = LayoutInflater.from(context)
            .inflate(R.layout.item_app_info_action, parent, false) as MaterialButton

        button.setText(titleRes)
        button.setIconResource(iconRes)
        val backgroundColor = MaterialColors.getColor(
            button,
            com.google.android.material.R.attr.colorSurfaceContainerHighest
        )
        button.setBackgroundColor(backgroundColor)
        onClick?.let { button.setOnClickListener { it() } }
        return button
    }
}