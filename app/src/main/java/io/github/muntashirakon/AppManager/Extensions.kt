package io.github.muntashirakon.AppManager


import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.text.SpannableStringBuilder
import android.view.View
import android.widget.Toast
import androidx.annotation.MainThread
import androidx.annotation.NonNull
import androidx.annotation.WorkerThread
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.view.ContextThemeWrapper
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.children
import com.google.android.material.appbar.AppBarLayout
import com.google.android.material.appbar.CollapsingToolbarLayout
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import io.github.muntashirakon.AppManager.MyApplication.Companion.context
import io.github.muntashirakon.AppManager.utils.ThreadUtils
import io.github.muntashirakon.AppManager.utils.appearance.ColorCodes
import io.github.muntashirakon.dialog.SearchableMultiChoiceDialogBuilder
import java.lang.ref.WeakReference
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.log10
import kotlin.math.pow

var sToastRef: WeakReference<Toast>? = null

fun toast(msg: CharSequence) {
    Handler(Looper.getMainLooper()).post {
        sToastRef?.get()?.cancel()
        val toast = Toast.makeText(context, msg, Toast.LENGTH_SHORT)
        toast.show()
        sToastRef = WeakReference(toast)
    }
}

fun View.enableEdgeToEdgePaddingListener(
    ime: Boolean = false,
    top: Boolean = false,
    extra: ((Insets) -> Unit)? = null
) {
    if (fitsSystemWindows) throw IllegalArgumentException("must have fitsSystemWindows disabled")

    if (this is AppBarLayout) {
        if (ime) throw IllegalArgumentException("AppBarLayout must have ime flag disabled")
        val collapsingToolbarLayout =
            children.find { it is CollapsingToolbarLayout } as CollapsingToolbarLayout?
        collapsingToolbarLayout?.let {
            ViewCompat.setOnApplyWindowInsetsListener(it) { _, insets -> insets }
        }

        val expandedTitleMarginStart = collapsingToolbarLayout?.expandedTitleMarginStart
        val expandedTitleMarginEnd = collapsingToolbarLayout?.expandedTitleMarginEnd

        ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
            val systemInsets = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )

            (v as AppBarLayout).children.forEach { child ->
                if (child is CollapsingToolbarLayout) {
                    val start =
                        expandedTitleMarginStart!! + if (child.layoutDirection == View.LAYOUT_DIRECTION_LTR) {
                            systemInsets.left
                        } else {
                            systemInsets.right
                        }
                    val end =
                        expandedTitleMarginEnd!! + if (child.layoutDirection == View.LAYOUT_DIRECTION_RTL) {
                            systemInsets.left
                        } else {
                            systemInsets.right
                        }
                    child.expandedTitleMarginStart = start
                    child.expandedTitleMarginEnd = end
                }
                child.setPadding(systemInsets.left, 0, systemInsets.right, 0)
            }
            v.setPadding(0, systemInsets.top, 0, 0)

            extra?.invoke(systemInsets)
            return@setOnApplyWindowInsetsListener WindowInsetsCompat.Builder(insets)
                .setInsets(
                    WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout(),
                    Insets.of(systemInsets.left, 0, systemInsets.right, systemInsets.bottom)
                )
                .setInsetsIgnoringVisibility(
                    WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout(),
                    Insets.of(systemInsets.left, 0, systemInsets.right, systemInsets.bottom)
                )
                .build()
        }
    } else {
        val originalLeft = paddingLeft
        val originalTop = paddingTop
        val originalRight = paddingRight
        val originalBottom = paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
            val mask = WindowInsetsCompat.Type.systemBars() or
                    WindowInsetsCompat.Type.displayCutout() or
                    if (ime) WindowInsetsCompat.Type.ime() else 0

            val i = insets.getInsets(mask)

            view.setPadding(
                originalLeft + i.left,
                if (top) originalTop + i.top else originalTop, // 顶部由参数控制，默认关闭
                originalRight + i.right,
                originalBottom + i.bottom
            )

            extra?.invoke(i)
            return@setOnApplyWindowInsetsListener WindowInsetsCompat.Builder(insets)
                .setInsets(mask, Insets.NONE)
                .setInsetsIgnoringVisibility(mask, Insets.NONE)
                .build()
        }
    }
}

