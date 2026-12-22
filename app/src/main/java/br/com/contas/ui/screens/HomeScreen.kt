package br.com.contas.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.contas.ContasViewModel
import br.com.contas.ResumoMes
import br.com.contas.VisaoGeral
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material3.LinearProgressIndicator
import br.com.contas.data.ParcelaComConta
import br.com.contas.data.TipoConta
import br.com.contas.ui.components.AnelProgresso
import br.com.contas.ui.formatarData
import br.com.contas.ui.formatarMoeda
import br.com.contas.ui.nomeMes
import br.com.contas.ui.theme.Laranja
import br.com.contas.ui.theme.Vermelho
import java.time.LocalDate

@Composable
fun HomeScreen(vm: ContasViewModel, onAbrirConta: (Long) -> Unit) {
    val resumo by vm.resumoMes.collectAsStateWithLifecycle()
    val geral by vm.visaoGeral.collectAsStateWithLifecycle()
    val hoje = LocalDate.now().toEpochDay()

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = vm::mesAnterior) { Icon(Icons.Filled.ChevronLeft, "Mês anterior") }
                Text(
                    nomeMes(resumo.mes),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                IconButton(onClick = vm::proximoMes) { Icon(Icons.Filled.ChevronRight, "Próximo mês") }
                IconButton(onClick = vm::irParaHoje) { Icon(Icons.Filled.Today, "Hoje") }
            }
        }
        item { CardResumo(resumo) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CardValor("Pendente", resumo.pendente, Laranja, Modifier.weight(1f))
                CardValor("Vencido", resumo.vencido, Vermelho, Modifier.weight(1f))
            }
        }
        item { CardAtrasadas(resumo.atrasadasValor, resumo.atrasadasQtd) }
        item { CardTotalGeral(geral) }
        item {
            Text(
                "Contas do mês (${resumo.qtdPagas}/${resumo.itens.size} pagas)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        if (resumo.itens.isEmpty()) {
            item {
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Filled.Inbox, null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.outline)
                    Spacer(Modifier.height(8.dp))
                    Text("Nenhuma conta neste mês", color = MaterialTheme.colorScheme.outline)
                    Text("Cadastre contas na aba Contas", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                }
            }
        }
        items(resumo.itens, key = { it.parcela.id }) { item ->
            ItemParcela(item, hoje, onToggle = { vm.alternarPago(item.parcela) }, onClick = { onAbrirConta(item.conta.id) })
        }
    }
}

@Composable
private fun CardResumo(r: ResumoMes) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Total do mês", color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f))
                Text(
                    formatarMoeda(r.total),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(Modifier.height(10.dp))
                Text("Pago", color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall)
                Text(formatarMoeda(r.pago), color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.SemiBold)
            }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                AnelProgresso(
                    r.progresso,
                    Modifier.size(110.dp).padding(10.dp),
                    texto = "${(r.progresso * 100).toInt()}%"
                )
            }
        }
    }
}

@Composable
private fun CardAtrasadas(valor: Double, qtd: Int) {
    val temAtraso = qtd > 0
    Card(
        Modifier.fillMaxWidth(),
        colors = if (temAtraso) CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
        else CardDefaults.cardColors()
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.Warning, null,
                tint = if (temAtraso) Vermelho else MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("Atrasadas", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    if (temAtraso) "$qtd parcela(s) em atraso, de qualquer mês" else "Nada em atraso 🎉",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                formatarMoeda(valor),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (temAtraso) Vermelho else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CardTotalGeral(g: VisaoGeral) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.AccountBalanceWallet, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Text("Total geral • quanto ainda devo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(10.dp))
            Text("Falta pagar (todas as parcelas)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                formatarMoeda(g.dividaRestante),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                "de ${formatarMoeda(g.dividaTotal)} no total • ${g.dividaParcelasRestantes} de ${g.dividaParcelasTotal} parcelas restantes • ${g.qtdContasDivida} conta(s)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(progress = { g.progresso }, modifier = Modifier.fillMaxWidth().height(6.dp))
            Text(
                "${(g.progresso * 100).toInt()}% quitado • já pago ${formatarMoeda(g.dividaPaga)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
            if (g.qtdContasMensais > 0) {
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        "+ ${g.qtdContasMensais} conta(s) mensal(is)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("${formatarMoeda(g.mensalPorMes)}/mês", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun CardValor(titulo: String, valor: Double, cor: Color, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(Modifier.padding(16.dp)) {
            Text(titulo, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(formatarMoeda(valor), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = cor)
        }
    }
}

@Composable
fun ItemParcela(item: ParcelaComConta, hoje: Long, onToggle: () -> Unit, onClick: () -> Unit) {
    val p = item.parcela
    val c = item.conta
    val atrasada = !p.pago && p.vencimento < hoje
    val diasRestantes = (p.vencimento - hoje).toInt()

    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            BolinhaCategoria(c.categoria, c.cor)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    c.nome, fontWeight = FontWeight.SemiBold,
                    textDecoration = if (p.pago) TextDecoration.LineThrough else null
                )
                val sub = buildString {
                    append("Vence ${formatarData(p.vencimento)}")
                    if (c.tipo == TipoConta.PARCELADA) append(" • ${p.numero}/${c.numeroParcelas}")
                }
                Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val (status, corStatus) = when {
                    p.pago -> "Pago em ${p.dataPagamento?.let { formatarData(it) } ?: "-"}" to MaterialTheme.colorScheme.primary
                    atrasada -> "Atrasada há ${-diasRestantes} dia(s)" to Vermelho
                    diasRestantes == 0 -> "Vence hoje" to Laranja
                    diasRestantes <= 3 -> "Vence em $diasRestantes dia(s)" to Laranja
                    else -> "Em dia" to MaterialTheme.colorScheme.onSurfaceVariant
                }
                Text(status, style = MaterialTheme.typography.labelSmall, color = corStatus, fontWeight = FontWeight.Medium)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(formatarMoeda(p.valor), fontWeight = FontWeight.Bold)
                AssistChip(
                    onClick = onToggle,
                    label = { Text(if (p.pago) "Pago" else "Pagar") },
                    leadingIcon = {
                        Icon(
                            if (p.pago) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked, null,
                            Modifier.size(18.dp)
                        )
                    },
                    colors = if (p.pago) AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        leadingIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ) else AssistChipDefaults.assistChipColors()
                )
            }
        }
    }
}
