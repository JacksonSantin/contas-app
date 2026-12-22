package br.com.contas.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import br.com.contas.atualizacao.Atualizador
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class MensagemAtualizacao(val ok: Boolean, val texto: String)

private fun formatarTamanho(bytes: Long?): String {
    if (bytes == null || bytes <= 0) return ""
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) {
        String.format(Locale.ROOT, "%.1f MB", mb).replace('.', ',')
    } else {
        "${maxOf(1, (bytes / 1024).toInt())} KB"
    }
}

private fun formatarData(iso: String?): String {
    if (iso.isNullOrBlank()) return ""
    return try {
        Instant.parse(iso)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
    } catch (e: Exception) {
        ""
    }
}

@Composable
fun AtualizacoesCard() {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val escopo = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var info by remember { mutableStateOf<Atualizador.InfoInstalada?>(null) }
    var release by remember { mutableStateOf<Atualizador.ReleaseApp?>(null) }
    var verificando by remember { mutableStateOf(false) }
    var instalando by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }
    var progresso by remember { mutableStateOf<Atualizador.ProgressoDownload?>(null) }
    var mensagem by remember { mutableStateOf<MensagemAtualizacao?>(null) }
    var permissaoPendente by remember { mutableStateOf(false) }

    fun verificar() {
        if (verificando || instalando) return
        verificando = true
        erro = null
        escopo.launch {
            try {
                val infoAtual = Atualizador.infoInstalada(context)
                info = infoAtual
                release = Atualizador.buscarUltimaRelease()
            } catch (e: Atualizador.ErroAtualizacao) {
                erro = e.codigo
            } catch (e: Exception) {
                erro = "unknown"
            } finally {
                verificando = false
            }
        }
    }

    LaunchedEffect(Unit) {
        info = Atualizador.infoInstalada(context)
        verificar()
    }

    // Ao voltar da tela de permissões do Android, atualiza se já pode instalar.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val infoAtual = Atualizador.infoInstalada(context)
                info = infoAtual
                if (permissaoPendente && infoAtual.canInstall) {
                    permissaoPendente = false
                    mensagem = MensagemAtualizacao(true, "Permissão liberada. Toque em instalar para concluir.")
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val infoAtual = info
    val r = release
    val haAtualizacao = infoAtual != null && r != null && r.build > infoAtual.versionCode

    val onInstalar: () -> Unit = {
        val alvo = r
        if (alvo != null && alvo.apkUrl != null && !instalando) {
            instalando = true
            mensagem = null
            erro = null
            progresso = Atualizador.ProgressoDownload(0, 0, 0)
            escopo.launch {
                try {
                    val resultado = Atualizador.baixarEInstalar(context, alvo) { p ->
                        progresso = p
                    }
                    if (resultado is Atualizador.ResultadoInstalacao.PermissaoNecessaria) {
                        permissaoPendente = true
                        mensagem = MensagemAtualizacao(
                            false,
                            "O Android precisa da sua permissão para instalar apps desconhecidos a partir do Minhas Contas."
                        )
                    } else {
                        permissaoPendente = false
                        mensagem = MensagemAtualizacao(
                            true,
                            "Download concluído e verificado. Siga as instruções do Android para instalar a nova versão."
                        )
                    }
                } catch (e: Atualizador.ErroAtualizacao) {
                    erro = e.codigo
                } catch (e: Exception) {
                    erro = "unknown"
                } finally {
                    instalando = false
                    progresso = null
                }
            }
        }
    }

    val onPermissao: () -> Unit = {
        try {
            Atualizador.abrirPermissaoInstalacao(context)
        } catch (e: Atualizador.ErroAtualizacao) {
            erro = e.codigo
        }
    }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Download, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Atualizações", fontWeight = FontWeight.SemiBold)
                    Text(
                        "Baixe e instale a versão mais recente publicada no GitHub",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            infoAtual?.let {
                Text(
                    "Versão instalada: ${it.versionName} (build ${it.versionCode})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (verificando && r == null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("Verificando a versão mais recente no GitHub…", style = MaterialTheme.typography.bodySmall)
                }
            }

            erro?.let { codigo ->
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        Icons.Filled.Warning,
                        null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        Atualizador.mensagemErro(codigo),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            if (r != null && infoAtual != null) {
                if (!haAtualizacao && !verificando) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.CheckCircle,
                            null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Você está na versão mais recente (${r.tag}).",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                if (haAtualizacao) {
                    Text(
                        "Nova versão disponível: ${r.tag}",
                        fontWeight = FontWeight.Medium
                    )
                    val meta = listOf(formatarData(r.publishedAt), formatarTamanho(r.size))
                        .filter { it.isNotBlank() }
                        .joinToString(" · ")
                    if (meta.isNotBlank()) {
                        Text(
                            meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (r.notes.isNotBlank()) {
                        val notas = if (r.notes.length > 700) r.notes.take(700).trimEnd() + "…" else r.notes
                        Text(notas, style = MaterialTheme.typography.bodySmall)
                    }

                    progresso?.let { p ->
                        LinearProgressIndicator(
                            progress = { p.progresso / 100f },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            if (p.progresso >= 100) {
                                "Download concluído · verificando e abrindo o instalador…"
                            } else if (p.total > 0) {
                                "Baixando… ${p.progresso}% (${formatarTamanho(p.recebidos)} de ${formatarTamanho(p.total)})"
                            } else {
                                "Baixando… ${formatarTamanho(p.recebidos)}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (permissaoPendente || (infoAtual != null && !infoAtual.canInstall)) {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(
                                Icons.Filled.Warning,
                                null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Permita “instalar apps desconhecidos” para o Minhas Contas nas configurações do Android e volte para concluir.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    if (r.apkUrl == null) {
                        Text(
                            "A release mais recente ainda não tem um APK anexado.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onInstalar,
                            enabled = !instalando && r.apkUrl != null,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (instalando) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Baixando…")
                            } else {
                                Icon(Icons.Filled.Download, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (permissaoPendente || !infoAtual.canInstall) "Já permiti · instalar"
                                    else "Baixar e instalar"
                                )
                            }
                        }
                        if (permissaoPendente || !infoAtual.canInstall) {
                            OutlinedButton(onClick = onPermissao, enabled = !instalando) {
                                Text("Liberar permissão")
                            }
                        }
                    }
                }
            }

            mensagem?.let { m ->
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        if (m.ok) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                        null,
                        tint = if (m.ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(m.texto, style = MaterialTheme.typography.bodySmall)
                }
            }

            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = { verificar() },
                    enabled = !verificando && !instalando
                ) {
                    Icon(Icons.Filled.Refresh, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (verificando) "Verificando…" else "Verificar atualizações")
                }
                Spacer(Modifier.width(6.dp))
                TextButton(onClick = { uriHandler.openUri(Atualizador.PAGINA_RELEASES) }) {
                    Text("Ver no GitHub")
                }
            }

            Text(
                "O APK é baixado do GitHub e conferido pelo Android: só instala se a assinatura for a mesma deste app.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