/**
 * 将字节数转换为更友好的格式（如 KB MB GB TB PB）
 */

// 补充formatFileSize实现（若未实现）
@SuppressLint("DefaultLocale")
fun formatFileSize(size: Long): String {
    if (size <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    val digitGroups = (log10(size.toDouble()) / log10(1024.0)).toInt()
    return String.format(
        "%.2f %s",
        size / 1024.0.pow(digitGroups.toDouble()),
        units[digitGroups]
    )
}

fun dpToPx(dp: Int): Int {
    val density = context.resources.displayMetrics.density
    return (dp * density).toInt()
}

/**
 * 通用 Material Design 单选/多选/提示/自定义View 弹窗工具函数
 *
 * 支持：
 * - 纯文本提示弹窗
 * - 单选列表弹窗（选中 → 点确认才回调，取消不生效）
 * - 多选列表弹窗（勾选 → 点确认才回调，返回选中集合，取消不生效）
 * - 自定义 View 弹窗
 * - 正/负/中立三个按钮
 * - 标题/消息/按钮均支持直接传入字符串 或 字符串资源ID
 * - 中立按钮默认点击不关闭弹窗
 *
 * @param context 上下文，必须是有效的 AppCompatActivity，否则直接返回不显示
 * @param title 弹窗标题，支持 CharSequence（直接字符串）或资源ID（R.string.xxx）
 * @param message 弹窗提示文本，与 items / multiItems / customView 四选一
 * @param items 单选列表数据，与 message / multiItems / customView 四选一
 * @param checkedItem 单选列表默认选中项，默认 -1 表示不选中
 * @param multiItems 多选列表数据，与 message / items / customView 四选一
 * @param checkedItems 多选列表默认选中项，传入 index 集合，默认空
 * @param customView 自定义View，与 message / items / multiItems 四选一
 * @param positiveTextId 确认按钮文字（支持字符串/资源ID）
 * @param negativeTextId 取消按钮文字（支持字符串/资源ID）
 * @param neutralTextId 中立按钮文字（支持字符串/资源ID），点击默认不关闭弹窗
 * @param isCancelable 点击空白或返回键是否可关闭弹窗，默认 true
 * @param onItemSelected 单选列表选中结果回调，【仅在点击确认按钮后触发】
 * @param onMultiItemSelected 多选列表选中结果回调，【仅在点击确认按钮后触发】
 * @param onPositiveClick 确认按钮点击回调
 * @param onNegativeClick 取消按钮点击回调
 * @param onNeutralClick 中立按钮点击回调，点击后弹窗不会关闭
 */
fun showDialogs(
    context: Context,
    title: CharSequence? = null,
    message: CharSequence? = null,
    items: Array<String>? = null,
    checkedItem: Int = -1,
    multiItems: Array<String>? = null,
    checkedItems: Set<Int> = emptySet(),
    customView: View? = null,
    positiveTextId: CharSequence? = null,
    negativeTextId: CharSequence? = null,
    neutralTextId: CharSequence? = null,
    isCancelable: Boolean = true,
    onItemSelected: (which: Int) -> Unit = {},
    onMultiItemSelected: (selectedList: List<Int>) -> Unit = {},
    onPositiveClick: () -> Unit = {},
    onNegativeClick: () -> Unit = {},
    onNeutralClick: () -> Unit = {}
) {
    val realContext = when (context) {
        is ContextThemeWrapper -> context.baseContext
        else -> context
    }

    if (realContext !is AppCompatActivity || realContext.isFinishing || realContext.isDestroyed) {
        return
    }

    var finalSelectedPosition = checkedItem
    val multiCheckedStates = mutableMapOf<Int, Boolean>()

    // 初始化多选默认选中
    multiItems?.forEachIndexed { index, _ ->
        multiCheckedStates[index] = checkedItems.contains(index)
    }

    val builder = MaterialAlertDialogBuilder(realContext)
        .setCancelable(isCancelable)

    title?.let { builder.setTitle(it) }

    when {
        customView != null -> {
            builder.setView(customView)
        }

        message != null -> {
            builder.setMessage(message)
        }

        items != null -> {
            // 单选
            builder.setSingleChoiceItems(items, checkedItem) { _, which ->
                finalSelectedPosition = which
            }
        }

        multiItems != null -> {
            builder.setMultiChoiceItems(
                multiItems,
                checkedItems.toBooleanArray(multiItems.size)
            ) { _, which, isChecked ->
                multiCheckedStates[which] = isChecked
            }
        }
    }

    positiveTextId?.let {
        builder.setPositiveButton(it) { _, _ ->
            if (items != null && finalSelectedPosition != -1) {
                onItemSelected(finalSelectedPosition)
            }
            if (multiItems != null) {
                val selectedList = multiCheckedStates.filterValues { it }.keys.toList()
                onMultiItemSelected(selectedList)
            }
            onPositiveClick()
        }
    }

    negativeTextId?.let {
        builder.setNegativeButton(it) { _, _ ->
            onNegativeClick()
        }
    }

    neutralTextId?.let {
        builder.setNeutralButton(it, null)
    }

    val dialog = builder.create()

    neutralTextId?.let { textId ->
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).apply {
                this.text = textId
                setOnClickListener {
                    onNeutralClick()
                }
            }
        }
    }

    dialog.show()
}

