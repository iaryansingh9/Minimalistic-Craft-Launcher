package com.minimalistic.craftlauncher.util

import com.minimalistic.craftlauncher.data.model.DeviceFileMatch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class LocalFileSearchEngineTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun scanStorageRoots_indexesFoldersPdfsDocsPhotosVideosAndWhatsappMediaWhileSkippingCache() {
        val root = tempFolder.newFolder("storage_emulated_0")
        val downloadDir = File(root, "Download").apply { mkdirs() }
        val taxesDir = File(downloadDir, "Taxes 2026").apply { mkdirs() }
        val dcimCamera = File(root, "DCIM/Camera").apply { mkdirs() }
        val moviesDir = File(root, "Movies").apply { mkdirs() }
        val whatsappDocs = File(root, "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Documents").apply { mkdirs() }
        val hiddenThumbDir = File(root, ".thumbnails").apply { mkdirs() }
        val appDataDir = File(root, "Android/data/com.example/cache").apply { mkdirs() }

        File(taxesDir, "Aadhaar_Card_2026.pdf").writeText("pdf-data")
        File(downloadDir, "Project_Proposal.docx").writeText("doc-data")
        File(dcimCamera, "IMG_Vacation_Sunset.jpg").writeText("img-data")
        File(moviesDir, "Family_Vacation_Trip.mp4").writeText("vid-data")
        File(whatsappDocs, "Resume_AryanCraft.pdf").writeText("wa-pdf")
        File(hiddenThumbDir, "Aadhaar_Thumb.jpg").writeText("thumb")
        File(appDataDir, "Aadhaar_Secret.pdf").writeText("ignored")

        val indexed = LocalFileSearchEngine.scanStorageRoots(listOf(root))

        val names = indexed.map { it.displayName }.toSet()
        assertTrue(names.contains("Taxes 2026"))
        assertTrue(names.contains("Aadhaar_Card_2026.pdf"))
        assertTrue(names.contains("Project_Proposal.docx"))
        assertTrue(names.contains("IMG_Vacation_Sunset.jpg"))
        assertTrue(names.contains("Family_Vacation_Trip.mp4"))
        assertTrue(names.contains("Resume_AryanCraft.pdf"))

        // Skips .thumbnails and Android/data while keeping Android/media
        assertFalse(names.contains("Aadhaar_Thumb.jpg"))
        assertFalse(names.contains("Aadhaar_Secret.pdf"))

        val pdfMatches = LocalFileSearchEngine.queryEntries(indexed, "aadhaar 2026")
        assertEquals("Aadhaar_Card_2026.pdf", pdfMatches.firstOrNull()?.displayName)
        assertEquals("application/pdf", pdfMatches.first().mimeType)
        assertFalse(pdfMatches.first().isDirectory)

        val folderMatches = LocalFileSearchEngine.queryEntries(indexed, "taxes 2026")
        assertTrue(folderMatches.any { it.isDirectory && it.displayName == "Taxes 2026" })
        assertEquals("Taxes 2026", folderMatches.first().displayName)

        val mediaMatches = LocalFileSearchEngine.queryEntries(indexed, "vacation")
        assertTrue(mediaMatches.any { it.displayName == "IMG_Vacation_Sunset.jpg" && it.mimeType == "image/jpeg" })
        assertTrue(mediaMatches.any { it.displayName == "Family_Vacation_Trip.mp4" && it.mimeType == "video/mp4" })

        val waResume = LocalFileSearchEngine.queryEntries(indexed, "Resume")
        assertEquals("Resume_AryanCraft.pdf", waResume.firstOrNull()?.displayName)
    }

    @Test
    fun mergeFileMatches_deduplicatesDiskAndMediaStoreWhilePreservingContentUri() {
        val diskPdf = DeviceFileMatch(
            id = "file:/storage/emulated/0/Download/Invoice_2026.pdf",
            displayName = "Invoice_2026.pdf",
            relativePath = "Download",
            contentUri = "file:///storage/emulated/0/Download/Invoice_2026.pdf",
            mimeType = "application/pdf",
            isDirectory = false,
            filePath = "/storage/emulated/0/Download/Invoice_2026.pdf",
            lastModifiedMs = 2000L,
            sizeBytes = 4096L,
        )
        val msPdf = DeviceFileMatch(
            id = "ms:42",
            displayName = "Invoice_2026.pdf",
            relativePath = "Download",
            contentUri = "content://media/external/file/42",
            mimeType = "application/pdf",
            isDirectory = false,
            filePath = "/storage/emulated/0/Download/Invoice_2026.pdf",
            lastModifiedMs = 2000L,
            sizeBytes = 4096L,
        )
        val folderOnly = DeviceFileMatch(
            id = "msfolder:Download/InvoiceArchive",
            displayName = "InvoiceArchive",
            relativePath = "Download/InvoiceArchive",
            contentUri = "file:///storage/emulated/0/Download/InvoiceArchive",
            mimeType = LocalFileSearchEngine.DIRECTORY_MIME,
            isDirectory = true,
            filePath = "/storage/emulated/0/Download/InvoiceArchive",
            lastModifiedMs = 1500L,
        )

        val merged = LocalFileSearchEngine.mergeFileMatches(
            diskMatches = listOf(diskPdf),
            mediaStoreMatches = listOf(msPdf, folderOnly),
            rawQuery = "invoice",
            limit = 10,
        )

        assertEquals(2, merged.size)
        val doc = merged.first { !it.isDirectory }
        assertEquals("content://media/external/file/42", doc.contentUri)
        assertEquals("PDF · Download · 4 KB", LocalFileSearchEngine.formatFileMetadataLine(doc))
        assertTrue(merged.any { it.isDirectory && it.displayName == "InvoiceArchive" })
    }

    @Test
    fun listFolderChildren_returnsSubfoldersBeforeFilesSortedNewestFirst() {
        val root = tempFolder.newFolder("root")
        val target = File(root, "College").apply { mkdirs() }
        val subFolder = File(target, "Notes").apply { mkdirs() }
        val older = File(target, "Syllabus.pdf").apply {
            writeText("old")
            setLastModified(1_000_000L)
        }
        val newer = File(target, "Timetable.pdf").apply {
            writeText("new")
            setLastModified(2_000_000L)
        }
        assertTrue(subFolder.exists() && older.exists() && newer.exists())

        val children = LocalFileSearchEngine.listFolderChildren(target, root)
        assertEquals(3, children.size)
        assertTrue(children[0].isDirectory)
        assertEquals("Notes", children[0].displayName)
        assertEquals("Timetable.pdf", children[1].displayName)
        assertEquals("Syllabus.pdf", children[2].displayName)
    }
}
