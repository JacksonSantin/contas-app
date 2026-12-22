package br.com.contas.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import br.com.contas.ResultadoBackup
import java.time.LocalDate
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.contas.ContasViewModel
import br.com.contas.atualizacao.Atualizador

@Composable
fun AjustesScreen(vm: ContasViewModel) {
    val contexto = LocalContext.current
    val versaoInstalada = remember {
        runCatching { Atualizador.infoInstalada(contexto) }.getOrNull()
    }
    val ativas by vm.notificacoesAtivas.collectAsStateWithLifecycle()
    val hora by vm.horaNotificacao.collectAsStateWithLifecycle()
    var horaSlider by remember { mutableFloatStateOf(hora.toFloat()) }
    LaunchedEffect(hora) { horaSlider = hora.toFloat() }

    val resultadoBackup by vm.backup.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(resultadoBackup) {
        when (val r = resultadoBackup) {
            is ResultadoBackup.Ok -> snackbar.showSnackbar(r.mensagem)
            is ResultadoBackup.Erro -> snackbar.showSnackbar(r.mensagem)
            null -> {}
        }
        if (resultadoBackup != null) vm.limparResultadoBackup()
    }

    val exportar = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let(vm::exportarBackup)
    }
    val importar = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(vm::importarBackup)
    }
    var confirmarImportar by remember { mutableStateOf(false) }
    if (confirmarImportar) {
        AlertDialog(
            onDismissRequest = { confirmarImportar = false },
            title = { Text("Restaurar backup?") },
            text = { Text("Todas as contas e parcelas atuais serão substituídas pelas do arquivo de backup. Essa ação não pode ser desfeita.") },
            confirmButton = {
                Button(onClick = { confirmarImportar = false; importar.launch(arrayOf("application/json", "application/octet-stream", "text/plain", "*/*")) }) { Text("Restaurar") }
            },
            dismissButton = { TextButton(onClick = { confirmarImportar = false }) { Text("Cancelar") } }
        )
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { inner ->
    Column(
        Modifier.padding(inner).verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Ajustes", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Backup, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Backup dos dados", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Salve um arquivo com todas as contas e parcelas. Use antes de reinstalar ou trocar de celular.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { exportar.launch("minhas-contas-backup-${LocalDate.now()}.json") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Upload, null); Spacer(Modifier.width(6.dp)); Text("Exportar")
                    }
                    OutlinedButton(onClick = { confirmarImportar = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Download, null); Spacer(Modifier.width(6.dp)); Text("Restaurar")
                    }
                }
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Notifications, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Lembretes de vencimento", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Aviso diário das contas que vencem em breve e das atrasadas",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = ativas, onCheckedChange = vm::setNotificacoes)
                }
                Spacer(Modifier.height(16.dp))
                Text("Horário do aviso: ${String.format(java.util.Locale.ROOT, "%02d:00", horaSlider.toInt())}", fontWeight = FontWeight.Medium)
                Slider(
                    value = horaSlider,
                    onValueChange = { horaSlider = it },
                    onValueChangeFinished = { vm.setHora(horaSlider.toInt()) },
                    valueRange = 0f..23f, steps = 22, enabled = ativas
                )
                OutlinedButton(onClick = vm::testarNotificacao, modifier = Modifier.fillMaxWidth()) {
                    Text("Testar notificação")
                }
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Como funcionam os lembretes", fontWeight = FontWeight.SemiBold)
                Text(
                    "• Cada conta tem seu próprio prazo de aviso (ex.: 3 dias antes).\n" +
                        "• Todo dia, no horário escolhido, o app verifica suas contas e envia uma notificação para cada vencimento próximo ou atrasado.\n" +
                        "• Marque a conta como paga para parar os avisos daquele mês.\n" +
                        "• Se o celular tiver economia de bateria agressiva, libere o app nas configurações do sistema.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        AtualizacoesCard()

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Minhas Contas", fontWeight = FontWeight.SemiBold)
                val versao = buildString {
                    append("Versão ")
                    append(versaoInstalada?.versionName?.ifBlank { "1.2.2" } ?: "1.2.2")
                    versaoInstalada?.let { append(" (build ${it.versionCode})") }
                    append(" • dados salvos apenas no aparelho")
                }
                Text(versao, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    }
}
