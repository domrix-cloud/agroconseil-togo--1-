package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.model.AnalysisResult
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfReportExporter {

    fun generatePdf(context: Context, result: AnalysisResult): File? {
        return try {
            val pdfDocument = PdfDocument()
            val pageWidth = 595 // A4 width in points
            val pageHeight = 842 // A4 height in points
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            var currentY = 0f

            // 1. Header Banner (Dark Forest Green)
            val headerPaint = Paint().apply {
                color = Color.parseColor("#1B4D3E")
                style = Paint.Style.FILL
            }
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), 90f, headerPaint)

            // Header Title
            val titlePaint = TextPaint().apply {
                color = Color.WHITE
                textSize = 18f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            canvas.drawText("AGROCONSEIL TOGO", 24f, 38f, titlePaint)

            val subTitlePaint = TextPaint().apply {
                color = Color.parseColor("#E8F2EE")
                textSize = 12f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                isAntiAlias = true
            }
            canvas.drawText("Rapport d'Analyse Agronomique & Diagnostic Parcelle", 24f, 60f, subTitlePaint)

            val dateStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRENCH).format(Date())
            canvas.drawText("Date: $dateStr", (pageWidth - 160).toFloat(), 60f, subTitlePaint)

            currentY = 110f

            // Body Paints
            val sectionHeadingPaint = TextPaint().apply {
                color = Color.parseColor("#1B4D3E")
                textSize = 14f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }

            val bodyBoldPaint = TextPaint().apply {
                color = Color.parseColor("#0F172A")
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }

            val bodyPaint = TextPaint().apply {
                color = Color.parseColor("#334155")
                textSize = 10.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                isAntiAlias = true
            }

            // 2. Zone & Parcelle Details
            canvas.drawText("📍 INFORMATION PARCELLE", 24f, currentY, sectionHeadingPaint)
            currentY += 18f

            val dividerPaint = Paint().apply {
                color = Color.parseColor("#E2E8F0")
                strokeWidth = 1f
            }
            canvas.drawLine(24f, currentY, (pageWidth - 24).toFloat(), currentY, dividerPaint)
            currentY += 16f

            canvas.drawText("• Zone Agroécologique: ${result.zone_agroecologique}", 30f, currentY, bodyPaint)
            currentY += 16f
            if (result.ville_detectee.isNotBlank()) {
                canvas.drawText("• Ville / Commune: ${result.ville_detectee}", 30f, currentY, bodyPaint)
                currentY += 16f
            }
            currentY += 8f

            // 3. Immediate Action Box
            val bgActionPaint = Paint().apply {
                color = Color.parseColor("#F0FDF4")
                style = Paint.Style.FILL
            }
            val borderActionPaint = Paint().apply {
                color = Color.parseColor("#16A34A")
                style = Paint.Style.STROKE
                strokeWidth = 1.5f
            }
            canvas.drawRoundRect(24f, currentY, (pageWidth - 24).toFloat(), currentY + 54f, 8f, 8f, bgActionPaint)
            canvas.drawRoundRect(24f, currentY, (pageWidth - 24).toFloat(), currentY + 54f, 8f, 8f, borderActionPaint)

            canvas.drawText("⚡ ACTION IMMÉDIATE RECOMMANDÉE :", 36f, currentY + 20f, sectionHeadingPaint)

            val actionTextPaint = TextPaint().apply {
                color = Color.parseColor("#14532D")
                textSize = 10f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val actionLayout = StaticLayout.Builder.obtain(result.action_immediate, 0, result.action_immediate.length, actionTextPaint, pageWidth - 80)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(0f, 1f)
                .build()

            canvas.save()
            canvas.translate(36f, currentY + 26f)
            actionLayout.draw(canvas)
            canvas.restore()

            currentY += 70f

            // 4. Top Recommended Crops
            canvas.drawText("🏆 CULTURES RECOMMANDÉES (TOP 3)", 24f, currentY, sectionHeadingPaint)
            currentY += 18f
            canvas.drawLine(24f, currentY, (pageWidth - 24).toFloat(), currentY, dividerPaint)
            currentY += 16f

            result.cultures_recommandees.take(3).forEachIndexed { index, crop ->
                val medal = when (index) {
                    0 -> "1. [OR]"
                    1 -> "2. [ARGENT]"
                    else -> "3. [BRONZE]"
                }
                canvas.drawText("$medal ${crop.nom} — Compatibilité : ${crop.scorePercentage}% (${crop.compatibilite})", 30f, currentY, bodyBoldPaint)
                currentY += 14f

                canvas.drawText("   Semis: ${crop.saison_semis} | Récolte: ${crop.saison_recolte} | Débouché: ${crop.debouche}", 30f, currentY, bodyPaint)
                currentY += 14f

                val justifText = "   Justification: ${crop.justification}"
                val justifLayout = StaticLayout.Builder.obtain(justifText, 0, justifText.length, bodyPaint, pageWidth - 70)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(0f, 1f)
                    .build()

                canvas.save()
                canvas.translate(30f, currentY)
                justifLayout.draw(canvas)
                canvas.restore()

                currentY += justifLayout.height + 12f
            }

            // 5. General Advice
            if (currentY < pageHeight - 150) {
                canvas.drawText("🛠️ CONSEILS TECHNIQUES & FERTILISATION", 24f, currentY, sectionHeadingPaint)
                currentY += 18f
                canvas.drawLine(24f, currentY, (pageWidth - 24).toFloat(), currentY, dividerPaint)
                currentY += 16f

                result.conseilsGeneraux.take(3).forEach { tip ->
                    val tipText = "• $tip"
                    val tipLayout = StaticLayout.Builder.obtain(tipText, 0, tipText.length, bodyPaint, pageWidth - 60)
                        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                        .build()
                    canvas.save()
                    canvas.translate(30f, currentY)
                    tipLayout.draw(canvas)
                    canvas.restore()
                    currentY += tipLayout.height + 6f
                }
            }

            // Footer
            val footerPaint = TextPaint().apply {
                color = Color.parseColor("#94A3B8")
                textSize = 9f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
                isAntiAlias = true
            }
            canvas.drawText("Généré automatiquement par AgroConseil Togo — Système d'Aide à la Décision Agronomique.", 24f, (pageHeight - 24).toFloat(), footerPaint)

            pdfDocument.finishPage(page)

            // Save PDF to cache directory
            val file = File(context.cacheDir, "Rapport_AgroConseil_${System.currentTimeMillis()}.pdf")
            val outputStream = FileOutputStream(file)
            pdfDocument.writeTo(outputStream)
            pdfDocument.close()
            outputStream.close()

            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun sharePdf(context: Context, result: AnalysisResult) {
        val pdfFile = generatePdf(context, result)
        if (pdfFile == null || !pdfFile.exists()) {
            Toast.makeText(context, "Erreur lors de la génération du PDF", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val contentUri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                pdfFile
            )

            val locationInfo = if (result.ville_detectee.isNotBlank()) " (${result.ville_detectee})" else ""
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, "Rapport d'Analyse Agronomique - AgroConseil Togo")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Veuillez trouver ci-joint le rapport d'analyse agronomique pour ma parcelle en zone ${result.zone_agroecologique}$locationInfo."
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            context.startActivity(Intent.createChooser(shareIntent, "Partager le rapport PDF via"))
        } catch (e: Exception) {
            Toast.makeText(context, "Impossible de partager le PDF: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    fun shareToWhatsApp(context: Context, result: AnalysisResult) {
        val message = buildString {
            append("🌱 *RAPPORT AGRONOMIQUE - AGROCONSEIL TOGO*\n")
            if (result.ville_detectee.isNotBlank()) {
                append("📍 *Localisation :* ${result.ville_detectee} (${result.zone_agroecologique})\n\n")
            } else {
                append("📍 *Zone Agroécologique :* ${result.zone_agroecologique}\n\n")
            }

            append("⚡ *ACTION IMMÉDIATE RECOMMANDÉE :*\n")
            append("${result.action_immediate}\n\n")

            append("🏆 *TOP CULTURES RECOMMANDÉES :*\n")
            result.cultures_recommandees.take(3).forEachIndexed { idx, crop ->
                val emoji = when (idx) {
                    0 -> "🥇"
                    1 -> "🥈"
                    else -> "🥉"
                }
                append("$emoji *${crop.nom}* (${crop.scorePercentage}% compatibilité)\n")
                append("  • Semis : ${crop.saison_semis}\n")
                append("  • Débouché : ${crop.debouche}\n")
            }

            if (result.cultures_a_eviter.isNotEmpty()) {
                append("\n⚠️ *CULTURES À ÉVITER :*\n")
                result.cultures_a_eviter.take(2).forEach {
                    append("• *${it.nom}* : ${it.raison}\n")
                }
            }

            append("\n📲 *Généré par l'application AgroConseil Togo*")
        }

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            setPackage("com.whatsapp")
        }

        try {
            context.startActivity(sendIntent)
        } catch (e: Exception) {
            // Fallback if WhatsApp is not directly installed or package match fails
            val genericShare = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            context.startActivity(Intent.createChooser(genericShare, "Partager le résumé via"))
        }
    }
}
