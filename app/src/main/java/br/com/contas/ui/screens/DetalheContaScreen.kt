package br.com.contas.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.contas.ContasViewModel
import br.com.contas.data.TipoConta
import br.com.contas.ui.formatarData
import br.com.contas.ui.formatarMoeda
import br.com.contas.ui.theme.Laranja
import br.com.contas.ui.theme.Vermelho
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetalheContaScreen(vm: ContasViewModel, contaId: Long, onEditar: () -> Unit, onVoltar: () -> Unit) {
    val conta by vm.conta(contaId).collectAsStateWithLifecycle(initialValue = null)
    val parcelas by vm.parcelasDaConta(contaId).collectAsStateWithLifecycle(initialValue = emptyList())
    var confirmarExclusao by remember { mutableStateOf(false) }
    val hoje = LocalDate.now().toEpochDay()

    val c = conta ?: return

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(c.nome) },
                navigationIcon = { IconButton(onClick = onVoltar) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
                actions = {
                    IconButton(onClick = onEditar) { Icon(Icons.Filled.Edit, "Editar") }
                    IconButton(onClick = { confirmarExclusao = true }) { Icon(Icons.Filled.Delete, "Excluir") }
                }
            )
        }
    ) { inner ->
        val pagas = parcelas.count { it.pago }
        val totalPago = parcelas.filter { it.pago }.sumOf { it.valor }
        val totalGeral = parcelas.sumOf { it.valor }

        LazyColumn(
            Modifier.padding(inner),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BolinhaCategoria(c.categoria, c.cor, 52.dp)
                            Spacer(Modifier.width(14.dp))
                            Column {
                                Text(c.nome, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    "${c.categoria} • ${c.tipo.rotulo} • vence dia ${c.diaVencimento}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Info("Valor", formatarMoeda(c.valorParcela))
                            if (c.tipo == TipoConta.RECORRENTE) Info("Pago até hoje", formatarMoeda(totalPago))
                            else Info("Total", formatarMoeda(totalGeral))
                            Info("Lembrete", "${c.lembreteDiasAntes} dia(s) antes")
                        }
                        if (c.tipo != TipoConta.RECORRENTE) {
                            Spacer(Modifier.height(12.dp))
                            val prog = if (parcelas.isEmpty()) 0f else pagas.toFloat() / parcelas.size
                            LinearProgressIndicator(progress = { prog }, modifier = Modifier.fillMaxWidth())
                            Text(
                                "$pagas de ${parcelas.size} parcelas pagas • restam ${formatarMoeda(totalGeral - totalPago)}",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                        if (c.observacao.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text(c.observacao, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            item {
                Text("Parcelas / vencimentos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            items(parcelas, key = { it.id }) { p ->
                val atrasada = !p.pago && p.vencimento < hoje
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = p.pago, onCheckedChange = { vm.alternarPago(p) })
                        Column(Modifier.weight(1f)) {
                            Text(
                                (if (c.tipo == TipoConta.PARCELADA) "Parcela ${p.numero}/${c.numeroParcelas} • " else "") +
                                    formatarData(p.vencimento),
                                fontWeight = FontWeight.Medium,
                                textDecoration = if (p.pago) TextDecoration.LineThrough else null
                            )
                            Text(
                                when {
                                    p.pago -> "Pago em ${p.dataPagamento?.let { formatarData(it) } ?: "-"}"
                                    atrasada -> "Atrasada"
                                    p.vencimento == hoje -> "Vence hoje"
                                    else -> "Pendente"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    p.pago -> MaterialTheme.colorScheme.primary
                                    atrasada -> Vermelho
                                    p.vencimento == hoje -> Laranja
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        Text(formatarMoeda(p.valor), fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 8.dp))
                    }
                }
            }
        }
    }

    if (confirmarExclusao) AlertDialog(
        onDismissRequest = { confirmarExclusao = false },
        title = { Text("Excluir conta?") },
        text = { Text("\"${c.nome}\" e todas as suas parcelas serão removidas. Essa ação não pode ser desfeita.") },
        confirmButton = {
            TextButton(onClick = { confirmarExclusao = false; vm.excluir(c); onVoltar() }) {
                Text("Excluir", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = { confirmarExclusao = false }) { Text("Cancelar") } }
    )
}

@Composable
private fun Info(titulo: String, valor: String) {
    Column {
        Text(titulo, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valor, fontWeight = FontWeight.SemiBold)
    }
}
