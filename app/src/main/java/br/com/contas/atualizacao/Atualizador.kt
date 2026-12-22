package br.com.contas.atualizacao

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.content.pm.SigningInfo
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Atualização dentro do app: consulta a última release do GitHub, baixa o APK
 * assinado, confere pacote/versão/assinatura e abre o instalador do Android.
 */
object Atualizador {

    const val REPO = "JacksonSantin/contas-app"
    const val API_RELEASE = "https://api.github.com/repos/$REPO/releases/latest"
    const val PAGINA_RELEASES = "https://github.com/$REPO/releases"

    private const val MAX_BYTES = 120L * 1024L * 1024L
    private const val APK_NAME = "ContasApp-update.apk"

    data class InfoInstalada(
        val versionName: String,
        val versionCode: Long,
        val canInstall: Boolean,
        val packageName: String
    )

    data class ReleaseApp(
        val tag: String,
        val versionName: String,
        val build: Long,
        val title: String,
        val notes: String,
        val apkName: String?,
        val apkUrl: String?,
        val size: Long?,
        val publishedAt: String?,
        val htmlUrl: String?
    )

    data class ProgressoDownload(
        val progresso: Int,
        val recebidos: Long,
        val total: Long
    )

    sealed class ResultadoInstalacao {
        data object Instalando : ResultadoInstalacao()
        data object PermissaoNecessaria : ResultadoInstalacao()
    }

    class ErroAtualizacao(val codigo: String) : Exception(codigo)

    fun infoInstalada(context: Context): InfoInstalada {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        return InfoInstalada(
            versionName = info.versionName ?: "",
            versionCode = PackageInfoCompat.getLongVersionCode(info),
            canInstall = podeInstalar(context),
            packageName = context.packageName
        )
    }

    fun podeInstalar(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }

    /** "v1.2.2-build.7" -> versionName "1.2.2" e build 7. */
    fun parseTag(tag: String): Pair<String, Long>? {
        val m = Regex("^v?(\\d+(?:\\.\\d+)*)-build\\.(\\d+)$", RegexOption.IGNORE_CASE)
            .find(tag.trim()) ?: return null
        val build = m.groupValues[2].toLongOrNull() ?: return null
        if (build <= 0) return null
        return m.groupValues[1] to build
    }

