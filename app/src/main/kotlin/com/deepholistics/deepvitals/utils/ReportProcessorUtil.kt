package com.deepholistics.deepvitals.utils

import android.content.Context
import android.net.Uri
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.InputStream
import kotlin.math.sqrt

object ReportProcessorUtil {
    private var isInitialized = false

    private fun initPdfBox(context: Context) {
        if (!isInitialized) {
            com.tom_roush.pdfbox.android.PDFBoxResourceLoader.init(context)
            isInitialized = true
        }
    }

    /**
     * Gets the total number of pages in a PDF document.
     * Memory efficient: Loads and closes the document immediately.
     */
    fun getPdfPageCount(context: Context, uri: Uri): Int {
        initPdfBox(context)
        var document: PDDocument? = null
        return try {
            val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
            if (inputStream != null) {
                document = PDDocument.load(inputStream)
                document.numberOfPages
            } else 0
        } catch (e: Exception) {
            e.printStackTrace()
            0
        } finally {
            document?.close()
        }
    }

    /**
     * Extracts text from a specific range of pages in a PDF document.
     * Memory efficient: Loads only when needed and closes immediately.
     */
    fun extractTextFromPdfRange(context: Context, uri: Uri, startPage: Int, endPage: Int): String {
        initPdfBox(context)
        var document: PDDocument? = null
        return try {
            val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
            if (inputStream != null) {
                document = PDDocument.load(inputStream)
                val pdfStripper = PDFTextStripper()
                pdfStripper.startPage = startPage
                pdfStripper.endPage = endPage
                pdfStripper.getText(document)
            } else ""
        } catch (e: Exception) {
            e.printStackTrace()
            ""
        } finally {
            document?.close()
        }
    }

    /**
     * Legacy method - kept for compatibility if needed elsewhere, but marked as heavy memory user.
     */
    @Deprecated("Use extractTextFromPdfRange for memory efficiency")
    fun extractTextFromPdf(context: Context, uri: Uri): List<String> {
        initPdfBox(context)
        val pages = mutableListOf<String>()
        var document: PDDocument? = null
        try {
            val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
            if (inputStream != null) {
                document = PDDocument.load(inputStream)
                val totalPages = document.numberOfPages
                val pdfStripper = PDFTextStripper()
                for (i in 1..totalPages) {
                    pdfStripper.startPage = i
                    pdfStripper.endPage = i
                    pages.add(pdfStripper.getText(document))
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            document?.close()
        }
        return pages
    }

    fun chunkText(text: String, wordsPerChunk: Int = 300): List<String> {
        val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }
        val chunks = mutableListOf<String>()
        var currentChunk = mutableListOf<String>()

        for (word in words) {
            currentChunk.add(word)
            if (currentChunk.size >= wordsPerChunk) {
                chunks.add(currentChunk.joinToString(" "))
                // Overlap by 50 words for context continuity
                currentChunk = currentChunk.takeLast(50).toMutableList()
            }
        }
        if (currentChunk.isNotEmpty() && currentChunk.size > 50) {
            chunks.add(currentChunk.joinToString(" "))
        }

        return chunks
    }

    fun generateEmbedding(text: String): FloatArray {
        val dim = 384
        val vector = FloatArray(dim)
        val words = text.lowercase().split(Regex("\\W+")).filter { it.isNotBlank() }
        
        for (word in words) {
            val hash = word.hashCode()
            val index = Math.abs(hash) % dim
            vector[index] += 1f
        }
        
        var sumSq = 0f
        for (v in vector) {
            sumSq += v * v
        }
        val magnitude = sqrt(sumSq.toDouble()).toFloat()
        
        if (magnitude > 0) {
            for (i in vector.indices) {
                vector[i] = vector[i] / magnitude
            }
        }
        
        return vector
    }
}