private fun Set<Int>.toBooleanArray(size: Int): BooleanArray {
    return BooleanArray(size) { index -> this.contains(index) }
}

fun formatTime(time: Long): String {
    val sdf = SimpleDateFormat("yyyy年MM月dd日 HH时mm分ss秒 EEEE a zzzz", Locale.getDefault())
    return sdf.format(Date(time))
}

//@MainThread
//private fun setupTagCloud(@NonNull tagCloud: AppInfoViewModel.TagCloud) {
//    if (mTagCloudFuture != null) mTagCloudFuture?.cancel(true)
//    mTagCloudFuture = ThreadUtils.postOnBackgroundThread {
//        val tagItems = getTagCloudItems(tagCloud)
//        ThreadUtils.postOnMainThread {
//            if (isDetached()) return@postOnMainThread
//            mLoadedItemCount++
//            if (mLoadedItemCount >= 4) {
//                showProgressIndicator(false)
//            }
//            mTagCloud.removeAllViews()
//            for (tagItem in tagItems) {
//                if (isDetached()) return@postOnMainThread
//                mTagCloud.addView(tagItem.toChip(mTagCloud.context, mTagCloud))
//            }
//        }
//    }
//}

//@WorkerThread
//@NonNull
//private fun getTagCloudItems(@NonNull tagCloud: AppInfoViewModel.TagCloud): List<TagItem> {
//    Objects.requireNonNull(mMainModel)
//    val context: Context = mTagCloud.context
//    val tagItems: MutableList<TagItem> = LinkedList()
//
//    // Add tracker chip
//    if (tagCloud.trackerComponents.isNotEmpty()) {
//        val trackerComponentNames = arrayOfNulls<CharSequence>(tagCloud.trackerComponents.size)
//        val blockedColor = ColorCodes.getComponentTrackerBlockedIndicatorColor(context)
//        for (i in tagCloud.trackerComponents.indices) {
//            val rule = tagCloud.trackerComponents[i]
//            trackerComponentNames[i] =
//                if (rule.isBlocked()) getColoredText(rule.name, blockedColor) else rule.name
//        }
//        val trackerTag = TagItem()
//        tagItems.add(trackerTag)
//        trackerTag.setText(
//            resources.getQuantityString(
//                R.plurals.no_of_trackers,
//                tagCloud.trackerComponents.size,
//                tagCloud.trackerComponents.size
//            )
//        )
//            .setColor(
//                if (tagCloud.areAllTrackersBlocked)
//                    ColorCodes.getComponentTrackerBlockedIndicatorColor(context)
//                else
//                    ColorCodes.getComponentTrackerIndicatorColor(context)
//            )
//            .setOnClickListener { v: View ->
//                if (!mIsExternalApk && SelfPermissions.canModifyAppComponentStates(
//                        mUserId,
//                        mPackageName,
//                        mMainModel.isTestOnlyApp
//                    )
//                ) {
//                    SearchableMultiChoiceDialogBuilder(
//                        v.context,
//                        tagCloud.trackerComponents,
//                        trackerComponentNames
//                    )
//                        .setTitle(R.string.trackers)
//                        .addSelections(tagCloud.trackerComponents)
//                        .setNegativeButton(R.string.cancel, null)
//                        .setPositiveButton(R.string.block) { dialog, which, selectedItems ->
//                            showProgressIndicator(true)
//                            ThreadUtils.postOnBackgroundThread {
//                                mMainModel.addRules(selectedItems, true)
//                                ThreadUtils.postOnMainThread {
//                                    if (!isDetached()) {
//                                        showProgressIndicator(false)
//                                    }
//                                    displayShortToast(R.string.done)
//                                }
//                            }
//                        }
//                        .setNeutralButton(R.string.unblock) { dialog, which, selectedItems ->
//                            showProgressIndicator(true)
//                            ThreadUtils.postOnBackgroundThread {
//                                mMainModel.removeRules(selectedItems, true)
//                                ThreadUtils.postOnMainThread {
//                                    if (!isDetached()) {
//                                        showProgressIndicator(false)
//                                    }
//                                    displayShortToast(R.string.done)
//                                }
//                            }
//                        }
//                        .show()
//                } else {
//                    SearchableItemsDialogBuilder(v.context, trackerComponentNames)
//                        .setTitle(R.string.trackers)
//                        .setNegativeButton(R.string.close, null)
//                        .show()
//                }
//            }
//    }
//    if (tagCloud.isSystemApp) {
//        tagItems.add(
//            TagItem()
//                .setTextRes(if (tagCloud.isSystemlessPath) R.string.systemless_app else R.string.system_app)
//        )
//        if (tagCloud.isUpdatedSystemApp) {
//            tagItems.add(TagItem().setTextRes(R.string.updated_app))
//        }
//    } else if (!mIsExternalApk) {
//        tagItems.add(TagItem().setTextRes(R.string.user_app))
//    }
//    if (tagCloud.splitCount > 0) {
//        val splitTag = TagItem()
//        tagItems.add(splitTag)
//        splitTag.setText(
//            resources.getQuantityString(
//                R.plurals.no_of_splits,
//                tagCloud.splitCount,
//                tagCloud.splitCount
//            )
//        )
//            .setOnClickListener { v: View ->
//                val apkFile: ApkFile = mMainModel.apkFile ?: return@setOnClickListener
//                // Display a list of apks
//                val apkEntries: List<ApkFile.Entry> = apkFile.entries
//                val entryNames = arrayOfNulls<CharSequence>(tagCloud.splitCount)
//                for (i in 0 until tagCloud.splitCount) {
//                    entryNames[i] = apkEntries[i + 1].toLocalizedString(v.context)
//                }
//                SearchableItemsDialogBuilder(v.context, entryNames)
//                    .setTitle(R.string.splits)
//                    .setNegativeButton(R.string.close, null)
//                    .show()
//            }
//    }
//    if (tagCloud.isDebuggable) {
//        tagItems.add(TagItem().setTextRes(R.string.debuggable))
//    }
//    if (tagCloud.isTestOnly) {
//        tagItems.add(TagItem().setTextRes(R.string.test_only))
//    }
//    if (!tagCloud.hasCode) {
//        tagItems.add(TagItem().setTextRes(R.string.no_code))
//    }
//    if (tagCloud.isOverlay) {
//        val overlayTag = TagItem()
//        tagItems.add(overlayTag)
//        overlayTag.setTextRes(R.string.title_overlay)
//            .setOnClickListener { v: View ->
//                val ctx = v.context
//                val target: String =
//                    PackageInfoCompat2.getOverlayTarget(mPackageInfo) ?: return@setOnClickListener
//                val targetName: String? = PackageInfoCompat2.getTargetOverlayableName(mPackageInfo)
//                val category: String? = PackageInfoCompat2.getOverlayCategory(mPackageInfo)
//                val priority: Int = PackageInfoCompat2.getOverlayPriority(mPackageInfo)
//                val isStatic: Boolean = PackageInfoCompat2.isStaticOverlayPackage(mPackageInfo)
//                val spannable = SpannableStringBuilder()
//                if (targetName != null) {
//                    spannable.append(getStyledKeyValue(ctx, R.string.overlay_target, targetName))
//                        .append("\n")
//                        .append(getSmallerText(target))
//                } else {
//                    spannable.append(getStyledKeyValue(ctx, R.string.overlay_target, target))
//                }
//                if (category != null) {
//                    spannable.append("\n")
//                        .append(
//                            getSmallerText(
//                                getStyledKeyValue(
//                                    ctx,
//                                    R.string.overlay_category,
//                                    category
//                                )
//                            )
//                        )
//                }
//                if (!isStatic) {
//                    spannable.append("\n")
//                        .append(
//                            getSmallerText(
//                                getStyledKeyValue(
//                                    ctx,
//                                    R.string.priority,
//                                    priority.toString()
//                                )
//                            )
//                        )
//                } // else static overlays have the highest priority
//                MaterialAlertDialogBuilder(ctx)
//                    .setTitle(R.string.title_overlay)
//                    .setMessage(spannable)
//                    .setNeutralButton(R.string.app_info) { dialog, which ->
//                        val appDetailsIntent: Intent =
//                            AppDetailsActivity.getIntent(ctx, target, mUserId)
//                        startActivity(appDetailsIntent)
//                    }
//                    .setNegativeButton(R.string.close, null)
//                    .show()
//            }
//    }
//    if (tagCloud.hasRequestedLargeHeap) {
//        tagItems.add(TagItem().setTextRes(R.string.requested_large_heap))
//    }
//    if (tagCloud.hostsToOpen != null) {
//        val openLinksTag = TagItem()
//        tagItems.add(openLinksTag)
//        openLinksTag.setTextRes(R.string.app_info_tag_open_links)
//            .setColor(
//                if (tagCloud.canOpenLinks)
//                    ColorCodes.getFailureColor(context)
//                else
//                    ColorCodes.getSuccessColor(context)
//            )
//            .setOnClickListener { v: View ->
//                val builder = SearchableItemsDialogBuilder(
//                    v.context,
//                    ArrayList(tagCloud.hostsToOpen.keys)
//                )
//                    .setTitle(R.string.title_domains_supported_by_the_app)
//                    .setNegativeButton(R.string.close, null)
//                if (SelfPermissions.checkSelfOrRemotePermission(ManifestCompat.permission.UPDATE_DOMAIN_VERIFICATION_USER_SELECTION)
//                ) {
//                    // Enable/disable directly from the app
//                    builder.setPositiveButton(
//                        if (tagCloud.canOpenLinks)
//                            R.string.disable
//                        else
//                            R.string.enable
//                    ) { dialog, which ->
//                        ThreadUtils.postOnBackgroundThread {
//                            try {
//                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
//                                    DomainVerificationManagerCompat.setDomainVerificationLinkHandlingAllowed(
//                                        mPackageName,
//                                        !tagCloud.canOpenLinks,
//                                        mUserId
//                                    )
//                                }
//                                mMainModel.tagsAlteredLiveData.postValue(true)
//                                ThreadUtils.postOnMainThread {
//                                    UIUtils.displayShortToast(R.string.done)
//                                }
//                            } catch (th: Throwable) {
//                                th.printStackTrace()
//                                ThreadUtils.postOnMainThread {
//                                    UIUtils.displayShortToast(R.string.failed)
//                                }
//                            }
//                        }
//                    }
//                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
//                    builder.setPositiveButton(R.string.app_settings) { dialog, which ->
//                        try {
//                            startActivity(
//                                IntentUtils.getSettings(
//                                    Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS,
//                                    mPackageName
//                                )
//                            )
//                        } catch (th: Throwable) {
//                            ExUtils.exceptionAsIgnored {
//                                startActivity(
//                                    IntentUtils.getAppDetailsSettings(
//                                        mPackageName
//                                    )
//                                )
//                            }
//                        }
//                    }
//                }
//                builder.show()
//            }
//    }
//    if (tagCloud.runningServices.isNotEmpty()) {
//        val runningTag = TagItem()
//        tagItems.add(runningTag)
//        runningTag.setTextRes(R.string.running)
//            .setColor(ColorCodes.getComponentRunningIndicatorColor(context))
//            .setOnClickListener { v: View ->
//                displayRunningServices(tagCloud.runningServices, v.context)
//            }
//    } else if (tagCloud.isRunning) {
//        val runningTag = TagItem()
//        tagItems.add(runningTag)
//        runningTag.setTextRes(R.string.running)
//            .setColor(ColorCodes.getComponentRunningIndicatorColor(context))
//    }
//    if (tagCloud.isForceStopped) {
//        tagItems.add(
//            TagItem()
//                .setTextRes(R.string.stopped)
//                .setColor(ColorCodes.getAppForceStoppedIndicatorColor(context))
//        )
//    }
//    if (!tagCloud.isAppEnabled) {
//        tagItems.add(
//            TagItem()
//                .setTextRes(R.string.disabled_app)
//                .setColor(ColorCodes.getAppDisabledIndicatorColor(context))
//        )
//    }
//    if (tagCloud.isAppSuspended) {
//        tagItems.add(
//            TagItem()
//                .setTextRes(R.string.suspended)
//                .setColor(ColorCodes.getAppSuspendedIndicatorColor(context))
//        )
//    }
//    if (tagCloud.isAppHidden) {
//        tagItems.add(
//            TagItem()
//                .setTextRes(R.string.hidden)
//                .setColor(ColorCodes.getAppHiddenIndicatorColor(context))
//        )
//    }
//    mMagiskHiddenProcesses = tagCloud.magiskHiddenProcesses
//    if (tagCloud.isMagiskHideEnabled) {
//        tagItems.add(
//            TagItem()
//                .setTextRes(R.string.magisk_hide_enabled)
//                .setOnClickListener { displayMagiskHideDialog() }
//        )
//    }
//    mMagiskDeniedProcesses = tagCloud.magiskDeniedProcesses
//    if (tagCloud.isMagiskDenyListEnabled) {
//        tagItems.add(
//            TagItem()
//                .setTextRes(R.string.magisk_denylist)
//                .setOnClickListener { displayMagiskDenyListDialog() }
//        )
//    }
//    if (tagCloud.canWriteAndExecute) {
//        val wxItem = TagItem()
//        tagItems.add(wxItem)
//        wxItem.setText("WX")
//            .setColor(ColorCodes.getAppWriteAndExecuteIndicatorColor(context))
//            .setOnClickListener { v: View ->
//                ScrollableDialogBuilder(v.context)
//                    .setTitle("WX")
//                    .setMessage(R.string.app_can_write_and_execute_in_same_place)
//                    .enableAnchors()
//                    .setNegativeButton(R.string.close, null)
//                    .show()
//            }
//    }
//    if (tagCloud.bloatwareRemovalType != 0) {
//        val bloatwareTag = TagItem()
//        tagItems.add(bloatwareTag)
//        bloatwareTag.setText("Bloatware")
//            .setColor(ColorCodes.getBloatwareIndicatorColor(context, tagCloud.bloatwareRemovalType))
//            .setOnClickListener { v: View ->
//                val dialog: BloatwareDetailsDialog =
//                    BloatwareDetailsDialog.getInstance(mPackageName)
//                dialog.show(childFragmentManager, BloatwareDetailsDialog.TAG)
//            }
//    }
//    if (tagCloud.hasKeyStoreItems) {
//        val keyStoreTag = TagItem()
//        tagItems.add(keyStoreTag)
//        keyStoreTag.setTextRes(R.string.keystore)
//            .setOnClickListener { view: View ->
//                SearchableItemsDialogBuilder(
//                    view.context,
//                    KeyStoreUtils.getKeyStoreFiles(mApplicationInfo.uid, mUserId)
//                )
//                    .setTitle(R.string.keystore)
//                    .setNegativeButton(R.string.close, null)
//                    .show()
//            }
//        if (tagCloud.hasMasterKeyInKeyStore) {
//            keyStoreTag.setColor(ColorCodes.getAppKeystoreIndicatorColor(context))
//        }
//    }
//    if (tagCloud.backups.isNotEmpty()) {
//        val backupTag = TagItem()
//        tagItems.add(backupTag)
//        backupTag.setTextRes(R.string.backup)
//            .setOnClickListener { v: View ->
//                val fragment: BackupRestoreDialogFragment = BackupRestoreDialogFragment.getInstance(
//                    listOf(UserPackagePair(mPackageName, mUserId)),
//                    BackupRestoreDialogFragment.MODE_RESTORE or BackupRestoreDialogFragment.MODE_DELETE
//                )
//                fragment.setOnActionBeginListener { showProgressIndicator(true) }
//                fragment.setOnActionCompleteListener { mode, failedPackages ->
//                    showProgressIndicator(false)
//                }
//                fragment.show(parentFragmentManager, BackupRestoreDialogFragment.TAG)
//            }
//    }
//    if (!tagCloud.isBatteryOptimized) {
//        val batteryOptTag = TagItem()
//        tagItems.add(batteryOptTag)
//        batteryOptTag.setTextRes(R.string.no_battery_optimization)
//            .setColor(ColorCodes.getAppNoBatteryOptimizationIndicatorColor(context))
//        if (SelfPermissions.checkSelfOrRemotePermission(ManifestCompat.permission.DEVICE_POWER)) {
//            batteryOptTag.setOnClickListener { v: View ->
//                MaterialAlertDialogBuilder(v.context)
//                    .setTitle(R.string.battery_optimization)
//                    .setMessage(R.string.enable_battery_optimization)
//                    .setNegativeButton(R.string.no, null)
//                    .setPositiveButton(R.string.yes) { dialog, which ->
//                        if (DeviceIdleManagerCompat.enableBatteryOptimization(mPackageName)) {
//                            UIUtils.displayShortToast(R.string.done)
//                            mMainModel.tagsAlteredLiveData.setValue(true)
//                        } else {
//                            UIUtils.displayShortToast(R.string.failed)
//                        }
//                    }
//                    .show()
//            }
//        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
//            batteryOptTag.setOnClickListener { v: View ->
//                ExUtils.exceptionAsIgnored {
//                    startActivity(IntentUtils.getBatteryOptSettings(mPackageName))
//                }
//            }
//        }
//    }
//    if (!tagCloud.sensorsEnabled) {
//        val sensorsTag = TagItem()
//        tagItems.add(sensorsTag)
//        sensorsTag.setTextRes(R.string.tag_sensors_disabled)
//    }
//    if (tagCloud.netPolicies > 0) {
//        val readablePolicies: Array<String> =
//            NetworkPolicyManagerCompat.getReadablePolicies(context, tagCloud.netPolicies)
//                .values.toTypedArray()
//        val netPolicyTag = TagItem()
//        tagItems.add(netPolicyTag)
//        netPolicyTag.setTextRes(R.string.has_net_policy)
//            .setOnClickListener { v: View ->
//                SearchableItemsDialogBuilder(v.context, readablePolicies)
//                    .setTitle(R.string.net_policy)
//                    .setNegativeButton(R.string.ok, null)
//                    .show()
//            }
//    }
//    if (tagCloud.ssaid != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//        val ssaidTag = TagItem()
//        tagItems.add(ssaidTag)
//        ssaidTag.setTextRes(R.string.ssaid)
//            .setColor(ColorCodes.getAppSsaidIndicatorColor(context))
//            .setOnClickListener { v: View ->
//                val changeSsaidDialog: ChangeSsaidDialog = ChangeSsaidDialog.getInstance(
//                    mPackageName,
//                    mApplicationInfo.uid,
//                    tagCloud.ssaid
//                )
//                changeSsaidDialog.setSsaidChangedInterface { newSsaid, isSuccessful ->
//                    displayLongToast(if (isSuccessful) R.string.restart_to_reflect_changes else R.string.failed_to_change_ssaid)
//                    if (isSuccessful) tagCloud.ssaid = newSsaid
//                }
//                changeSsaidDialog.show(childFragmentManager, ChangeSsaidDialog.TAG)
//            }
//    }
//    if (tagCloud.uriGrants != null) {
//        val safTag = TagItem()
//        tagItems.add(safTag)
//        safTag.setTextRes(R.string.saf)
//            .setOnClickListener { v: View ->
//                val uriGrants = arrayOfNulls<CharSequence>(tagCloud.uriGrants.size)
//                for (i in tagCloud.uriGrants.indices) {
//                    uriGrants[i] = GrantUriUtils.toLocalisedString(
//                        v.context,
//                        tagCloud.uriGrants[i].uri
//                    )
//                }
//                SearchableItemsDialogBuilder(v.context, uriGrants)
//                    .setTitle(R.string.saf)
//                    .setTextSelectable(true)
//                    .setListBackgroundColorOdd(ColorCodes.getListItemColor0(mActivity))
//                    .setListBackgroundColorEven(ColorCodes.getListItemColor1(mActivity))
//                    .setNegativeButton(R.string.close, null)
//                    .show()
//            }
//    }
//    if (tagCloud.usesPlayAppSigning) {
//        val playAppSigningTag = TagItem()
//        tagItems.add(playAppSigningTag)
//        playAppSigningTag.setTextRes(R.string.uses_play_app_signing)
//            .setColor(ColorCodes.getAppPlayAppSigningIndicatorColor(context))
//            .setOnClickListener { v: View ->
//                ScrollableDialogBuilder(mActivity)
//                    .setTitle(R.string.uses_play_app_signing)
//                    .setMessage(R.string.uses_play_app_signing_description)
//                    .setNegativeButton(R.string.close, null)
//                    .show()
//            }
//    }
//    if (tagCloud.xposedModuleInfo != null) {
//        val xposedItem = TagItem()
//        tagItems.add(xposedItem)
//        xposedItem.setText("Xposed")
//            .setOnClickListener { v: View ->
//                ScrollableDialogBuilder(v.context)
//                    .setTitle(R.string.xposed_module_info)
//                    .setMessage(tagCloud.xposedModuleInfo.toLocalizedString(v.context))
//                    .setNegativeButton(R.string.close, null)
//                    .show()
//            }
//    }
//    if (tagCloud.staticSharedLibraryNames != null) {
//        val staticSharedLibraryTag = TagItem()
//        tagItems.add(staticSharedLibraryTag)
//        staticSharedLibraryTag.setTextRes(R.string.static_shared_library)
//            .setOnClickListener { v: View ->
//                SearchableMultiChoiceDialogBuilder(
//                    v.context,
//                    tagCloud.staticSharedLibraryNames,
//                    tagCloud.staticSharedLibraryNames
//                )
//                    .setTitle(R.string.shared_libs)
//                    .setPositiveButton(R.string.close, null)
//                    .setNeutralButton(R.string.uninstall) { dialog, which, selectedItems ->
//                        val userId = mUserId
//                        val isSystemApp: Boolean =
//                            ApplicationInfoCompat.isSystemApp(mApplicationInfo)
//                        ScrollableDialogBuilder(
//                            mActivity,
//                            if (isSystemApp)
//                                R.string.uninstall_system_app_message
//                            else
//                                R.string.uninstall_app_message
//                        )
//                            .setTitle(mAppLabel)
//                            .setPositiveButton(R.string.uninstall) { dialog1, which1, keepData ->
//                                if (selectedItems.size == 1) {
//                                    ThreadUtils.postOnBackgroundThread {
//                                        val installer: PackageInstallerCompat =
//                                            PackageInstallerCompat.newInstance()
//                                        installer.appLabel = mAppLabel
//                                        val uninstalled =
//                                            installer.uninstall(selectedItems[0], userId, false)
//                                        ThreadUtils.postOnMainThread {
//                                            if (uninstalled) {
//                                                displayLongToast(
//                                                    R.string.uninstalled_successfully,
//                                                    mAppLabel
//                                                )
//                                                mActivity.finish()
//                                            } else {
//                                                displayLongToast(
//                                                    R.string.failed_to_uninstall,
//                                                    mAppLabel
//                                                )
//                                            }
//                                        }
//                                    }
//                                } else {
//                                    val userIds = ArrayList<Int>(selectedItems.size)
//                                    for (i in selectedItems.indices) {
//                                        userIds.add(userId)
//                                    }
//                                    val item: BatchQueueItem = BatchQueueItem.getBatchOpQueue(
//                                        BatchOpsManager.OP_UNINSTALL,
//                                        selectedItems,
//                                        userIds,
//                                        null
//                                    )
//                                    val intent: Intent =
//                                        BatchOpsService.getServiceIntent(mActivity, item)
//                                    ContextCompat.startForegroundService(mActivity, intent)
//                                }
//                            }
//                            .setNegativeButton(R.string.cancel) { dialog1, which1, keepData ->
//                                dialog?.cancel()
//                            }
//                            .show()
//                    }
//                    .show()
//            }
//    }
//    return tagItems
//}