    fun parseRelease(payload: JSONObject): ReleaseApp? {
        if (payload.optBoolean("draft", false)) return null
        val tag = payload.optString("tag_name", "")
        val parsed = parseTag(tag) ?: return null
        val assets = payload.optJSONArray("assets")
        var apk: JSONObject? = null
        var alternativa: JSONObject? = null
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val a = assets.optJSONObject(i) ?: continue
                val nome = a.optString("name", "")
                val url = a.optString("browser_download_url", "")
                if (!nome.lowercase().endsWith(".apk") || url.isBlank()) continue
                if (alternativa == null) alternativa = a
                if (nome.lowercase().startsWith("contasapp")) {
                    apk = a
                    break
                }
            }
        }
        val escolhido = apk ?: alternativa
        return ReleaseApp(
            tag = tag,
            versionName = parsed.first,
            build = parsed.second,
            title = payload.optString("name", "").trim().ifEmpty { tag },
            notes = payload.optString("body", "").trim(),
            apkName = escolhido?.optString("name")?.takeIf { it.isNotBlank() },
            apkUrl = escolhido?.optString("browser_download_url")?.takeIf { it.isNotBlank() },
            size = escolhido?.optLong("size")?.takeIf { it > 0 },
            publishedAt = payload.optString("published_at").takeIf { it.isNotBlank() },
            htmlUrl = payload.optString("html_url").takeIf { it.isNotBlank() }
        )
    }

    suspend fun buscarUltimaRelease(): ReleaseApp = withContext(Dispatchers.IO) {
        val conn = (URL(API_RELEASE).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 30000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "ContasApp-Updater")
        }
        try {
            val code = conn.responseCode
            if (code == 404) throw ErroAtualizacao("no_release")
            if (code == 403 || code == 429) {
                val restante = conn.getHeaderField("x-ratelimit-remaining")
                if (restante == "0" || code == 429) throw ErroAtualizacao("rate_limit")
                throw ErroAtualizacao("http")
            }
            if (code != 200) throw ErroAtualizacao("http")
            val texto = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = try {
                JSONObject(texto)
            } catch (e: Exception) {
                throw ErroAtualizacao("invalid_data")
            }
            parseRelease(json) ?: throw ErroAtualizacao("invalid_data")
        } catch (e: ErroAtualizacao) {
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw ErroAtualizacao("network")
        } finally {
            conn.disconnect()
        }
    }

    fun mensagemErro(codigo: String): String = when (codigo) {
        "network" -> "Sem conexão com o GitHub. Verifique sua internet e tente de novo."
        "rate_limit" -> "O GitHub limitou as consultas por agora. Tente novamente em alguns minutos."
        "http" -> "O GitHub respondeu com erro. Tente novamente em instantes."
        "no_release" -> "Ainda não há nenhuma versão publicada no GitHub."
        "invalid_data" -> "A resposta do GitHub não parece uma versão válida do app."
        "signature_mismatch" -> "O APK baixado tem uma assinatura diferente deste app. Instale apenas versões oficiais."
        "not_newer" -> "O arquivo baixado não é mais novo que a versão já instalada."
        "invalid" -> "O arquivo de atualização baixado é inválido. Tente novamente."
        "invalid_url" -> "Endereço de download inválido."
        "storage_failed" -> "Não foi possível salvar o download no aparelho. Libere espaço e tente de novo."
        "settings_failed" -> "Não foi possível abrir as configurações do Android. Abra manualmente: Configurações › Apps › Acesso especial."
        "install_failed" -> "Não foi possível abrir o instalador do Android. Tente novamente."
        else -> "Não foi possível concluir a atualização. Tente novamente."
    }

    suspend fun baixarEInstalar(
        context: Context,
        release: ReleaseApp,
        onProgress: (ProgressoDownload) -> Unit = {}
    ): ResultadoInstalacao {
        val url = release.apkUrl ?: throw ErroAtualizacao("invalid")
        if (!url.startsWith("https://")) throw ErroAtualizacao("invalid_url")

        val dir = File(context.cacheDir, "updates")
        if (!dir.exists() && !dir.mkdirs()) throw ErroAtualizacao("storage_failed")
        val out = File(dir, APK_NAME)

        val cacheValido = withContext(Dispatchers.IO) { out.exists() && validarApk(context, out) == null }
        if (cacheValido) {
            withContext(Dispatchers.Main) {
                onProgress(ProgressoDownload(100, out.length(), out.length()))
            }
        } else {
            withContext(Dispatchers.IO) { if (out.exists()) out.delete() }
            val erro = baixar(url, out, onProgress)
            if (erro != null) {
                withContext(Dispatchers.IO) { out.delete() }
                throw ErroAtualizacao(erro)
            }
            val validacao = withContext(Dispatchers.IO) { validarApk(context, out) }
            if (validacao != null) {
                withContext(Dispatchers.IO) { out.delete() }
                throw ErroAtualizacao(validacao)
            }
        }

        if (!podeInstalar(context)) return ResultadoInstalacao.PermissaoNecessaria

        try {
            val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", out)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            throw ErroAtualizacao("install_failed")
        }
        return ResultadoInstalacao.Instalando
    }

    fun abrirPermissaoInstalacao(context: Context) {
        try {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:" + context.packageName)
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            try {
                val fallback = Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
            } catch (e2: Exception) {
                throw ErroAtualizacao("settings_failed")
            }
        }
    }

    private suspend fun baixar(
        url: String,
        out: File,
        onProgress: (ProgressoDownload) -> Unit
    ): String? = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            var u = URL(url)
            for (hop in 0 until 6) {
                val atual = (u.openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = 20000
                    readTimeout = 30000
                    setRequestProperty("User-Agent", "ContasApp-Updater")
                    setRequestProperty("Accept", "application/octet-stream")
                }
                conn = atual
                val code = atual.responseCode
                if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                    val loc = atual.getHeaderField("Location")
                    atual.disconnect()
                    if (loc.isNullOrBlank()) return@withContext "http"
                    u = URL(u, loc)
                    if (!u.protocol.equals("https", ignoreCase = true)) return@withContext "http"
                    continue
                }
                if (code != 200) {
                    atual.disconnect()
                    return@withContext "http"
                }
                val total = atual.contentLengthLong
                if (total > MAX_BYTES) {
                    atual.disconnect()
                    return@withContext "invalid"
                }
                var recebidos = 0L
                var ultimoAviso = 0L
                val buf = ByteArray(64 * 1024)
                atual.inputStream.use { input ->
                    FileOutputStream(out).use { fos ->
                        while (true) {
                            val lidos = input.read(buf)
                            if (lidos <= 0) break
                            recebidos += lidos
                            if (recebidos > MAX_BYTES) {
                                return@withContext "invalid"
                            }
                            fos.write(buf, 0, lidos)
                            val agora = SystemClock.uptimeMillis()
                            if (agora - ultimoAviso >= 150) {
                                ultimoAviso = agora
                                val pct = if (total > 0) minOf(99L, recebidos * 100 / total).toInt() else 0
                                withContext(Dispatchers.Main) {
                                    onProgress(ProgressoDownload(pct, recebidos, total))
                                }
                            }
                        }
                        fos.flush()
                    }
                }
                withContext(Dispatchers.Main) {
                    onProgress(ProgressoDownload(100, recebidos, if (total > 0) total else recebidos))
                }
                return@withContext null
            }
            "http"
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            "network"
        } finally {
            conn?.disconnect()
        }
    }

    @Suppress("DEPRECATION")
    private fun flagsAssinatura(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            PackageManager.GET_SIGNATURES
        }

    @Suppress("DEPRECATION")
    private fun signerSha256(info: PackageInfo): ByteArray? {
        val sigs: Array<Signature>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val si: SigningInfo? = info.signingInfo
            when {
                si == null -> null
                si.hasMultipleSigners() -> si.apkContentsSigners
                else -> si.signingCertificateHistory
            }
        } else {
            info.signatures
        }
        val primeira = sigs?.firstOrNull() ?: return null
        return MessageDigest.getInstance("SHA-256").digest(primeira.toByteArray())
    }

    /** Confere se o arquivo é o nosso APK, mais novo e assinado com a mesma chave. */
    @Suppress("DEPRECATION")
    private fun validarApk(context: Context, file: File): String? {
        return try {
            val pm = context.packageManager
            val flags = flagsAssinatura()
            val arquivo = pm.getPackageArchiveInfo(file.absolutePath, flags) ?: return "invalid"
            if (arquivo.packageName != context.packageName) return "invalid"
            val atual = pm.getPackageInfo(context.packageName, flags)
            if (PackageInfoCompat.getLongVersionCode(arquivo) <= PackageInfoCompat.getLongVersionCode(atual)) {
                return "not_newer"
            }
            val assinaturaArquivo = signerSha256(arquivo)
            val assinaturaAtual = signerSha256(atual)
            if (assinaturaArquivo == null || assinaturaAtual == null ||
                !assinaturaArquivo.contentEquals(assinaturaAtual)
            ) {
                return "signature_mismatch"
            }
            null
        } catch (e: Exception) {
            "invalid"
        }
    }
}
