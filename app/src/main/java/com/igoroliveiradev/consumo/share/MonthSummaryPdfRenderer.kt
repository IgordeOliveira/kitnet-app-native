package com.igoroliveiradev.consumo.share

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.TextPaint
import androidx.annotation.ColorInt
import androidx.core.content.res.ResourcesCompat
import com.igoroliveiradev.consumo.R
import com.igoroliveiradev.consumo.domain.format.PT_BR
import com.igoroliveiradev.consumo.domain.model.UtilityType
import com.igoroliveiradev.consumo.domain.summary.AmountRow
import com.igoroliveiradev.consumo.domain.summary.MeasurementRow
import com.igoroliveiradev.consumo.domain.summary.MonthSummary
import com.igoroliveiradev.consumo.domain.summary.UtilitySummary
import java.io.OutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Desenha o "Demonstrativo de Rateio" ([MonthSummary]) numa página A4 de PDF (design, decisão 5).
 *
 * Porta do layout de `kitnetapp/src/utils/shareMonthSummaryHtml.ts` e de
 * `examples/resumo-exemplo.pdf`: as medidas abaixo são as do CSS original, em px CSS, e a página é
 * escalada por 0,75 (1 px CSS = 0,75 pt, como o Chromium imprime o HTML). Assim 595 × 842 pt
 * correspondem a 793,3 × 1122,7 px CSS. O renderer só desenha os textos já formatados do resumo.
 */
object MonthSummaryPdfRenderer {

    /** Largura da página A4 em pontos. */
    const val PAGE_WIDTH = 595

    /** Altura da página A4 em pontos. */
    const val PAGE_HEIGHT = 842

    /** Escreve o PDF de uma página de [summary] em [output] (não fecha o stream). Use fora da main thread. */
    fun render(context: Context, summary: MonthSummary, output: OutputStream) {
        val fonts = PdfFonts.load(context)
        val document = PdfDocument()
        try {
            val page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create())
            page.canvas.scale(PX_TO_PT, PX_TO_PT)
            PageDrawer(page.canvas, fonts).draw(summary)
            document.finishPage(page)
            document.writeTo(output)
        } finally {
            document.close()
        }
    }

    private const val PX_TO_PT = 0.75f
}

/** Fonte Inter de `res/font` nos pesos usados; cai para a sans-serif do sistema se não carregar. */
private class PdfFonts(
    val regular: Typeface,
    val medium: Typeface,
    val semibold: Typeface,
    val bold: Typeface,
) {
    companion object {
        @Volatile
        private var cached: PdfFonts? = null

        fun load(context: Context): PdfFonts = cached ?: PdfFonts(
            regular = font(context, R.font.inter_regular, 400),
            medium = font(context, R.font.inter_medium, 500),
            semibold = font(context, R.font.inter_semibold, 600),
            bold = font(context, R.font.inter_bold, 700),
        ).also { cached = it }

        private fun font(context: Context, id: Int, weight: Int): Typeface =
            runCatching { ResourcesCompat.getFont(context, id) }.getOrNull()
                ?: Typeface.create(Typeface.SANS_SERIF, weight, false)
    }
}

/** Estilo de texto no sentido do CSS: tamanho e altura de linha em px CSS, espaçamento em em. */
private class TextStyle(
    val size: Float,
    val typeface: Typeface,
    @ColorInt val color: Int,
    val letterSpacing: Float = 0f,
    val uppercase: Boolean = false,
    /** `line-height: 1.4` do `body` original. */
    val lineHeight: Float = size * 1.4f,
) {
    val paint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        textSize = size
        typeface = this@TextStyle.typeface
        color = this@TextStyle.color
        letterSpacing = this@TextStyle.letterSpacing
    }

    fun transform(text: String): String = if (uppercase) text.uppercase(PT_BR) else text

    fun width(text: String): Float = paint.measureText(transform(text))

    /** Baseline de uma linha de altura [lineHeight] que começa em [top] (meio-leading do CSS). */
    fun baseline(top: Float): Float {
        val fm = paint.fontMetrics
        return top + (lineHeight - (fm.descent - fm.ascent)) / 2f - fm.ascent
    }
}

