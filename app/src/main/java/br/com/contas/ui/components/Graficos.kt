package br.com.contas.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class BarraMes(val rotulo: String, val pago: Float, val pendente: Float)
data class Fatia(val rotulo: String, val valor: Float, val cor: Color)

@Composable
fun GraficoBarras(dados: List<BarraMes>, modifier: Modifier = Modifier) {
    val corPago = MaterialTheme.colorScheme.primary
    val corPend = MaterialTheme.colorScheme.tertiary
    val corTexto = MaterialTheme.colorScheme.onSurfaceVariant
    val corGrade = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val medidor = rememberTextMeasurer()
    val max = dados.maxOfOrNull { it.pago + it.pendente }?.takeIf { it > 0f } ?: 1f

    Canvas(modifier) {
        if (dados.isEmpty()) return@Canvas
        val alturaRotulo = 40f
        val alturaGrafico = size.height - alturaRotulo
        val larguraGrupo = size.width / dados.size
        val larguraBarra = larguraGrupo * 0.5f

        // linhas de grade
        for (i in 1..3) {
            val y = alturaGrafico - alturaGrafico * i / 4f
            drawLine(corGrade, Offset(0f, y), Offset(size.width, y), strokeWidth = 2f)
        }

        dados.forEachIndexed { i, d ->
            val x = i * larguraGrupo + (larguraGrupo - larguraBarra) / 2
            val hPago = alturaGrafico * (d.pago / max)
            val hPend = alturaGrafico * (d.pendente / max)
            if (hPago > 0f) drawRoundRect(
                corPago, topLeft = Offset(x, alturaGrafico - hPago),
                size = Size(larguraBarra, hPago), cornerRadius = CornerRadius(10f)
            )
            if (hPend > 0f) drawRoundRect(
                corPend, topLeft = Offset(x, alturaGrafico - hPago - hPend),
                size = Size(larguraBarra, hPend), cornerRadius = CornerRadius(10f)
            )
            val layout = medidor.measure(d.rotulo, style = TextStyle(fontSize = 11.sp, color = corTexto))
            drawText(layout, topLeft = Offset(x + larguraBarra / 2 - layout.size.width / 2, alturaGrafico + 10f))
        }
    }
}

@Composable
fun GraficoRosca(fatias: List<Fatia>, modifier: Modifier = Modifier, centro: String = "") {
    val corVazio = MaterialTheme.colorScheme.surfaceVariant
    val total = fatias.sumOf { it.valor.toDouble() }.toFloat()
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val espessura = size.minDimension * 0.16f
            val diametro = size.minDimension - espessura
            val topLeft = Offset((size.width - diametro) / 2, (size.height - diametro) / 2)
            val tamanho = Size(diametro, diametro)
            if (total <= 0f) {
                drawArc(corVazio, 0f, 360f, false, topLeft, tamanho, style = Stroke(espessura))
                return@Canvas
            }
            var inicio = -90f
            fatias.forEach { f ->
                val varredura = 360f * (f.valor / total)
                drawArc(
                    f.cor, inicio, (varredura - 2f).coerceAtLeast(0.5f), false,
                    topLeft, tamanho, style = Stroke(espessura, cap = StrokeCap.Butt)
                )
                inicio += varredura
            }
        }
        Text(centro, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun AnelProgresso(progresso: Float, modifier: Modifier = Modifier, texto: String = "") {
    val cor = MaterialTheme.colorScheme.primary
    val fundo = MaterialTheme.colorScheme.surfaceVariant
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val espessura = 12.dp.toPx()
            val diametro = size.minDimension - espessura
            val topLeft = Offset((size.width - diametro) / 2, (size.height - diametro) / 2)
            drawArc(fundo, 0f, 360f, false, topLeft, Size(diametro, diametro), style = Stroke(espessura, cap = StrokeCap.Round))
            drawArc(cor, -90f, 360f * progresso.coerceIn(0f, 1f), false, topLeft, Size(diametro, diametro), style = Stroke(espessura, cap = StrokeCap.Round))
        }
        Text(texto, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    }
}
