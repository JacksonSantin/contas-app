package br.com.contas.ui

import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

val LOCALE_BR: Locale = Locale.forLanguageTag("pt-BR")
private val moeda: NumberFormat = NumberFormat.getCurrencyInstance(LOCALE_BR)
private val dataFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
private val dataCurta: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")

fun formatarMoeda(v: Double): String = moeda.format(v)
fun formatarData(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(dataFmt)
fun formatarDataCurta(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(dataCurta)

fun nomeMes(m: YearMonth, curto: Boolean = false): String {
    val estilo = if (curto) java.time.format.TextStyle.SHORT else java.time.format.TextStyle.FULL
    val nome = m.month.getDisplayName(estilo, LOCALE_BR).replaceFirstChar { it.uppercase() }
    return if (curto) nome.removeSuffix(".") else "$nome ${m.year}"
}

fun parseValor(texto: String): Double =
    texto.replace("R$", "").replace(".", "").replace(",", ".").trim().toDoubleOrNull() ?: 0.0
