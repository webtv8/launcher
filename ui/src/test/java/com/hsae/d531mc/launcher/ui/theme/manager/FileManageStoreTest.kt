package com.hsae.d531mc.launcher.ui.theme.manager

import com.hsae.d531mc.launcher.ui.theme.manager.FileManageStore.Failure
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Assume.assumeNoException
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.nio.file.Files

class FileManageStoreTest {
    @get:Rule val temporary = TemporaryFolder()

    private fun fixture(): Pair<File, FileManageStore> {
        val root = temporary.newFolder("udisk")
        return root to FileManageStore(root)
    }

    @Test fun listsDirectoriesFirstAndNamesInOrderWithFileMetadata() {
        val (root, store) = fixture()
        File(root, "z-folder").mkdir()
        File(root, "a-folder").mkdir()
        File(root, "z.txt").writeText("abc")
        val apk = File(root, "a.APK").apply { writeText("apk") }
        val entries = store.list(root)
        assertEquals(listOf("a-folder", "z-folder", "a.APK", "z.txt"), entries.map { it.file.name })
        assertTrue(entries.take(2).all { it.isDirectory && !it.isApk })
        assertTrue(entries[2].isApk)
        assertEquals(3L, entries[2].size)
        assertEquals(apk.lastModified(), entries[2].modified)
        assertFalse(entries[3].isApk)
    }

    @Test fun listsAnEmptySubdirectory() {
        val (root, store) = fixture()
        val child = File(root, "child").apply { mkdir() }
        assertTrue(store.list(child).isEmpty())
    }

    @Test fun reportsUnavailableRootWithoutCreatingIt() {
        val root = File(temporary.root, "missing")
        expect(Failure.UNAVAILABLE) { FileManageStore(root).list(root) }
        assertFalse(root.exists())
    }

    @Test fun detectsUnmountedDriveEvenWhenTheEmptyMountDirectoryRemains() {
        val (root, _) = fixture()
        val table = temporary.newFile("mounts")
        val store = FileManageStore(root, table)
        table.writeText("rootfs / rootfs rw 0 0\n")
        expect(Failure.UNAVAILABLE) { store.list(root) }
        table.appendText("/dev/loop0 ${root.canonicalPath} vfat rw 0 0\n")
        assertTrue(store.list(root).isEmpty())
        val file = File(root, "app.apk").apply { writeText("apk") }
        table.writeText("rootfs / rootfs rw 0 0\n")
        expect(Failure.UNAVAILABLE) { store.readableFile(file) }
        expect(Failure.UNAVAILABLE) { store.rename(file, "renamed.apk") }
        expect(Failure.UNAVAILABLE) { store.delete(file) }
        assertTrue(file.exists())
    }

    @Test fun refusesSiblingDirectoriesAndTraversalPaths() {
        val (root, store) = fixture()
        val sibling = temporary.newFolder("udisk-other")
        val untouched = File(sibling, "keep.txt").apply { writeText("keep") }
        expect(Failure.INVALID_TARGET) { store.list(sibling) }
        expect(Failure.INVALID_TARGET) { store.delete(untouched) }
        expect(Failure.INVALID_TARGET) { store.rename(File(root, "../udisk-other/keep.txt"), "changed") }
        assertEquals("keep", untouched.readText())
    }

    @Test fun refusesDotTraversalEvenWhenItResolvesInsideRoot() {
        val (root, store) = fixture()
        File(root, "child").mkdir()
        val file = File(root, "keep.txt").apply { writeText("keep") }
        expect(Failure.INVALID_TARGET) { store.delete(File(root, "child/../keep.txt")) }
        assertTrue(file.exists())
    }

    @Test fun refusesRenamingOrDeletingRoot() {
        val (root, store) = fixture()
        expect(Failure.INVALID_TARGET) { store.rename(root, "other") }
        expect(Failure.INVALID_TARGET) { store.delete(root) }
        assertTrue(root.isDirectory)
    }

    @Test fun renamesAFileAndReadsTheNewListing() {
        val (root, store) = fixture()
        val file = File(root, "old.txt").apply { writeText("contents") }
        val renamed = store.rename(file, "新名称.txt")
        assertFalse(file.exists())
        assertEquals("contents", renamed.readText())
        assertEquals(listOf("新名称.txt"), store.list(root).map { it.file.name })
    }

