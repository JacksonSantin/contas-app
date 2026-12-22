package br.com.contas.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.contas.ContasViewModel
import br.com.contas.data.CORES
import br.com.contas.data.ParcelaComConta
import br.com.contas.ui.components.AnelProgresso
import br.com.contas.ui.components.BarraMes
import br.com.contas.ui.components.Fatia
import br.com.contas.ui.components.GraficoBarras
import br.com.contas.ui.components.GraficoRosca
import br.com.contas.ui.formatarMoeda
import br.com.contas.ui.nomeMes
import br.com.contas.ui.theme.Laranja
import br.com.contas.ui.theme.Vermelho
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

private data class GrupoConta(
    val nome: String,
    val total: Double,
    val pago: Double,
    val pendente: Double,
    val qtdContas: Int,
    val qtdPagas: Int,
    val cor: Long,
    val categoria: String
)

private data class AcumuladorGrupo(
    val nome: String,
    var total: Double = 0.0,
    var pago: Double = 0.0,
    var pendente: Double = 0.0,
    val ids: MutableSet<Long> = mutableSetOf(),
    val idsPagas: MutableSet<Long> = mutableSetOf(),
    val cor: Long,
    val categoria: String
)

private fun normalizarNomeConta(nome: String): String =
    nome.trim().replace(Regex("\\s+"), " ").lowercase(Locale.ROOT)

private fun agruparContasDoMes(itens: List<ParcelaComConta>): List<GrupoConta> {
    val mapa = LinkedHashMap<String, AcumuladorGrupo>()
    itens.forEach { item ->
        val nome = item.conta.nome.trim().replace(Regex("\\s+"), " ").ifBlank { "Sem nome" }
        val chave = normalizarNomeConta(nome)
        val g = mapa.getOrPut(chave) {
            AcumuladorGrupo(
                nome = nome,
                cor = item.conta.cor,
                categoria = item.conta.categoria
            )
        }
        g.total += item.parcela.valor
        if (item.parcela.pago) {
            g.pago += item.parcela.valor
            g.idsPagas.add(item.conta.id)
        } else {
            g.pendente += item.parcela.valor
        }
        g.ids.add(item.conta.id)
    }
    return mapa.values
        .map { g ->
            GrupoConta(
                nome = g.nome,
                total = g.total,
                pago = g.pago,
                pendente = g.pendente,
                qtdContas = g.ids.size,
                qtdPagas = g.idsPagas.size,
                cor = g.cor,
                categoria = g.categoria
            )
        }
        .sortedWith(compareByDescending<GrupoConta> { it.total }.thenBy { normalizarNomeConta(it.nome) })
}

