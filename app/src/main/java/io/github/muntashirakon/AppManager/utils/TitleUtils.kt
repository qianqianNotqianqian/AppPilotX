package io.github.muntashirakon.AppManager.utils

import android.content.Context
import android.text.Spannable
import android.text.SpannableStringBuilder
import androidx.core.text.toSpannable

object TitleUtils {

    fun setTitle(context: Context): Spannable {
        val appName = context.applicationInfo.loadLabel(context.packageManager).toString()
        val spannableStringBuilder = SpannableStringBuilder(appName)
//        val spannableStringBuilder = SpannableStringBuilder(context.getString(R.string.app_name))

        when {
            MyDateUtil.isChristmas() -> {
                spannableStringBuilder.append("\uD83C\uDF84")
            }

            MyDateUtil.isChineseNewYearEve() -> {
                spannableStringBuilder.append("\uD83C\uDFEE")
            }

            MyDateUtil.isChineseNewYear() -> {
                spannableStringBuilder.append(MyDateUtil.getChineseZodiac())
            }
        }

        return spannableStringBuilder.toSpannable()
    }
}