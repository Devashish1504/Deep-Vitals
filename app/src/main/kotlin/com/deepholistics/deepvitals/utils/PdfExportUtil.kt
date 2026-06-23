package com.deepholistics.deepvitals.utils

import android.content.ContentValues
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import com.deepholistics.deepvitals.domain.model.*
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.*

object PdfExportUtil {

    fun generateAndSharePdf(context: Context, state: com.deepholistics.deepvitals.presentation.analytics.AnalyticsState) {
        val user = User(name = "User")
        val activity = ActivityData(
            totalSteps = state.todaySteps,
            caloriesBurned = state.todayCalories
        )
        val hydrationMl = state.todayWater
        
        generateHealthReport(
            context = context,
            user = user,
            activity = activity,
            hydrationMl = hydrationMl,
            nutritionEntries = emptyList(),
            sleep = SleepData(durationHours = state.todaySleep),
            biomarkers = emptyList(),
            wellnessReport = state.wellnessReport
        )
    }

    fun generateHealthReport(
        context: Context,
        user: User,
        activity: ActivityData,
        hydrationMl: Int,
        nutritionEntries: List<NutritionEntry>,
        sleep: SleepData,
        biomarkers: List<BiomarkerData>,
        wellnessReport: WellnessReport? = null
    ) {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 size
        val page = document.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val paint = Paint()
        val titlePaint = Paint().apply {
            color = Color.BLACK
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headerPaint = Paint().apply {
            color = Color.BLACK
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val normalPaint = Paint().apply {
            color = Color.BLACK
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val smallPaint = Paint().apply {
            color = Color.GRAY
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

        var y = 60f

        // Header
        canvas.drawText("Deep Vitals AI - Health Intelligence Report", 40f, y, titlePaint)
        y += 30f
        
        canvas.drawText("User: ${user.name}", 40f, y, normalPaint)
        val dateStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
        canvas.drawText("Date: $dateStr", 400f, y, normalPaint)
        y += 20f
        
        canvas.drawText("Profile: ${user.age} yrs, ${user.gender}, ${user.heightCm.toInt()}cm, ${user.weightKg.toInt()}kg", 40f, y, normalPaint)
        y += 30f

        wellnessReport?.let { report ->
            canvas.drawText("Weekly Wellness Summary", 40f, y, headerPaint)
            y += 25f
            val summaryLines = wrapText(report.summary, normalPaint, 515f)
            summaryLines.forEach { line ->
                canvas.drawText(line, 60f, y, normalPaint)
                y += 18f
            }
            y += 10f
            canvas.drawText("Focus Areas: ${report.focusAreas.joinToString(", ")}", 60f, y, normalPaint.apply { typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) })
            y += 25f
            normalPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        
        canvas.drawLine(40f, y, 555f, y, paint.apply { color = Color.LTGRAY })
        y += 30f

        // Activity Section
        canvas.drawText("1. Activity Summary", 40f, y, headerPaint)
        y += 25f
        canvas.drawText("• Total Steps: ${activity.totalSteps}", 60f, y, normalPaint)
        y += 20f
        canvas.drawText("• Distance: %.2f km".format(activity.distanceKm), 60f, y, normalPaint)
        y += 20f
        canvas.drawText("• Calories Burned: ${activity.caloriesBurned} kcal", 60f, y, normalPaint)
        y += 20f
        canvas.drawText("• Active Time: ${activity.activeMinutes} mins", 60f, y, normalPaint)
        y += 35f

        // Hydration & Nutrition
        canvas.drawText("2. Hydration & Nutrition", 40f, y, headerPaint)
        y += 25f
        canvas.drawText("• Water Intake: $hydrationMl ml", 60f, y, normalPaint)
        y += 20f
        val totalCals = nutritionEntries.sumOf { it.calories }
        canvas.drawText("• Nutritional Calories: $totalCals kcal", 60f, y, normalPaint)
        y += 35f

        // Sleep
        canvas.drawText("3. Sleep Analysis", 40f, y, headerPaint)
        y += 25f
        canvas.drawText("• Duration: %.1f hours".format(sleep.durationHours), 60f, y, normalPaint)
        y += 20f
        canvas.drawText("• Quality Score: ${sleep.quality}/10", 60f, y, normalPaint)
        y += 35f

        // Biomarkers
        canvas.drawText("4. Biomarkers", 40f, y, headerPaint)
        y += 25f
        
        // Table Header
        paint.color = Color.LTGRAY
        canvas.drawRect(40f, y - 15f, 555f, y + 5f, paint)
        canvas.drawText("Marker", 50f, y, headerPaint.apply { textSize = 10f })
        canvas.drawText("Value", 200f, y, headerPaint)
        canvas.drawText("Normal Range", 300f, y, headerPaint)
        canvas.drawText("Status", 450f, y, headerPaint)
        y += 20f
        
        biomarkers.take(15).forEach { marker ->
            canvas.drawText(marker.name, 50f, y, normalPaint.apply { textSize = 10f })
            canvas.drawText("${marker.value} ${marker.unit}", 200f, y, normalPaint)
            canvas.drawText("${marker.normalMin}-${marker.normalMax}", 300f, y, normalPaint)
            canvas.drawText(marker.status.displayName, 450f, y, normalPaint.apply { 
                color = if (marker.status == BiomarkerStatus.NORMAL) Color.rgb(0, 150, 0) else Color.RED
            })
            y += 15f
            paint.color = Color.LTGRAY
            canvas.drawLine(40f, y - 5f, 555f, y - 5f, paint)
            y += 10f
        }
        
        if (biomarkers.size > 15) {
            canvas.drawText("... and ${biomarkers.size - 15} more markers", 50f, y, smallPaint)
            y += 20f
        }

        // Footer
        canvas.drawText("Generated by Deep Vitals AI", 220f, 820f, smallPaint)

        document.finishPage(page)

        val fileName = "DeepVitalsAI_Report_${SimpleDateFormat("ddMM2026", Locale.getDefault()).format(Date())}.pdf"

        try {
            val outputStream: OutputStream?
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri: Uri? = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                outputStream = uri?.let { resolver.openOutputStream(it) }
            } else {
                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                val file = File(downloadsDir, fileName)
                outputStream = FileOutputStream(file)
            }

            outputStream?.use {
                document.writeTo(it)
            }
            document.close()
            
            Toast.makeText(context, "Report saved to Downloads folder", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            e.printStackTrace()
            document.close()
        }
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        val currentLine = StringBuilder()

        for (word in words) {
            val testLine = if (currentLine.isEmpty()) word else "$currentLine $word"
            val width = paint.measureText(testLine)
            if (width <= maxWidth) {
                currentLine.append(if (currentLine.isEmpty()) word else " $word")
            } else {
                lines.add(currentLine.toString())
                currentLine.setLength(0)
                currentLine.append(word)
            }
        }
        if (currentLine.isNotEmpty()) {
            lines.add(currentLine.toString())
        }
        return lines
    }
}