@Composable
fun GraficosScreen(vm: ContasViewModel) {
    val parcelas by vm.parcelas.collectAsStateWithLifecycle()
    val resumo by vm.resumoMes.collectAsStateWithLifecycle()
    val geral by vm.visaoGeral.collectAsStateWithLifecycle()

    val meses = (5 downTo 0).map { resumo.mes.minusMonths(it.toLong()) }
    val barras = meses.map { m ->
        val ps = parcelas.filter { YearMonth.from(LocalDate.ofEpochDay(it.parcela.vencimento)) == m }
        BarraMes(
            nomeMes(m, curto = true),
            ps.filter { it.parcela.pago }.sumOf { it.parcela.valor }.toFloat(),
            ps.filter { !it.parcela.pago }.sumOf { it.parcela.valor }.toFloat()
        )
    }

    val porCategoria = resumo.itens.groupBy { it.conta.categoria }
        .map { (cat, ps) -> cat to ps.sumOf { it.parcela.valor } }
        .sortedByDescending { it.second }
    val fatias = porCategoria.mapIndexed { i, (cat, v) -> Fatia(cat, v.toFloat(), Color(CORES[i % CORES.size])) }
    val centrosCategoria = if (fatias.size == 1) "1 categoria" else "${fatias.size} categorias"

    val mediaMensal = barras.map { it.pago + it.pendente }.filter { it > 0 }
        .let { if (it.isEmpty()) 0f else it.average().toFloat() }

    val grupos = agruparContasDoMes(resumo.itens)
    val mesTexto = nomeMes(resumo.mes)
    val pctPago = (resumo.progresso * 100).toInt()
    val pctPendente = if (resumo.total > 0) (resumo.pendente / resumo.total * 100).toInt() else 0
    val pctGeral = (geral.progresso * 100).toInt()
    val atrasoTexto = if (resumo.atrasadasQtd == 0) "Nada em atraso 🎉"
    else "${resumo.atrasadasQtd} ${if (resumo.atrasadasQtd == 1) "parcela" else "parcelas"} em atraso • todos os meses"

    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "RESUMO FINANCEIRO",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 0.9.sp
            )
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Gráficos", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            Icons.Filled.Today, null, Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            mesTexto,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
            Text(
                "Acompanhe seus gastos por período, categoria e conta em $mesTexto.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Resumo de $mesTexto",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            formatarMoeda(resumo.total),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${resumo.itens.size} ${if (resumo.itens.size == 1) "conta" else "contas"} no mês • " +
                                "${resumo.qtdPagas} ${if (resumo.qtdPagas == 1) "paga" else "pagas"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    AnelProgresso(resumo.progresso, Modifier.size(84.dp), texto = "$pctPago%")
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricaTile(
                        titulo = "Pago",
                        valor = formatarMoeda(resumo.pago),
                        corValor = MaterialTheme.colorScheme.primary,
                        sub = "$pctPago% do total do mês",
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    MetricaTile(
                        titulo = "Pendente",
                        valor = formatarMoeda(resumo.pendente),
                        corValor = Laranja,
                        sub = "$pctPendente% do total do mês",
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricaTile(
                        titulo = "Vencido no mês",
                        valor = formatarMoeda(resumo.vencido),
                        corValor = Vermelho,
                        sub = "ainda não pago após o vencimento",
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    MetricaTile(
                        titulo = "Atrasadas",
                        valor = formatarMoeda(resumo.atrasadasValor),
                        corValor = Vermelho,
                        sub = atrasoTexto,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                Text("Últimos 6 meses", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "Média mensal: ${formatarMoeda(mediaMensal.toDouble())} • valores pagos e pendentes em cada mês",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(16.dp))
                GraficoBarras(barras, Modifier.fillMaxWidth().height(200.dp))
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Legenda(MaterialTheme.colorScheme.primary, "Pago")
                    Legenda(MaterialTheme.colorScheme.tertiary, "Pendente")
                }
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Gastos por categoria", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Participação de cada categoria no total de $mesTexto",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TagPill(mesTexto)
                }
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    GraficoRosca(fatias, Modifier.size(136.dp), centro = centrosCategoria)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (fatias.isEmpty()) {
                            Text(
                                "Nenhuma despesa neste mês.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        fatias.forEach { f ->
                            val pct = if (resumo.total > 0) (f.valor / resumo.total * 100).toInt() else 0
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(10.dp).background(f.cor, CircleShape))
                                    Spacer(Modifier.width(7.dp))
                                    Text(
                                        f.rotulo,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        "${formatarMoeda(f.valor.toDouble())} • $pct%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { pct / 100f },
                                    modifier = Modifier.fillMaxWidth().height(4.dp),
                                    color = f.cor,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Gastos por conta", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Total de cada conta em $mesTexto, somando contas com o mesmo nome (ex.: compras na mesma loja).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TagPill("${grupos.size} ${if (grupos.size == 1) "grupo" else "grupos"}")
                }
                Spacer(Modifier.height(14.dp))
                if (grupos.isEmpty()) {
                    Text(
                        "Nenhuma conta cadastrada para $mesTexto.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        grupos.forEach { g -> GrupoContaItem(g, resumo.total) }
                    }
                }
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(38.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.AccountBalanceWallet, null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(11.dp))
                    Column {
                        Text("Visão geral • todas as contas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Soma das parcelas das contas únicas e parceladas cadastradas",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    "Falta pagar",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    formatarMoeda(geral.dividaRestante),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "de ${formatarMoeda(geral.dividaTotal)} em ${geral.dividaParcelasTotal} " +
                        "${if (geral.dividaParcelasTotal == 1) "parcela" else "parcelas"} • " +
                        "${geral.qtdContasDivida} ${if (geral.qtdContasDivida == 1) "conta" else "contas"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { geral.progresso },
                    modifier = Modifier.fillMaxWidth().height(6.dp)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "$pctGeral% quitado • já pago ${formatarMoeda(geral.dividaPaga)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricaTile(
                        titulo = "Valor total contratado",
                        valor = formatarMoeda(geral.dividaTotal),
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    MetricaTile(
                        titulo = "Já pago",
                        valor = formatarMoeda(geral.dividaPaga),
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricaTile(
                        titulo = "Parcelas pagas",
                        valor = "${geral.dividaParcelasPagas} de ${geral.dividaParcelasTotal}",
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    MetricaTile(
                        titulo = "Quitado",
                        valor = "$pctGeral%",
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
                if (geral.qtdContasMensais > 0) {
                    Spacer(Modifier.height(14.dp))
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                RoundedCornerShape(14.dp)
                            )
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            "Contas mensais",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${geral.qtdContasMensais} ${if (geral.qtdContasMensais == 1) "conta recorrente" else "contas recorrentes"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "${formatarMoeda(geral.mensalPorMes)}/mês",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Mensais em aberto até hoje",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                formatarMoeda(geral.mensalEmAbertoAteHoje),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Total em aberto hoje", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Dívidas em aberto + mensais já vencidas",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        formatarMoeda(geral.totalEmAberto),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun MetricaTile(
    titulo: String,
    valor: String,
    modifier: Modifier = Modifier,
    corValor: Color? = null,
    sub: String? = null
) {
    Card(
        modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        )
    ) {
        Column(Modifier.padding(11.dp)) {
            Text(
                titulo,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(3.dp))
            Text(
                valor,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = corValor ?: MaterialTheme.colorScheme.onSurface
            )
            if (sub != null) {
                Text(
                    sub,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TagPill(texto: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Text(
            texto,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun GrupoContaItem(g: GrupoConta, totalMes: Double) {
    val pct = if (totalMes > 0) (g.total / totalMes * 100).toInt() else 0
    val pctPagoBarra = if (g.total > 0) (g.pago / g.total).toFloat() else 0f
    val qtdRotulo = "${g.qtdContas} ${if (g.qtdContas == 1) "conta" else "contas"}"
    val pagoRotulo = when {
        g.qtdContas == 1 -> if (g.qtdPagas == 1) "paga" else "em aberto"
        g.qtdPagas == 0 -> "nenhuma paga"
        g.qtdPagas == g.qtdContas -> "todas pagas"
        else -> "${g.qtdPagas} pagas"
    }
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            BolinhaCategoria(g.categoria, g.cor, 38.dp)
            Column(Modifier.weight(1f)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        g.nome,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        formatarMoeda(g.total),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "$qtdRotulo • $pagoRotulo",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "$pct% do mês",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { pctPagoBarra },
                    modifier = Modifier.fillMaxWidth().height(5.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.tertiaryContainer
                )
            }
        }
    }
}

@Composable
private fun Legenda(cor: Color, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(12.dp).background(cor, CircleShape))
        Spacer(Modifier.width(6.dp))
        Text(texto, style = MaterialTheme.typography.labelMedium)
    }
}
