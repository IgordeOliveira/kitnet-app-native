package com.igoroliveiradev.consumo.share

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.igoroliveiradev.consumo.domain.summary.MonthSummary
import java.io.File
import java.io.IOException

/**
 * Arquivo do PDF e intent de compartilhamento (spec `month-summary-sharing`, design decisão 5).
 *
 * O PDF vai para `cacheDir/shared/resumo-AAAA-MM.pdf`, exposto pelo `FileProvider` declarado no
 * manifesto com authority `${applicationId}.fileprovider` e caminhos em `res/xml/file_paths.xml`.
 */
object ShareLauncher {

    /** Subpasta de `cacheDir` exposta pelo FileProvider. */
    const val SHARED_DIR = "shared"

    const val PDF_MIME_TYPE = "application/pdf"

    /** Authority do FileProvider: `${applicationId}.fileprovider`. */
    fun authority(context: Context): String = "${context.packageName}.fileprovider"

    /** `cacheDir/shared/resumo-AAAA-MM.pdf`. */
    fun pdfFile(context: Context, summary: MonthSummary): File =
        File(File(context.cacheDir, SHARED_DIR), summary.fileName)

    /**
     * Renderiza [summary] e grava em [pdfFile], substituindo um arquivo anterior de mesmo nome.
     * Bloqueante: chame fora da main thread. Grava num temporário e renomeia, para um PDF
     * anterior nunca ficar pela metade se a renderização falhar.
     */
    fun writePdf(context: Context, summary: MonthSummary): File {
        val target = pdfFile(context, summary)
        val dir = target.parentFile ?: throw IOException("Pasta inválida para ${target.name}")
        if (!dir.isDirectory && !dir.mkdirs()) throw IOException("Não foi possível criar a pasta do PDF.")
        val temp = File(dir, "${target.name}.tmp")
        try {
            temp.outputStream().use { MonthSummaryPdfRenderer.render(context, summary, it) }
            if (target.exists() && !target.delete()) throw IOException("Não foi possível substituir ${target.name}.")
            if (!temp.renameTo(target)) throw IOException("Não foi possível salvar ${target.name}.")
        } finally {
            temp.delete()
        }
        return target
    }

    /** URI `content://` do [file] pelo FileProvider. */
    fun uriFor(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, authority(context), file)

    /**
     * Chooser do Android para enviar [file] como `application/pdf` com o título [title]
     * ("Compartilhar Março 2026"). Se [context] não for uma Activity, o chooser abre numa nova task.
     */
    fun chooserIntent(context: Context, file: File, title: String): Intent {
        val uri = uriFor(context, file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = PDF_MIME_TYPE
            putExtra(Intent.EXTRA_STREAM, uri)
            // ClipData propaga a permissão de leitura pelo chooser e dá a prévia do arquivo.
            clipData = ClipData.newUri(context.contentResolver, file.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(send, title).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context.findActivity() == null) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    /** Abre [chooser] a partir da Activity de [context], se houver. Chame na main thread. */
    fun launch(context: Context, chooser: Intent) {
        (context.findActivity() ?: context).startActivity(chooser)
    }

    internal fun Context.findActivity(): Activity? {
        var current: Context? = this
        while (current is ContextWrapper) {
            if (current is Activity) return current
            current = current.baseContext
        }
        return null
    }
}
