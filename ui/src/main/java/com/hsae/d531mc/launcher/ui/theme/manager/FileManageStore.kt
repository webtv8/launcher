package com.hsae.d531mc.launcher.ui.theme.manager

import java.io.File
import java.io.IOException
import java.io.InterruptedIOException
import java.text.Collator
import java.util.ArrayDeque
import java.util.Locale

/** 文件操作集中在此处校验边界；不依赖 Android，便于使用临时目录验证。 */
internal class FileManageStore(
    root: File = File("/storage/udisk"),
    private val mountTable: File? = null
) {
    val rootDirectory: File = root.absoluteFile

    data class Entry(val file: File, val isDirectory: Boolean, val size: Long, val modified: Long) {
        val isApk: Boolean get() = !isDirectory && file.name.endsWith(".apk", ignoreCase = true)
    }

    enum class Failure {
        UNAVAILABLE, UNREADABLE, INVALID_TARGET, INVALID_NAME, NAME_EXISTS, RENAME_FAILED,
        DELETE_FAILED, DELETE_PARTIAL
    }

    class OperationException(val reason: Failure) : IOException(reason.name)

    fun list(directory: File): List<Entry> {
        checkMounted()
        val checked = checkedExisting(directory, allowRoot = true)
        if (!checked.isDirectory) fail(Failure.INVALID_TARGET)
        val children = checked.listFiles() ?: fail(Failure.UNREADABLE)
        val collator = Collator.getInstance(Locale.CHINA)
        return children.mapNotNull { child ->
            checkInterrupted()
            try {
                val file = checkedExisting(child)
                when {
                    file.isDirectory -> Entry(file, true, 0, file.lastModified())
                    file.isFile -> Entry(file, false, file.length(), file.lastModified())
                    else -> null
                }
            } catch (e: OperationException) {
                // 隐藏符号链接和扫描期间消失的条目，不允许通过列表进入链接。
                if (e.reason == Failure.UNAVAILABLE) throw e
                null
            }
        }.sortedWith { first, second ->
            when {
                first.isDirectory != second.isDirectory -> if (first.isDirectory) -1 else 1
                else -> collator.compare(first.file.name, second.file.name).takeIf { it != 0 }
                    ?: first.file.name.compareTo(second.file.name)
            }
        }
    }

    fun readableFile(file: File): File {
        checkMounted()
        return checkedExisting(file).also {
            if (!it.isFile || !it.canRead()) fail(Failure.UNREADABLE)
        }
    }

    fun rename(file: File, name: String): File {
        checkInterrupted()
        checkMounted()
        if (name.isBlank() || name == "." || name == ".." ||
            name.any { it == '/' || it == '\\' || it == '\u0000' }) {
            fail(Failure.INVALID_NAME)
        }
        val source = checkedExisting(file)
        if (source.name == name) return source
        val target = checkedPath(File(source.parentFile, name))
        if (target.exists()) fail(Failure.NAME_EXISTS)
        if (!source.renameTo(target)) fail(Failure.RENAME_FAILED)
        return target
    }

    /** 后序遍历，避免深层目录递归溢出；遇到链接或失败时停止并报告是否已部分删除。 */
    fun delete(file: File) {
        checkMounted()
        val pending = ArrayDeque<Pair<File, Boolean>>()
        pending.add(checkedExisting(file) to false)
        var deleted = 0
        try {
            while (!pending.isEmpty()) {
                checkInterrupted()
                val (next, visited) = pending.removeLast()
                val checked = checkedExisting(next)
                if (checked.isDirectory && !visited) {
                    val children = checked.listFiles() ?: fail(Failure.DELETE_FAILED)
                    pending.add(checked to true)
                    children.forEach { pending.add(it to false) }
                } else {
                    if (!checked.delete()) fail(Failure.DELETE_FAILED)
                    deleted++
                }
            }
        } catch (e: InterruptedIOException) {
            throw e
        } catch (e: IOException) {
            throw OperationException(if (deleted > 0) Failure.DELETE_PARTIAL else Failure.DELETE_FAILED)
        } catch (e: SecurityException) {
            throw OperationException(if (deleted > 0) Failure.DELETE_PARTIAL else Failure.DELETE_FAILED)
        }
    }

    private fun checkedExisting(file: File, allowRoot: Boolean = false): File =
        checkedPath(file, allowRoot).also {
            if (!it.exists()) fail(Failure.INVALID_TARGET)
        }

    private fun checkedPath(file: File, allowRoot: Boolean = false): File {
        if (!rootDirectory.isDirectory) fail(Failure.UNAVAILABLE)
        val absolute = file.absoluteFile
        if (absolute == rootDirectory) {
            if (!allowRoot) fail(Failure.INVALID_TARGET)
            return absolute
        }
        val prefix = rootDirectory.path + File.separator
        if (!absolute.path.startsWith(prefix)) fail(Failure.INVALID_TARGET)
        val canonicalRoot = rootDirectory.canonicalFile
        val expected = File(canonicalRoot, absolute.path.substring(prefix.length))
        val canonical = absolute.canonicalFile
        // 根挂载点自身可以是系统链接；根目录内部的链接和 ../ 等路径均不接受。
        if (canonical != expected || !canonical.path.startsWith(canonicalRoot.path + File.separator)) {
            fail(Failure.INVALID_TARGET)
        }
        return absolute
    }

    private fun checkInterrupted() {
        if (Thread.currentThread().isInterrupted) throw InterruptedIOException()
    }

    private fun checkMounted() {
        val table = mountTable ?: return
        // 车机卸载 U 盘后仍可能保留空挂载点，不能仅凭目录存在判断已挂载。
        val rootPath = rootDirectory.canonicalPath
        val mounted = table.useLines { lines ->
            lines.any { line ->
                val path = line.split(' ').getOrNull(1)
                    ?.replace("\\040", " ")?.replace("\\011", "\t")?.replace("\\134", "\\")
                path == rootDirectory.path || path == rootPath
            }
        }
        if (!mounted) fail(Failure.UNAVAILABLE)
    }

    private fun fail(reason: Failure): Nothing = throw OperationException(reason)
}