private class PageDrawer(private val canvas: Canvas, fonts: PdfFonts) {

    // Cores do CSS original.
    private val ink = Color.parseColor("#1A2B3D")
    private val cream = Color.parseColor("#FFF3C4")
    private val contentBg = Color.parseColor("#F6F9FC")
    private val border = Color.parseColor("#E2EAF2")
    private val rowBorder = Color.parseColor("#F0F4F8")
    private val headerBg = Color.parseColor("#FAFBFD")
    private val muted = Color.parseColor("#6B8299")
    private val labelColor = Color.parseColor("#4A5F73")
    private val hintColor = Color.parseColor("#9BB5CE")
    private val energyAccent = Color.parseColor("#D4A106")
    private val waterAccent = Color.parseColor("#1A73C7")

    private fun white(alpha: Float) = Color.argb((alpha * 255).roundToInt(), 255, 255, 255)

    // Tipografia (`font-weight: 800` do original usa Inter 700, o peso mais forte em res/font).
    private val h1 = TextStyle(18f, fonts.bold, Color.WHITE, letterSpacing = 0.02f, uppercase = true)
    private val competence = TextStyle(14f, fonts.semibold, cream)
    private val meta = TextStyle(10f, fonts.regular, white(0.7f), lineHeight = 15f)
    private val desc = TextStyle(11f, fonts.regular, white(0.85f))
    private val billTitle = TextStyle(13f, fonts.bold, Color.BLACK, letterSpacing = 0.04f, uppercase = true)
    private val billTotal = TextStyle(12f, fonts.bold, ink)
    private val blockTitle = TextStyle(9f, fonts.bold, muted, letterSpacing = 0.08f, uppercase = true)
    private val label = TextStyle(11f, fonts.regular, labelColor)
    private val hint = TextStyle(9f, fonts.regular, hintColor)
    private val value = TextStyle(11f, fonts.medium, ink)
    private val valueStrong = TextStyle(11f, fonts.bold, ink)
    private val th = TextStyle(9f, fonts.bold, muted, letterSpacing = 0.06f, uppercase = true)
    private val money = TextStyle(11f, fonts.semibold, ink)
    private val totalLabel = TextStyle(11f, fonts.bold, ink)
    private val totalMoney = TextStyle(12f, fonts.bold, ink)
    private val payableTitle = TextStyle(11f, fonts.bold, cream, letterSpacing = 0.08f, uppercase = true)
    private val payableTh = TextStyle(9f, fonts.bold, white(0.6f), letterSpacing = 0.06f, uppercase = true)
    private val payableLabel = TextStyle(11f, fonts.regular, white(0.85f))
    private val payableMoney = TextStyle(11f, fonts.semibold, Color.WHITE)
    private val grandLabel = TextStyle(11f, fonts.bold, cream, letterSpacing = 0.06f, uppercase = true)
    private val grandMoney = TextStyle(14f, fonts.bold, Color.WHITE)
    private val note = TextStyle(10f, fonts.regular, white(0.65f))

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1f }

    private val pageWidth = MonthSummaryPdfRenderer.PAGE_WIDTH / 0.75f
    private val pageHeight = MonthSummaryPdfRenderer.PAGE_HEIGHT / 0.75f

    /** `padding: 0 22px` do cabeçalho e do conteúdo. */
    private val pageLeft = 22f
    private val pageRight = pageWidth - 22f

    fun draw(summary: MonthSummary) {
        val headerBottom = drawHeader(summary)
        rect(0f, headerBottom, pageWidth, pageHeight, contentBg)

        var y = headerBottom + 14f
        for (section in summary.sections) {
            val accent = if (section.type == UtilityType.ENERGY) energyAccent else waterAccent
            y = drawBillSection(section, accent, y) + 10f
        }
        drawPayable(summary, y + 2f)
    }

    // --- Cabeçalho escuro ---------------------------------------------------------------------

    private fun drawHeader(summary: MonthSummary): Float {
        val descLines = wrap(summary.description, desc, 420f)
        val topBlock = max(h1.lineHeight + 4f + competence.lineHeight, meta.lineHeight * 2)
        val height = 18f + topBlock + 8f + descLines.size * desc.lineHeight + 16f
        rect(0f, 0f, pageWidth, height, ink)

        var y = 18f
        text(h1, summary.title, pageLeft, h1.baseline(y))
        text(meta, summary.issuedLabel, pageRight, meta.baseline(y), Paint.Align.RIGHT)
        text(meta, summary.referenceLabel, pageRight, meta.baseline(y + meta.lineHeight), Paint.Align.RIGHT)
        y += h1.lineHeight + 4f
        text(competence, summary.competenceLabel, pageLeft, competence.baseline(y))

        y = 18f + topBlock + 8f
        for (line in descLines) {
            text(desc, line, pageLeft, desc.baseline(y))
            y += desc.lineHeight
        }
        return height
    }

    // --- Seção de uma conta -------------------------------------------------------------------

    private val infoRowHeight get() = 3f + label.lineHeight + 3f
    private val chargeRowHeight get() = 5f + label.lineHeight + 5f + 1f
    private val chargeTotalRowHeight get() = 8f + totalMoney.lineHeight + 5f
    private val blockTitleHeight get() = blockTitle.lineHeight + 6f
    private val chargesHeaderHeight get() = th.lineHeight + 6f + 1f

    private fun drawBillSection(section: UtilitySummary, accent: Int, top: Float): Float {
        val left = pageLeft
        val right = pageRight
        val barHeight = 10f + billTitle.lineHeight + 10f
        val readingsHeight = blockTitleHeight + section.measurementRows.size * infoRowHeight + 10f + 1f + 10f
        val chargesHeight = blockTitleHeight + chargesHeaderHeight +
            section.chargeRows.count { !it.isTotal } * chargeRowHeight +
            section.chargeRows.count { it.isTotal } * chargeTotalRowHeight
        val height = 1f + barHeight + 2f + 10f + readingsHeight + chargesHeight + 12f + 1f
        val bottom = top + height

        // Cartão branco com borda e cantos de 8 px; a barra do título é recortada pelos cantos.
        val card = RectF(left, top, right, bottom)
        fill.color = Color.WHITE
        canvas.drawRoundRect(card, 8f, 8f, fill)
        canvas.save()
        canvas.clipPath(Path().apply { addRoundRect(card, 8f, 8f, Path.Direction.CW) })
        rect(left, top, right, top + 1f + barHeight, headerBg)
        rect(left, top + 1f + barHeight, right, top + 1f + barHeight + 2f, accent)
        canvas.restore()
        stroke.color = border
        stroke.pathEffect = null
        canvas.drawRoundRect(RectF(left + 0.5f, top + 0.5f, right - 0.5f, bottom - 0.5f), 7.5f, 7.5f, stroke)

        val innerLeft = left + 1f + 14f
        val innerRight = right - 1f - 14f
        val barTop = top + 1f + 10f
        // `.bill-header` alinha ao centro: título 13 px e "Conta" 12 px em linhas de alturas diferentes.
        text(billTitle, section.label, innerLeft, billTitle.baseline(barTop), color = accent)
        text(
            billTotal, section.accountLabel, innerRight,
            billTotal.baseline(barTop + (billTitle.lineHeight - billTotal.lineHeight) / 2f), Paint.Align.RIGHT,
        )

        // Medição e consumo
        var y = top + 1f + barHeight + 2f + 10f
        text(blockTitle, section.measurementTitle, innerLeft, blockTitle.baseline(y))
        y += blockTitleHeight
        for (row in section.measurementRows) {
            drawMeasurementRow(row, innerLeft, innerRight, y + 3f)
            y += infoRowHeight
        }
        y += 10f
        stroke.color = border
        stroke.pathEffect = DashPathEffect(floatArrayOf(3f, 3f), 0f)
        canvas.drawLine(innerLeft, y + 0.5f, innerRight, y + 0.5f, stroke)
        stroke.pathEffect = null
        y += 1f + 10f

        // Rateio do valor: colunas Kitnet e Casa com 22% da largura cada, alinhadas à direita.
        val kitnetRight = innerRight - (innerRight - innerLeft) * 0.22f
        text(blockTitle, section.chargesTitle, innerLeft, blockTitle.baseline(y))
        y += blockTitleHeight
        val columns = section.chargesColumns
        text(th, columns.description, innerLeft, th.baseline(y))
        text(th, columns.kitnet, kitnetRight, th.baseline(y), Paint.Align.RIGHT)
        text(th, columns.house, innerRight, th.baseline(y), Paint.Align.RIGHT)
        y += th.lineHeight + 6f
        rect(innerLeft, y, innerRight, y + 1f, border)
        y += 1f
        for (row in section.chargeRows) {
            y = drawChargeRow(row, innerLeft, kitnetRight, innerRight, y)
        }
        return bottom
    }

    private fun drawMeasurementRow(row: MeasurementRow, left: Float, right: Float, top: Float) {
        drawLabelWithHint(row.label, row.hint, label, left, label.baseline(top))
        val baseline = value.baseline(top)
        val suffix = row.valueSuffix
        if (suffix == null) {
            text(value, row.value, right, baseline, Paint.Align.RIGHT)
        } else {
            // "**20%** do consumo total": valor em negrito seguido do sufixo em peso normal.
            text(value, suffix, right, baseline, Paint.Align.RIGHT)
            text(valueStrong, row.value, right - value.width(suffix), baseline, Paint.Align.RIGHT)
        }
    }

    private fun drawChargeRow(row: AmountRow, left: Float, kitnetRight: Float, right: Float, top: Float): Float {
        if (row.isTotal) {
            val cellTop = top + 8f
            drawLabelWithHint(row.label, row.hint, totalLabel, left, totalLabel.baseline(cellTop))
            text(totalMoney, row.kitnet, kitnetRight, totalMoney.baseline(cellTop), Paint.Align.RIGHT)
            text(totalMoney, row.house, right, totalMoney.baseline(cellTop), Paint.Align.RIGHT)
            return top + chargeTotalRowHeight
        }
        val cellTop = top + 5f
        drawLabelWithHint(row.label, row.hint, label, left, label.baseline(cellTop))
        text(money, row.kitnet, kitnetRight, money.baseline(cellTop), Paint.Align.RIGHT)
        text(money, row.house, right, money.baseline(cellTop), Paint.Align.RIGHT)
        val bottom = top + chargeRowHeight
        rect(left, bottom - 1f, right, bottom, rowBorder)
        return bottom
    }

    /** Rótulo seguido de um espaço e do texto auxiliar menor (`<span class="hint">`). */
    private fun drawLabelWithHint(text: String, hintText: String?, style: TextStyle, x: Float, baseline: Float) {
        text(style, text, x, baseline)
        if (hintText != null) {
            text(hint, hintText, x + style.width("$text "), baseline)
        }
    }

    // --- Bloco escuro "Resumo do mês — valores a pagar" ----------------------------------------

    private fun drawPayable(summary: MonthSummary, top: Float) {
        val payable = summary.payable
        val left = pageLeft
        val right = pageRight
        val innerLeft = left + 16f
        val innerRight = right - 16f
        val rowHeight = 7f + payableLabel.lineHeight + 7f + 1f
        val totalContent = max(grandMoney.lineHeight, grandLabel.lineHeight)
        val totalHeight = 10f + totalContent + 7f
        val noteLines = wrap(payable.footnote, note, innerRight - innerLeft)
        val height = 14f + payableTitle.lineHeight + 10f + payableTh.lineHeight + 8f + 1f +
            payable.rows.size * rowHeight + totalHeight +
            10f + 1f + 10f + noteLines.size * note.lineHeight + 14f

        fill.color = ink
        canvas.drawRoundRect(RectF(left, top, right, top + height), 8f, 8f, fill)

        // Colunas Kitnet e Casa com 28% da largura cada.
        val kitnetRight = innerRight - (innerRight - innerLeft) * 0.28f
        var y = top + 14f
        text(payableTitle, payable.title, innerLeft, payableTitle.baseline(y))
        y += payableTitle.lineHeight + 10f
        text(payableTh, payable.columns.description, innerLeft, payableTh.baseline(y))
        text(payableTh, payable.columns.kitnet, kitnetRight, payableTh.baseline(y), Paint.Align.RIGHT)
        text(payableTh, payable.columns.house, innerRight, payableTh.baseline(y), Paint.Align.RIGHT)
        y += payableTh.lineHeight + 8f
        rect(innerLeft, y, innerRight, y + 1f, white(0.15f))
        y += 1f

        for (row in payable.rows) {
            val cellTop = y + 7f
            text(payableLabel, row.label, innerLeft, payableLabel.baseline(cellTop))
            text(payableMoney, row.kitnet, kitnetRight, payableMoney.baseline(cellTop), Paint.Align.RIGHT)
            text(payableMoney, row.house, innerRight, payableMoney.baseline(cellTop), Paint.Align.RIGHT)
            y += rowHeight
            rect(innerLeft, y - 1f, innerRight, y, white(0.08f))
        }

        // "Total do mês": células centralizadas verticalmente (padrão das tabelas HTML).
        val contentTop = y + 10f
        val labelTop = contentTop + (totalContent - grandLabel.lineHeight) / 2f
        val moneyTop = contentTop + (totalContent - grandMoney.lineHeight) / 2f
        text(grandLabel, payable.total.label, innerLeft, grandLabel.baseline(labelTop))
        text(grandMoney, payable.total.kitnet, kitnetRight, grandMoney.baseline(moneyTop), Paint.Align.RIGHT)
        text(grandMoney, payable.total.house, innerRight, grandMoney.baseline(moneyTop), Paint.Align.RIGHT)
        y += totalHeight

        y += 10f
        rect(innerLeft, y, innerRight, y + 1f, white(0.15f))
        y += 1f + 10f
        val center = (innerLeft + innerRight) / 2f
        for (line in noteLines) {
            text(note, line, center, note.baseline(y), Paint.Align.CENTER)
            y += note.lineHeight
        }
    }

    // --- Primitivas ---------------------------------------------------------------------------

    private fun rect(left: Float, top: Float, right: Float, bottom: Float, @ColorInt color: Int) {
        fill.color = color
        canvas.drawRect(left, top, right, bottom, fill)
    }

    private fun text(
        style: TextStyle,
        text: String,
        x: Float,
        baseline: Float,
        align: Paint.Align = Paint.Align.LEFT,
        @ColorInt color: Int = style.color,
    ) {
        val paint = style.paint
        paint.textAlign = align
        paint.color = color
        canvas.drawText(style.transform(text), x, baseline, paint)
    }

    /** Quebra [text] em linhas de até [maxWidth] px, por palavras. */
    private fun wrap(text: String, style: TextStyle, maxWidth: Float): List<String> {
        val lines = mutableListOf<String>()
        var current = ""
        for (word in text.split(' ').filter { it.isNotEmpty() }) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (current.isNotEmpty() && style.width(candidate) > maxWidth) {
                lines += current
                current = word
            } else {
                current = candidate
            }
        }
        if (current.isNotEmpty()) lines += current
        return lines
    }
}
