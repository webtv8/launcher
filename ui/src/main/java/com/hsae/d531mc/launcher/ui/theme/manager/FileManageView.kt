package com.hsae.d531mc.launcher.ui.theme.manager

import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.support.v4.content.FileProvider
import android.text.TextUtils
import android.text.format.Formatter
import android.util.LruCache
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.AbsListView
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.R
import com.hsae.d531mc.launcher.ui.theme.manager.FileManageStore.Failure
import com.hsae.d531mc.launcher.ui.theme.view.CardView
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.Future

/** 车机管家-文件管理页；仅访问 U 盘根目录及其真实子目录，页面本身无 padding。 */
class FileManageView(context: Context) : FrameLayout(context) {
    private val store = FileManageStore(mountTable = File("/proc/mounts"))
    private val mainHandler = Handler(Looper.getMainLooper())
    private val fileWorker = Executors.newSingleThreadExecutor()
    private val iconWorker = Executors.newSingleThreadExecutor()
    private val iconCache = LruCache<String, Drawable>(48)
    private val failedIcons = mutableSetOf<String>()
    private val iconTasks = mutableMapOf<String, Future<*>>()
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA)
    private var currentDirectory = store.rootDirectory
    private var generation = 0
    private var released = false
    private var working = false
    private var scanTask: Future<*>? = null
    private var activeDialog: Dialog? = null
    private val adapter = FileAdapter()
    private val pathView = createText(currentDirectory.path, DETAIL_TEXT_SIZE).apply {
        minimumHeight = PATH_HEIGHT
        gravity = Gravity.CENTER_VERTICAL
        setSingleLine(true)
        ellipsize = TextUtils.TruncateAt.START
        setTextColor(Color.parseColor(SECONDARY_TEXT_COLOR))
        contentDescription = resources.getString(R.string.manager_file_refresh)
        setOnClickListener { refreshFiles() }
    }
    private val listView = ListView(context).apply {
        setPadding(0, 0, 0, 0)
        divider = ColorDrawable(Color.parseColor(DIVIDER_COLOR))
        dividerHeight = 1
        cacheColorHint = Color.TRANSPARENT
        selector = ColorDrawable(Color.parseColor(DIVIDER_COLOR))
        adapter = this@FileManageView.adapter
        setOnItemClickListener { _, _, position, _ ->
            if (!working) {
                val row = this@FileManageView.adapter.getItem(position)
                when {
                    row.parent != null -> loadDirectory(row.parent, resetScroll = true)
                    row.entry?.isDirectory == true -> loadDirectory(row.entry.file, resetScroll = true)
                    row.entry?.isApk == true -> showInstallConfirmation(row.entry)
                    row.message != 0 -> refreshFiles()
                }
            }
        }
        setOnItemLongClickListener { _, _, position, _ ->
            val entry = this@FileManageView.adapter.getItem(position).entry
            if (!working && entry != null) {
                showActions(entry)
                true
            } else false
        }
    }

    init {
        setPadding(0, 0, 0, 0)
        addView(CardView(context).apply {
            setContentFillParent(true)
            addView(pathView, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
            addView(listView, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
        }, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        adapter.rows = listOf(Row(message = R.string.manager_file_loading))
    }

    /** 宿主选中页面或从系统安装界面返回时重新扫描，也用于点击路径栏重试。 */
    fun refreshFiles() {
        if (!released && !working) loadDirectory(currentDirectory)
    }

    private fun loadDirectory(directory: File, resetScroll: Boolean = false, dismissDialog: Boolean = true) {
        if (released || working) return
        if (dismissDialog) activeDialog?.dismiss()
        val request = ++generation
        scanTask?.cancel(true)
        cancelIconTasks()
        val position = if (resetScroll) 0 else listView.firstVisiblePosition
        val top = if (resetScroll) 0 else listView.getChildAt(0)?.top ?: 0
        adapter.rows = listOf(Row(message = R.string.manager_file_loading))
        adapter.notifyDataSetChanged()
        scanTask = fileWorker.submit {
            val result = scan(directory)
            mainHandler.post {
                if (released || request != generation) return@post
                currentDirectory = result.directory
                pathView.text = currentDirectory.path
                val rows = mutableListOf<Row>()
                if (currentDirectory != store.rootDirectory) {
                    rows.add(Row(parent = currentDirectory.parentFile))
                }
                if (result.failure != null) {
                    rows.add(Row(message = failureMessage(result.failure)))
                } else if (result.entries.isEmpty()) {
                    rows.add(Row(message = R.string.manager_file_empty))
                } else {
                    rows.addAll(result.entries.map { Row(entry = it) })
                }
                adapter.rows = rows
                adapter.notifyDataSetChanged()
                listView.setSelectionFromTop(if (result.returnedRoot) 0 else position, top)
                if (result.returnedRoot) toast(R.string.manager_file_return_root)
            }
        }
    }

    private fun scan(directory: File): ScanResult {
        try {
            return ScanResult(directory, store.list(directory))
        } catch (e: Exception) {
            LogUtils.e(TAG, "scan failed: ${directory.path}, ${e.message}")
            if (directory == store.rootDirectory) {
                return ScanResult(directory, failure = reason(e, Failure.UNREADABLE))
            }
        }
        return try {
            ScanResult(store.rootDirectory, store.list(store.rootDirectory), returnedRoot = true)
        } catch (e: Exception) {
            ScanResult(store.rootDirectory, failure = reason(e, Failure.UNREADABLE), returnedRoot = true)
        }
    }

    private inner class FileAdapter : BaseAdapter() {
        var rows: List<Row> = emptyList()
        override fun getCount(): Int = rows.size
        override fun getItem(position: Int): Row = rows[position]
        override fun getItemId(position: Int): Long = position.toLong()
        override fun getViewTypeCount(): Int = 2
        override fun getItemViewType(position: Int): Int = if (rows[position].message != 0) 1 else 0
        override fun areAllItemsEnabled(): Boolean = false
        override fun isEnabled(position: Int): Boolean = !working && rows[position].message != R.string.manager_file_loading

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val row = rows[position]
            if (row.message != 0) {
                return ((convertView as? TextView) ?: createText("", BODY_TEXT_SIZE).apply {
                    gravity = Gravity.CENTER
                    minimumHeight = ROW_HEIGHT
                    layoutParams = AbsListView.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
                }).apply { setText(row.message) }
            }
            val view = convertView ?: createFileRow()
            val holder = view.tag as RowHolder
            val entry = row.entry
            holder.name.text = entry?.file?.name ?: resources.getString(R.string.manager_file_parent)
            holder.details.visibility = if (entry != null && !entry.isDirectory) View.VISIBLE else View.GONE
            holder.icon.setImageResource(when {
                row.parent != null -> R.drawable.tk_nb_icon_left
                entry?.isDirectory == true -> R.drawable.tk_manager_folder
                else -> R.drawable.tk_manager_file
            })
            if (entry != null && !entry.isDirectory) {
                holder.details.text = resources.getString(
                    R.string.manager_file_details, Formatter.formatShortFileSize(context, entry.size),
                    dateFormat.format(Date(entry.modified))
                )
                if (entry.isApk) bindApkIcon(entry, holder.icon)
            }
            return view
        }
    }

    private fun createFileRow(): View = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = ROW_HEIGHT
        val icon = ImageView(context).apply { scaleType = ImageView.ScaleType.FIT_CENTER }
        addView(icon, LinearLayout.LayoutParams(ICON_SIZE, ICON_SIZE))
        val name = createText("", NAME_TEXT_SIZE).apply {
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
        }
        val details = createText("", DETAIL_TEXT_SIZE).apply {
            setTextColor(Color.parseColor(SECONDARY_TEXT_COLOR))
        }
        addView(LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(name)
            addView(details)
        }, LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = 16 })
        tag = RowHolder(icon, name, details)
    }

    private fun bindApkIcon(entry: FileManageStore.Entry, image: ImageView) {
        val key = "${entry.file.path}:${entry.size}:${entry.modified}"
        val cached = iconCache.get(key)
        if (cached != null) {
            image.setImageDrawable(cached)
            return
        }
        if (key in failedIcons || key in iconTasks || released || working) return
        val request = generation
        val appContext = context.applicationContext
        iconTasks[key] = iconWorker.submit {
            val icon = try {
                val file = store.readableFile(entry.file)
                val pm = appContext.packageManager
                pm.getPackageArchiveInfo(file.path, 0)?.applicationInfo?.let { info ->
                    info.sourceDir = file.path
                    info.publicSourceDir = file.path
                    info.loadIcon(pm)
                }
            } catch (e: Exception) {
                LogUtils.e(TAG, "load APK icon failed: ${entry.file.path}, ${e.message}")
                null
            }
            mainHandler.post {
                if (released || request != generation) return@post
                iconTasks.remove(key)
                if (icon != null) iconCache.put(key, icon) else failedIcons.add(key)
                // 让适配器重新绑定当前行，避免异步图标写入已复用的其他文件行。
                adapter.notifyDataSetChanged()
            }
        }
    }

    private fun showActions(entry: FileManageStore.Entry) {
        showDialog(entry.file.name) { dialog, card ->
            card.addView(createButton(R.string.manager_file_rename).apply {
                setOnClickListener { dialog.dismiss(); showRename(entry) }
            }, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
            card.addView(createButton(R.string.manager_file_delete, destructive = true).apply {
                setOnClickListener { dialog.dismiss(); showDeleteConfirmation(entry) }
            }, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { topMargin = 16 })
        }
    }

    private fun showRename(entry: FileManageStore.Entry) {
        showDialog(resources.getString(R.string.manager_file_rename)) { dialog, card ->
            val input = EditText(context).apply {
                setText(entry.file.name)
                setTextColor(Color.WHITE)
                setHintTextColor(Color.LTGRAY)
                setTextSize(TypedValue.COMPLEX_UNIT_PX, BODY_TEXT_SIZE)
                setSingleLine(true)
                setSelectAllOnFocus(true)
            }
            card.addView(input, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
            val cancel = createButton(R.string.cancel).apply { setOnClickListener { dialog.dismiss() } }
            val confirm = createButton(R.string.certain)
            card.addView(createButtons(cancel, confirm))
            confirm.setOnClickListener {
                if (working) return@setOnClickListener
                input.error = null
                val name = input.text.toString()
                cancel.isEnabled = false
                confirm.isEnabled = false
                input.isEnabled = false
                dialog.setCancelable(false)
                runOperation(Failure.RENAME_FAILED, { store.rename(entry.file, name) }) { _, failure ->
                    dialog.setCancelable(true)
                    cancel.isEnabled = true
                    confirm.isEnabled = true
                    input.isEnabled = true
                    if (failure == null) {
                        dialog.dismiss()
                        toast(R.string.manager_file_renamed)
                    } else {
                        input.error = resources.getString(failureMessage(failure))
                    }
                    loadDirectory(currentDirectory, dismissDialog = false)
                }
            }
        }
    }

    private fun showDeleteConfirmation(entry: FileManageStore.Entry) {
        showConfirmation(
            R.string.manager_file_delete, resources.getString(
                if (entry.isDirectory) R.string.manager_file_delete_folder_message else R.string.manager_file_delete_message,
                entry.file.name
            ), destructive = true
        ) {
            runOperation(Failure.DELETE_FAILED, { store.delete(entry.file) }) { _, failure ->
                toast(failure?.let { failureMessage(it) } ?: R.string.manager_file_deleted)
                loadDirectory(currentDirectory)
            }
        }
    }

    private fun showInstallConfirmation(entry: FileManageStore.Entry) {
        showConfirmation(
            R.string.manager_file_install, resources.getString(R.string.manager_file_install_message, entry.file.name)
        ) {
            runOperation(Failure.INVALID_TARGET, {
                val file = store.readableFile(entry.file)
                // ku 的 Android 4.4 安装器只声明 file scheme；新系统改用受限 content URI。
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) Uri.fromFile(file)
                else FileProvider.getUriForFile(context, context.packageName + ".filemanager", file)
            }) { uri, failure ->
                if (failure != null || uri == null) {
                    toast(failure?.let { failureMessage(it) } ?: R.string.manager_file_install_failed)
                    loadDirectory(currentDirectory)
                } else openSystemInstaller(uri)
            }
        }
    }

    private fun openSystemInstaller(uri: Uri) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            })
        } catch (e: Exception) {
            LogUtils.e(TAG, "open system installer failed: ${e.message}")
            toast(R.string.manager_file_install_failed)
        }
    }

    private fun <T> runOperation(fallback: Failure, task: () -> T, complete: (T?, Failure?) -> Unit) {
        if (released || working) return
        working = true
        val request = ++generation
        scanTask?.cancel(true)
        cancelIconTasks()
        listView.isEnabled = false
        listView.alpha = 0.55f
        pathView.isEnabled = false
        pathView.setText(R.string.manager_file_working)
        fileWorker.submit {
            var failure: Failure? = null
            val result = try {
                task()
            } catch (e: Exception) {
                LogUtils.e(TAG, "file operation failed: ${e.message}")
                failure = reason(e, fallback)
                null
            }
            mainHandler.post {
                if (released || request != generation) return@post
                working = false
                listView.isEnabled = true
                listView.alpha = 1f
                pathView.isEnabled = true
                pathView.text = currentDirectory.path
                complete(result, failure)
            }
        }
    }

    private fun showConfirmation(title: Int, message: String, destructive: Boolean = false, action: () -> Unit) {
        showDialog(resources.getString(title)) { dialog, card ->
            card.addView(createText(message, BODY_TEXT_SIZE))
            card.addView(createButtons(
                createButton(R.string.manager_file_no).apply { setOnClickListener { dialog.dismiss() } },
                createButton(R.string.manager_file_yes, destructive).apply {
                    setOnClickListener {
                        if (!working) { dialog.dismiss(); action() }
                    }
                }
            ))
        }
    }

    private fun showDialog(title: String, build: (Dialog, CardView) -> Unit) {
        if (released || working) return
        activeDialog?.dismiss()
        val dialog = Dialog(context).apply { requestWindowFeature(Window.FEATURE_NO_TITLE) }
        val card = CardView(context).apply { setTitle(title) }
        build(dialog, card)
        dialog.setContentView(card)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.setOnDismissListener { if (activeDialog === dialog) activeDialog = null }
        activeDialog = dialog
        dialog.show()
        dialog.window?.setLayout(
            minOf(resources.displayMetrics.widthPixels - 64, DIALOG_MAX_WIDTH), WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    private fun createButtons(cancel: View, confirm: View): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.END
        layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { topMargin = 24 }
        addView(cancel)
        addView(confirm, LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { marginStart = 16 })
    }

    private fun createButton(textId: Int, destructive: Boolean = false): TextView = createText("", BODY_TEXT_SIZE).apply {
        setText(textId)
        gravity = Gravity.CENTER
        setPadding(24, 16, 24, 16)
        background = GradientDrawable().apply {
            cornerRadius = 18f
            setColor(if (destructive) resources.getColor(R.color.tk_nb_theme_red) else Color.parseColor("#4DFFFFFF"))
        }
        layoutParams = LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
    }

    private fun createText(value: String, size: Float): TextView = TextView(context).apply {
        text = value
        setTextColor(Color.WHITE)
        setTextSize(TypedValue.COMPLEX_UNIT_PX, size)
        layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
    }

    private fun reason(error: Exception, fallback: Failure): Failure =
        (error as? FileManageStore.OperationException)?.reason ?: fallback

    private fun failureMessage(failure: Failure): Int = when (failure) {
        Failure.UNAVAILABLE -> R.string.manager_file_unavailable
        Failure.UNREADABLE -> R.string.manager_file_unreadable
        Failure.INVALID_TARGET -> R.string.manager_file_invalid_target
        Failure.INVALID_NAME -> R.string.manager_file_invalid_name
        Failure.NAME_EXISTS -> R.string.manager_file_name_exists
        Failure.RENAME_FAILED -> R.string.manager_file_rename_failed
        Failure.DELETE_FAILED -> R.string.manager_file_delete_failed
        Failure.DELETE_PARTIAL -> R.string.manager_file_delete_partial
    }

    private fun toast(messageId: Int) { Toast.makeText(context, messageId, Toast.LENGTH_LONG).show() }

    private fun cancelIconTasks() {
        iconTasks.values.forEach { it.cancel(true) }
        iconTasks.clear()
        failedIcons.clear()
    }

    /** 关闭后台任务及弹框；所有回调还会检查 released，避免访问已销毁的 Activity。 */
    fun release() {
        if (released) return
        released = true
        generation++
        scanTask?.cancel(true)
        cancelIconTasks()
        fileWorker.shutdownNow()
        iconWorker.shutdownNow()
        mainHandler.removeCallbacksAndMessages(null)
        activeDialog?.dismiss()
        activeDialog = null
        iconCache.evictAll()
    }

    private data class Row(val entry: FileManageStore.Entry? = null, val parent: File? = null, val message: Int = 0)
    private data class RowHolder(val icon: ImageView, val name: TextView, val details: TextView)
    private data class ScanResult(
        val directory: File, val entries: List<FileManageStore.Entry> = emptyList(),
        val failure: Failure? = null, val returnedRoot: Boolean = false
    )

    companion object {
        private const val TAG = "FileManageView"
        private const val ROW_HEIGHT = 112
        private const val ICON_SIZE = 64
        private const val PATH_HEIGHT = 40
        private const val NAME_TEXT_SIZE = 30f
        private const val DETAIL_TEXT_SIZE = 20f
        private const val BODY_TEXT_SIZE = 26f
        private const val DIALOG_MAX_WIDTH = 800
        private const val SECONDARY_TEXT_COLOR = "#B3FFFFFF"
        private const val DIVIDER_COLOR = "#33FFFFFF"
    }
}
