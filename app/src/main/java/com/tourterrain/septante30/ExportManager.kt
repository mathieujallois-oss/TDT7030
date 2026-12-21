package com.tourterrain.septante30

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ExportManager {

    data class ExportBundle(
        val pdfFile: File,
        val xlsxFile: File,
        val csvFile: File
    )

    fun generateAll(
        context: Context,
        meta: SheetMeta,
        items: List<MeasureItem>,
        weekData: WeekData
    ): ExportBundle {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeWeek = weekData.weekKey.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val pdfFile = File(dir, "Tour_Terrain_7030_${safeWeek}.pdf")
        val xlsxFile = File(dir, "Tour_Terrain_7030_${safeWeek}.xlsx")
        val csvFile = File(dir, "Tour_Terrain_7030_${safeWeek}.csv")

        writePdf(pdfFile, meta, items, weekData)
        writeXlsx(xlsxFile, meta, items, weekData)
        writeCsv(csvFile, meta, items, weekData)

        return ExportBundle(pdfFile, xlsxFile, csvFile)
    }

    // ==================== 1. PRINTABLE PDF GENERATOR (A4 LANDSCAPE) ====================
    private fun writePdf(
        outFile: File,
        meta: SheetMeta,
        items: List<MeasureItem>,
        weekData: WeekData
    ) {
        val doc = PdfDocument()
        val pageW = 842
        val pageH = 595
        val margin = 20f

        val pTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 35, 55)
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val pSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(60, 70, 85)
            textSize = 8.5f
        }
        val pHead = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 7.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val pCell = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 7.2f
        }
        val pCellBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 7.3f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val pOrange = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(204, 102, 0)
            textSize = 7.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            flags = Paint.ANTI_ALIAS_FLAG or Paint.UNDERLINE_TEXT_FLAG
        }
        val pRed = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(192, 20, 20)
            textSize = 7.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val pBorder = Paint().apply {
            color = Color.rgb(175, 185, 198)
            style = Paint.Style.STROKE
            strokeWidth = 0.6f
        }
        val pRedCircle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(192, 20, 20)
            style = Paint.Style.STROKE
            strokeWidth = 1.0f
        }
        val pFill = Paint().apply { style = Paint.Style.FILL }

        // Column X positions across width 802pt (20..822)
        // [0]N°(22) [1]Cat(58) [2]Intitulé(300) [3]Or(38) [4]Rg(38) [5..14]5 days * 2 cols (34.6pt each = 346)
        val colW = floatArrayOf(22f, 58f, 300f, 38f, 38f, 34.6f, 34.6f, 34.6f, 34.6f, 34.6f, 34.6f, 34.6f, 34.6f, 34.6f, 34.6f)
        val colX = FloatArray(colW.size + 1)
        colX[0] = margin
        for (i in colW.indices) colX[i + 1] = colX[i] + colW[i]

        val rowsPerPage = 42
        var pageNum = 1
        var idx = 0

        while (idx < items.size || pageNum == 1) {
            val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create()
            val page = doc.startPage(pageInfo)
            val c = page.canvas

            // Header
            c.drawText("TOUR DE TERRAIN 70/30 — PAGE DE MESURES", margin, 30f, pTitle)
            val metaLine = "Poste : ${meta.poste.ifBlank { "____________" }}   |   Nom : ${meta.nom.ifBlank { "____________" }}   |   Semaine : ${weekData.weekKey}   |   Souligné = Orange   |   Entouré = Rouge"
            c.drawText(metaLine, margin, 43f, pSub)

            // Table Header Row 1 (Days)
            var y = 52f
            val h1 = 14f
            val h2 = 13f
            pFill.color = Color.rgb(26, 42, 62)
            c.drawRect(colX[0], y, colX[colW.size], y + h1 + h2, pFill)

            c.drawText("N°", colX[0] + 4f, y + 16f, pHead)
            c.drawText("Catégorie", colX[1] + 4f, y + 16f, pHead)
            c.drawText("Faits Observables à MESURER", colX[2] + 4f, y + 16f, pHead)
            pFill.color = Color.rgb(217, 119, 6)
            c.drawRect(colX[3], y, colX[4], y + h1 + h2, pFill)
            c.drawText("Or.", colX[3] + 10f, y + 16f, pHead)
            pFill.color = Color.rgb(185, 28, 28)
            c.drawRect(colX[4], y, colX[5], y + h1 + h2, pFill)
            c.drawText("Rg.", colX[4] + 10f, y + 16f, pHead)

            for (d in 0 until 5) {
                val dx1 = colX[5 + d * 2]
                val dx2 = colX[5 + d * 2 + 2]
                c.drawText(DefaultCatalog.DAY_NAMES[d], dx1 + 18f, y + 10f, pHead)
                c.drawText("Act.", dx1 + 7f, y + h1 + 9f, pHead)
                c.drawText("Cst.", colX[5 + d * 2 + 1] + 7f, y + h1 + 9f, pHead)
                c.drawRect(dx1, y, dx2, y + h1, pBorder)
            }
            for (k in 0..colW.size) {
                c.drawLine(colX[k], y, colX[k], y + h1 + h2, pBorder)
            }
            y += h1 + h2

            val rowH = 11.2f
            var countOnPage = 0
            while (idx < items.size && countOnPage < rowsPerPage) {
                val it = items[idx]
                if (countOnPage % 2 == 1) {
                    pFill.color = Color.rgb(245, 247, 250)
                    c.drawRect(colX[0], y, colX[colW.size], y + rowH, pFill)
                }

                c.drawText(it.number.toString(), colX[0] + 4f, y + 8.3f, pCell)
                val shortCat = when {
                    it.category.contains("BUREAU", true) -> "BUREAU"
                    it.category.contains("INCONT", true) -> "INCONT."
                    it.category.contains("SPEC", true) -> "SPECIF."
                    else -> "VARIAB."
                }
                c.drawText(shortCat, colX[1] + 3f, y + 8.3f, pCell)
                val titleTrunc = if (it.title.length > 76) it.title.take(75) + "…" else it.title
                c.drawText(titleTrunc, colX[2] + 3f, y + 8.3f, pCell)
                c.drawText(it.orangeThreshold.take(8), colX[3] + 3f, y + 8.3f, pCell)
                c.drawText(it.redThreshold.take(8), colX[4] + 3f, y + 8.3f, pCell)

                for (d in 0 until 5) {
                    val entry = weekData.days[d][it.id] ?: DayEntry()
                    val status = ThresholdEvaluator.evaluate(it, entry)
                    val cxAct = colX[5 + d * 2]
                    val cxCst = colX[5 + d * 2 + 1]

                    drawPdfValue(c, entry.actions, status, cxAct, y, colW[5], rowH, pCell, pOrange, pRed, pRedCircle)
                    drawPdfValue(c, entry.constats, status, cxCst, y, colW[6], rowH, pCell, pOrange, pRed, pRedCircle)
                }

                c.drawRect(colX[0], y, colX[colW.size], y + rowH, pBorder)
                for (k in 1 until colW.size) {
                    c.drawLine(colX[k], y, colX[k], y + rowH, pBorder)
                }
                y += rowH
                idx++
                countOnPage++
            }

            // Draw totals at the bottom of the last measures page
            if (idx >= items.size) {
                val totH = 13.5f
                val labels = arrayOf(
                    "Total Corrections immédiates / Constats non corrigés (Lim: >10 / >20)",
                    "Nb total de points en zone Orange (Limite Orange : 9)",
                    "Nb total de points en zone Rouge / Durée du tour (min) (Limite Rouge : 1)"
                )
                for (rowIdx in 0 until 3) {
                    pFill.color = when (rowIdx) {
                        1 -> Color.rgb(255, 243, 224)
                        2 -> Color.rgb(255, 235, 238)
                        else -> Color.rgb(232, 240, 250)
                    }
                    c.drawRect(colX[0], y, colX[colW.size], y + totH, pFill)
                    c.drawText(labels[rowIdx], colX[0] + 5f, y + 9.8f, pCellBold)

                    for (d in 0 until 5) {
                        val stats = computeDayStats(items, weekData, d)
                        val dx1 = colX[5 + d * 2]
                        val text = when (rowIdx) {
                            0 -> "${stats.totalActions}  /  ${stats.totalConstats}"
                            1 -> "${stats.orangeCount}"
                            else -> "${stats.redCount}  /  ${weekData.durationsMin[d]} mn"
                        }
                        c.drawText(text, dx1 + 10f, y + 9.8f, pCellBold)
                        c.drawLine(dx1, y, dx1, y + totH, pBorder)
                    }
                    c.drawRect(colX[0], y, colX[colW.size], y + totH, pBorder)
                    y += totH
                }
            }

            doc.finishPage(page)
            pageNum++
            if (idx >= items.size) break
        }

        // Comments & Parcours Page
        val commPageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create()
        val commPage = doc.startPage(commPageInfo)
        val cc = commPage.canvas
        cc.drawText("TOUR DE TERRAIN 70/30 — COMMENTAIRES & PARCOURS (${weekData.weekKey})", margin, 32f, pTitle)
        cc.drawText("Vert : Mémo   |   Jaune : À (re)vérifier   |   Orange : Sujet rituel   |   Rouge /!\\ : Urgence / Arrêt immédiat", margin, 46f, pSub)

        var cy = 64f
        for (d in 0 until 5) {
            pFill.color = Color.rgb(235, 240, 247)
            cc.drawRect(margin, cy, pageW - margin, cy + 16f, pFill)
            cc.drawRect(margin, cy, pageW - margin, cy + 16f, pBorder)
            cc.drawText("${DefaultCatalog.DAY_NAMES[d]} (Durée : ${weekData.durationsMin[d]} mn)", margin + 6f, cy + 11.5f, pCellBold)
            cy += 20f

            val dayNotes = weekData.comments[d]
            if (dayNotes.isEmpty()) {
                cc.drawText("— Aucun commentaire saisi", margin + 10f, cy + 8f, pSub)
                cy += 18f
            } else {
                for (note in dayNotes) {
                    val tag = when (note.color) {
                        "YELLOW" -> "[JAUNE - À VÉRIFIER]"
                        "ORANGE" -> "[ORANGE - RITUEL]"
                        "RED" -> "[ROUGE /!\\ URGENCE]"
                        else -> "[VERT - MÉMO]"
                    }
                    val line = "$tag (${note.time}) ${note.text}"
                    cc.drawText(line.take(140), margin + 10f, cy + 8f, if (note.color == "RED") pRed else pCell)
                    cy += 13f
                    if (cy > pageH - 80f) break
                }
                cy += 6f
            }
        }

        if (meta.parcours.isNotBlank() && cy < pageH - 40f) {
            cy += 8f
            pFill.color = Color.rgb(235, 240, 247)
            cc.drawRect(margin, cy, pageW - margin, cy + 16f, pFill)
            cc.drawText("PARCOURS DU TOUR DE TERRAIN", margin + 6f, cy + 11.5f, pCellBold)
            cy += 24f
            cc.drawText(meta.parcours.take(160), margin + 8f, cy, pCell)
        }

        doc.finishPage(commPage)
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
    }

    private fun drawPdfValue(
        canvas: android.graphics.Canvas,
        value: Int,
        status: String,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        pNormal: Paint,
        pOrange: Paint,
        pRed: Paint,
        pCircle: Paint
    ) {
        if (value <= 0) return
        val txt = value.toString()
        val tx = x + (w - pNormal.measureText(txt)) / 2f
        val ty = y + h * 0.74f
        when (status) {
            ThresholdEvaluator.STATUS_RED -> {
                canvas.drawText(txt, tx, ty, pRed)
                canvas.drawOval(x + 6f, y + 1.2f, x + w - 6f, y + h - 1.2f, pCircle)
            }
            ThresholdEvaluator.STATUS_ORANGE -> {
                canvas.drawText(txt, tx, ty, pOrange)
            }
            else -> {
                canvas.drawText(txt, tx, ty, pNormal)
            }
        }
    }

    // ==================== 2. REAL EXCEL (.XLSX) GENERATOR (PURE KOTLIN OPENXML) ====================
    private fun writeXlsx(
        outFile: File,
        meta: SheetMeta,
        items: List<MeasureItem>,
        weekData: WeekData
    ) {
        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            fun putEntry(name: String, content: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }

            putEntry(
                "[Content_Types].xml",
                "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
                    "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">" +
                    "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" +
                    "<Default Extension=\"xml\" ContentType=\"application/xml\"/>" +
                    "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>" +
                    "<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>" +
                    "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>" +
                    "<Override PartName=\"/xl/worksheets/sheet2.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>" +
                    "<Override PartName=\"/xl/worksheets/sheet3.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>" +
                    "</Types>"
            )

            putEntry(
                "_rels/.rels",
                "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
                    "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
                    "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>" +
                    "</Relationships>"
            )

            putEntry(
                "xl/workbook.xml",
                "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
                    "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">" +
                    "<sheets>" +
                    "<sheet name=\"Tour Terrain\" sheetId=\"1\" r:id=\"rId1\"/>" +
                    "<sheet name=\"Commentaires\" sheetId=\"2\" r:id=\"rId2\"/>" +
                    "<sheet name=\"Parcours\" sheetId=\"3\" r:id=\"rId3\"/>" +
                    "</sheets></workbook>"
            )

            putEntry(
                "xl/_rels/workbook.xml.rels",
                "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
                    "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
                    "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/>" +
                    "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet2.xml\"/>" +
                    "<Relationship Id=\"rId3\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet3.xml\"/>" +
                    "<Relationship Id=\"rId4\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>" +
                    "</Relationships>"
            )

            // Styles: 0=default, 1=header dark blue, 2=orange underlined, 3=red bold box, 4=total row, 5=title
            putEntry(
                "xl/styles.xml",
                "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
                    "<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">" +
                    "<fonts count=\"5\">" +
                    "<font><sz val=\"10\"/><name val=\"Calibri\"/></font>" +
                    "<font><b/><sz val=\"10\"/><color rgb=\"FFFFFFFF\"/><name val=\"Calibri\"/></font>" +
                    "<font><b/><u/><sz val=\"10\"/><color rgb=\"FFB45309\"/><name val=\"Calibri\"/></font>" +
                    "<font><b/><sz val=\"10\"/><color rgb=\"FFB91C1C\"/><name val=\"Calibri\"/></font>" +
                    "<font><b/><sz val=\"11\"/><color rgb=\"FF1E293B\"/><name val=\"Calibri\"/></font>" +
                    "</fonts>" +
                    "<fills count=\"6\">" +
                    "<fill><patternFill patternType=\"none\"/></fill>" +
                    "<fill><patternFill patternType=\"gray125\"/></fill>" +
                    "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FF1A2A3E\"/></patternFill></fill>" +
                    "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFFFEDD5\"/></patternFill></fill>" +
                    "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFFEE2E2\"/></patternFill></fill>" +
                    "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFE2E8F0\"/></patternFill></fill>" +
                    "</fills>" +
                    "<borders count=\"2\">" +
                    "<border><left/><right/><top/><bottom/><diagonal/></border>" +
                    "<border><left style=\"thin\"><color rgb=\"FFCBD5E1\"/></left><right style=\"thin\"><color rgb=\"FFCBD5E1\"/></right><top style=\"thin\"><color rgb=\"FFCBD5E1\"/></top><bottom style=\"thin\"><color rgb=\"FFCBD5E1\"/></bottom><diagonal/></border>" +
                    "</borders>" +
                    "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>" +
                    "<cellXfs count=\"6\">" +
                    "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\"/>" +
                    "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"2\" borderId=\"1\" xfId=\"0\"/>" +
                    "<xf numFmtId=\"0\" fontId=\"2\" fillId=\"3\" borderId=\"1\" xfId=\"0\"/>" +
                    "<xf numFmtId=\"0\" fontId=\"3\" fillId=\"4\" borderId=\"1\" xfId=\"0\"/>" +
                    "<xf numFmtId=\"0\" fontId=\"4\" fillId=\"5\" borderId=\"1\" xfId=\"0\"/>" +
                    "<xf numFmtId=\"0\" fontId=\"4\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>" +
                    "</cellXfs>" +
                    "</styleSheet>"
            )

            // Sheet 1: Tour Terrain
            val s1 = StringBuilder()
            s1.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
            s1.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">")
            s1.append("<cols>")
            s1.append("<col min=\"1\" max=\"1\" width=\"6\" customWidth=\"1\"/>")
            s1.append("<col min=\"2\" max=\"2\" width=\"20\" customWidth=\"1\"/>")
            s1.append("<col min=\"3\" max=\"3\" width=\"56\" customWidth=\"1\"/>")
            s1.append("<col min=\"4\" max=\"5\" width=\"12\" customWidth=\"1\"/>")
            s1.append("<col min=\"6\" max=\"17\" width=\"11\" customWidth=\"1\"/>")
            s1.append("</cols><sheetData>")

            // Rows 1-3: Metadata
            s1.append(xmlRow(1, listOf(xmlStr("A1", "Tour de terrain 70/30 - Page de Mesures", 5))))
            s1.append(xmlRow(2, listOf(
                xmlStr("A2", "Poste :", 4), xmlStr("B2", meta.poste, 0),
                xmlStr("C2", "Nom : ${meta.nom}", 0), xmlStr("D2", "Semaine :", 4), xmlStr("E2", weekData.weekKey, 0)
            )))
            s1.append(xmlRow(4, listOf(
                xmlStr("A4", "N°", 1), xmlStr("B4", "Catégorie", 1), xmlStr("C4", "Faits Observables à MESURER", 1),
                xmlStr("D4", "Seuil Orange", 1), xmlStr("E4", "Seuil Rouge", 1),
                xmlStr("F4", "Lun Act.", 1), xmlStr("G4", "Lun Cst.", 1),
                xmlStr("H4", "Mar Act.", 1), xmlStr("I4", "Mar Cst.", 1),
                xmlStr("J4", "Mer Act.", 1), xmlStr("K4", "Mer Cst.", 1),
                xmlStr("L4", "Jeu Act.", 1), xmlStr("M4", "Jeu Cst.", 1),
                xmlStr("N4", "Ven Act.", 1), xmlStr("O4", "Ven Cst.", 1),
                xmlStr("P4", "Tot. Act.", 1), xmlStr("Q4", "Tot. Cst.", 1)
            )))

            val dayCols = arrayOf("F" to "G", "H" to "I", "J" to "K", "L" to "M", "N" to "O")
            var rowIdx = 5
            for (it in items) {
                val cells = mutableListOf<String>()
                cells.add(xmlNum("A$rowIdx", it.number, 0))
                cells.add(xmlStr("B$rowIdx", it.category, 0))
                cells.add(xmlStr("C$rowIdx", it.title, 0))
                cells.add(xmlStr("D$rowIdx", it.orangeThreshold, 0))
                cells.add(xmlStr("E$rowIdx", it.redThreshold, 0))
                var totA = 0
                var totC = 0
                for (d in 0 until 5) {
                    val entry = weekData.days[d][it.id] ?: DayEntry()
                    val st = ThresholdEvaluator.evaluate(it, entry)
                    val style = when (st) {
                        ThresholdEvaluator.STATUS_RED -> 3
                        ThresholdEvaluator.STATUS_ORANGE -> 2
                        else -> 0
                    }
                    cells.add(xmlNum("${dayCols[d].first}$rowIdx", entry.actions, style))
                    cells.add(xmlNum("${dayCols[d].second}$rowIdx", entry.constats, style))
                    totA += entry.actions
                    totC += entry.constats
                }
                cells.add(xmlNum("P$rowIdx", totA, 4))
                cells.add(xmlNum("Q$rowIdx", totC, 4))
                s1.append(xmlRow(rowIdx, cells))
                rowIdx++
            }

            // Summary rows
            val lastDataRow = rowIdx - 1
            val totCells = mutableListOf(xmlStr("C$rowIdx", "Nb total Corrections immédiates / Constats sans action", 4))
            for (d in 0 until 5) {
                val stats = computeDayStats(items, weekData, d)
                totCells.add(xmlNum("${dayCols[d].first}$rowIdx", stats.totalActions, 4))
                totCells.add(xmlNum("${dayCols[d].second}$rowIdx", stats.totalConstats, 4))
            }
            s1.append(xmlRow(rowIdx, totCells))
            rowIdx++

            val orCells = mutableListOf(xmlStr("C$rowIdx", "Nb total de points en zone Orange (Limite : 9)", 2))
            for (d in 0 until 5) {
                val stats = computeDayStats(items, weekData, d)
                orCells.add(xmlNum("${dayCols[d].first}$rowIdx", stats.orangeCount, 2))
            }
            s1.append(xmlRow(rowIdx, orCells))
            rowIdx++

            val rdCells = mutableListOf(xmlStr("C$rowIdx", "Nb total de points en zone Rouge (Limite : 1)", 3))
            for (d in 0 until 5) {
                val stats = computeDayStats(items, weekData, d)
                rdCells.add(xmlNum("${dayCols[d].first}$rowIdx", stats.redCount, 3))
            }
            s1.append(xmlRow(rowIdx, rdCells))
            rowIdx++

            val durCells = mutableListOf(xmlStr("C$rowIdx", "Durée du tour de terrain (minutes)", 4))
            for (d in 0 until 5) {
                durCells.add(xmlNum("${dayCols[d].first}$rowIdx", weekData.durationsMin[d], 4))
            }
            s1.append(xmlRow(rowIdx, durCells))

            // Keep compiler happy about lastDataRow
            if (lastDataRow < 0) s1.append("")
            s1.append("</sheetData></worksheet>")
            putEntry("xl/worksheets/sheet1.xml", s1.toString())

            // Sheet 2: Commentaires
            val s2 = StringBuilder()
            s2.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
            s2.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">")
            s2.append("<cols><col min=\"1\" max=\"1\" width=\"14\" customWidth=\"1\"/><col min=\"2\" max=\"2\" width=\"20\" customWidth=\"1\"/><col min=\"3\" max=\"3\" width=\"10\" customWidth=\"1\"/><col min=\"4\" max=\"4\" width=\"75\" customWidth=\"1\"/></cols><sheetData>")
            s2.append(xmlRow(1, listOf(xmlStr("A1", "Tour de terrain 70/30 - Commentaires (${weekData.weekKey})", 5))))
            s2.append(xmlRow(3, listOf(xmlStr("A3", "Jour", 1), xmlStr("B3", "Code couleur", 1), xmlStr("C3", "Heure", 1), xmlStr("D3", "Commentaire", 1))))
            var cr = 4
            for (d in 0 until 5) {
                for (note in weekData.comments[d]) {
                    val st = when (note.color) {
                        "RED" -> 3
                        "ORANGE", "YELLOW" -> 2
                        else -> 0
                    }
                    s2.append(xmlRow(cr, listOf(
                        xmlStr("A$cr", DefaultCatalog.DAY_NAMES[d], 0),
                        xmlStr("B$cr", note.color, st),
                        xmlStr("C$cr", note.time, 0),
                        xmlStr("D$cr", note.text, 0)
                    )))
                    cr++
                }
            }
            s2.append("</sheetData></worksheet>")
            putEntry("xl/worksheets/sheet2.xml", s2.toString())

            // Sheet 3: Parcours
            val s3 = StringBuilder()
            s3.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
            s3.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">")
            s3.append("<cols><col min=\"1\" max=\"1\" width=\"24\" customWidth=\"1\"/><col min=\"2\" max=\"2\" width=\"70\" customWidth=\"1\"/></cols><sheetData>")
            s3.append(xmlRow(1, listOf(xmlStr("A1", "Tour de terrain 70/30 - Parcours", 5))))
            s3.append(xmlRow(3, listOf(xmlStr("A3", "Intitulé de Poste", 4), xmlStr("B3", meta.poste, 0))))
            s3.append(xmlRow(4, listOf(xmlStr("A4", "Nom", 4), xmlStr("B4", meta.nom, 0))))
            s3.append(xmlRow(5, listOf(xmlStr("A5", "Semaine", 4), xmlStr("B5", weekData.weekKey, 0))))
            s3.append(xmlRow(6, listOf(xmlStr("A6", "Parcours", 4), xmlStr("B6", meta.parcours, 0))))
            s3.append("</sheetData></worksheet>")
            putEntry("xl/worksheets/sheet3.xml", s3.toString())
        }
    }

    private fun xmlEscape(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun xmlStr(ref: String, value: String, style: Int): String =
        "<c r=\"$ref\" t=\"inlineStr\" s=\"$style\"><is><t>${xmlEscape(value)}</t></is></c>"

    private fun xmlNum(ref: String, value: Int, style: Int): String =
        "<c r=\"$ref\" s=\"$style\"><v>$value</v></c>"

    private fun xmlRow(index: Int, cells: List<String>): String =
        "<row r=\"$index\">${cells.joinToString("")}</row>"

    // ==================== 3. CSV GENERATOR (FRENCH EXCEL ';' + UTF-8 BOM) ====================
    private fun writeCsv(
        outFile: File,
        meta: SheetMeta,
        items: List<MeasureItem>,
        weekData: WeekData
    ) {
        val sb = StringBuilder()
        sb.append("\uFEFF")
        sb.append("Semaine;Poste;Nom;N°;Catégorie;Pilier;Intitulé;Seuil Orange;Seuil Rouge;Lun_Act;Lun_Cst;Mar_Act;Mar_Cst;Mer_Act;Mer_Cst;Jeu_Act;Jeu_Cst;Ven_Act;Ven_Cst;Total_Act;Total_Cst\r\n")
        for (it in items) {
            val cols = mutableListOf(
                csvSafe(weekData.weekKey),
                csvSafe(meta.poste),
                csvSafe(meta.nom),
                it.number.toString(),
                csvSafe(it.category),
                csvSafe(it.pillar),
                csvSafe(it.title),
                csvSafe(it.orangeThreshold),
                csvSafe(it.redThreshold)
            )
            var totA = 0
            var totC = 0
            for (d in 0 until 5) {
                val e = weekData.days[d][it.id] ?: DayEntry()
                cols.add(e.actions.toString())
                cols.add(e.constats.toString())
                totA += e.actions
                totC += e.constats
            }
            cols.add(totA.toString())
            cols.add(totC.toString())
            sb.append(cols.joinToString(";")).append("\r\n")
        }
        FileOutputStream(outFile).use { it.write(sb.toString().toByteArray(Charsets.UTF_8)) }
    }

    private fun csvSafe(s: String): String {
        val cleaned = s.replace("\r", " ").replace("\n", " ").replace("\"", "\"\"")
        return "\"$cleaned\""
    }

    // ==================== 4. EMAIL, PRINT & SAVE TO DOWNLOADS ====================
    fun buildEmailIntent(
        context: Context,
        meta: SheetMeta,
        items: List<MeasureItem>,
        weekData: WeekData,
        bundle: ExportBundle
    ): Intent {
        val authority = "${context.packageName}.fileprovider"
        val uris = arrayListOf<Uri>(
            FileProvider.getUriForFile(context, authority, bundle.pdfFile),
            FileProvider.getUriForFile(context, authority, bundle.xlsxFile),
            FileProvider.getUriForFile(context, authority, bundle.csvFile)
        )

        val body = buildWeeklyTextSummary(meta, items, weekData)
        return Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "*/*"
            if (meta.defaultEmail.isNotBlank()) {
                putExtra(Intent.EXTRA_EMAIL, arrayOf(meta.defaultEmail.trim()))
            }
            putExtra(
                Intent.EXTRA_SUBJECT,
                "Tour de terrain 70/30 - ${weekData.weekKey}${if (meta.nom.isNotBlank()) " - ${meta.nom}" else ""}"
            )
            putExtra(Intent.EXTRA_TEXT, body)
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun printPdf(context: Context, pdfFile: File, jobName: String) {
        val pm = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        val attrs = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4.asLandscape())
            .build()
        pm.print(jobName, adapter, attrs)
    }

    fun saveBundleToDownloads(context: Context, bundle: ExportBundle): String {
        val targets = listOf(
            Triple(bundle.pdfFile, "application/pdf", bundle.pdfFile.name),
            Triple(bundle.xlsxFile, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", bundle.xlsxFile.name),
            Triple(bundle.csvFile, "text/csv", bundle.csvFile.name)
        )
        for ((file, mime, displayName) in targets) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, displayName)
                    put(MediaStore.Downloads.MIME_TYPE, mime)
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/TourTerrain7030")
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        FileInputStream(file).use { inp -> inp.copyTo(out) }
                    }
                }
            } else {
                val outDir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "TourTerrain7030"
                ).apply { mkdirs() }
                file.copyTo(File(outDir, displayName), overwrite = true)
            }
        }
        return "Téléchargements/TourTerrain7030/"
    }

    data class DayStats(
        val totalActions: Int,
        val totalConstats: Int,
        val orangeCount: Int,
        val redCount: Int
    )

    fun computeDayStats(items: List<MeasureItem>, weekData: WeekData, dayIdx: Int): DayStats {
        var totA = 0
        var totC = 0
        var orCount = 0
        var rdCount = 0
        val dayMap = weekData.days[dayIdx]
        for (it in items) {
            val entry = dayMap[it.id] ?: continue
            totA += entry.actions
            totC += entry.constats
            when (ThresholdEvaluator.evaluate(it, entry)) {
                ThresholdEvaluator.STATUS_ORANGE -> orCount++
                ThresholdEvaluator.STATUS_RED -> rdCount++
            }
        }
        return DayStats(totA, totC, orCount, rdCount)
    }

    fun buildWeeklyTextSummary(meta: SheetMeta, items: List<MeasureItem>, weekData: WeekData): String {
        val sb = StringBuilder()
        sb.append("Tour de terrain 70/30 — ${weekData.weekKey}\n")
        if (meta.poste.isNotBlank()) sb.append("Poste : ${meta.poste}\n")
        if (meta.nom.isNotBlank()) sb.append("Nom : ${meta.nom}\n")
        sb.append("\nJour      | Act | Cst | Or | Rg | Durée\n")
        sb.append("----------+-----+-----+----+----+------\n")
        var wA = 0; var wC = 0; var wO = 0; var wR = 0; var wD = 0
        for (d in 0 until 5) {
            val st = computeDayStats(items, weekData, d)
            val dur = weekData.durationsMin[d]
            wA += st.totalActions; wC += st.totalConstats; wO += st.orangeCount; wR += st.redCount; wD += dur
            sb.append(String.format("%-9s | %3d | %3d | %2d | %2d | %3dm\n",
                DefaultCatalog.DAY_NAMES[d], st.totalActions, st.totalConstats, st.orangeCount, st.redCount, dur))
        }
        sb.append("----------+-----+-----+----+----+------\n")
        sb.append(String.format("%-9s | %3d | %3d | %2d | %2d | %3dm\n", "TOTAL", wA, wC, wO, wR, wD))
        sb.append("\nPièces jointes : PDF imprimable A4 + Classeur Excel (.xlsx) + CSV.")
        return sb.toString()
    }
}