    @Test fun renamesANonemptyDirectoryWithoutLosingItsContents() {
        val (root, store) = fixture()
        val directory = File(root, "old").apply { mkdir() }
        File(directory, "keep.txt").writeText("keep")
        val renamed = store.rename(directory, "new")
        assertEquals("keep", File(renamed, "keep.txt").readText())
        assertFalse(directory.exists())
    }

    @Test fun rejectsInvalidNamesWithoutMovingTheSource() {
        val (root, store) = fixture()
        val file = File(root, "keep.txt").apply { writeText("keep") }
        for (name in listOf("", "   ", ".", "..", "../escape", "sub/file", "sub\\file", "bad\u0000name")) {
            expect(Failure.INVALID_NAME) { store.rename(file, name) }
        }
        assertEquals("keep", file.readText())
    }

    @Test fun doesNotOverwriteAnExistingFileOrDirectory() {
        val (root, store) = fixture()
        val file = File(root, "source.txt").apply { writeText("source") }
        val existing = File(root, "existing.txt").apply { writeText("keep") }
        File(root, "folder").mkdir()
        expect(Failure.NAME_EXISTS) { store.rename(file, "existing.txt") }
        expect(Failure.NAME_EXISTS) { store.rename(file, "folder") }
        assertEquals("keep", existing.readText())
        assertEquals("source", file.readText())
        assertEquals(file, store.rename(file, file.name))
    }

    @Test fun deletesANonemptyDirectoryAndPreservesItsSibling() {
        val (root, store) = fixture()
        val directory = File(root, "delete").apply { mkdir() }
        val nested = File(directory, "nested/deeper").apply { mkdirs() }
        File(nested, "file.txt").writeText("delete")
        File(directory, "empty").mkdir()
        File(directory, "another.txt").writeText("delete")
        val keep = File(root, "keep.txt").apply { writeText("keep") }
        store.delete(directory)
        assertFalse(directory.exists())
        assertEquals("keep", keep.readText())
        assertTrue(root.isDirectory)
    }

    @Test fun deletesASingleFileAndRejectsAStaleTarget() {
        val (root, store) = fixture()
        val file = File(root, "delete.txt").apply { writeText("delete") }
        store.delete(file)
        assertFalse(file.exists())
        expect(Failure.INVALID_TARGET) { store.delete(file) }
        expect(Failure.INVALID_TARGET) { store.rename(file, "new.txt") }
    }

    @Test fun installationRequiresAnExistingRegularReadableFile() {
        val (root, store) = fixture()
        val file = File(root, "app.apk").apply { writeText("apk") }
        assertEquals(file, store.readableFile(file))
        val directory = File(root, "folder.apk").apply { mkdir() }
        expect(Failure.UNREADABLE) { store.readableFile(directory) }
        file.delete()
        expect(Failure.INVALID_TARGET) { store.readableFile(file) }
    }

    @Test fun doesNotFollowDirectoryLinksDuringListingOrDeletion() {
        val (root, store) = fixture()
        val outside = temporary.newFolder("outside")
        val keep = File(outside, "keep.txt").apply { writeText("keep") }
        val directory = File(root, "delete").apply { mkdir() }
        val link = File(directory, "link")
        createLinkOrSkip(link, outside)
        try {
            assertTrue(store.list(directory).isEmpty())
            expect(Failure.INVALID_TARGET) { store.list(link) }
            expect(Failure.INVALID_TARGET) { store.rename(link, "other") }
            expect(Failure.DELETE_FAILED) { store.delete(directory) }
            assertEquals("keep", keep.readText())
        } finally {
            Files.deleteIfExists(link.toPath())
        }
    }

    @Test fun acceptsASystemLinkForTheRootMountItself() {
        val (root, _) = fixture()
        File(root, "keep.txt").writeText("keep")
        val alias = File(temporary.root, "mounted-usb")
        createLinkOrSkip(alias, root)
        try {
            assertEquals(listOf("keep.txt"), FileManageStore(alias).list(alias).map { it.file.name })
        } finally {
            Files.deleteIfExists(alias.toPath())
        }
    }

    private fun createLinkOrSkip(link: File, target: File) {
        try {
            Files.createSymbolicLink(link.toPath(), target.toPath())
        } catch (e: Exception) {
            assumeNoException("Host does not permit symbolic links", e)
        }
    }

    private fun expect(reason: Failure, action: () -> Unit) {
        try {
            action()
            fail("Expected $reason")
        } catch (e: FileManageStore.OperationException) {
            assertEquals(reason, e.reason)
        }
    }
}
