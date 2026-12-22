package br.com.contas.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.contas.ContasViewModel
import br.com.contas.data.CATEGORIAS
import br.com.contas.data.CORES
import br.com.contas.data.Conta
import br.com.contas.data.TipoConta
import br.com.contas.ui.formatarData
import br.com.contas.ui.formatarMoeda
import br.com.contas.ui.parseValor
import kotlinx.coroutines.flow.flowOf
import java.time.LocalDate

private const val MS_DIA = 86_400_000L

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FormContaScreen(vm: ContasViewModel, contaId: Long?, onVoltar: () -> Unit) {
    val existente by remember(contaId) { contaId?.let { vm.conta(it) } ?: flowOf(null) }
        .collectAsStateWithLifecycle(initialValue = null)

    var nome by remember { mutableStateOf("") }
    var categoria by remember { mutableStateOf(CATEGORIAS.first()) }
    var tipo by remember { mutableStateOf(TipoConta.RECORRENTE) }
    var valor by remember { mutableStateOf("") }
    var parcelas by remember { mutableStateOf("12") }
    var dataInicio by remember { mutableStateOf(LocalDate.now().toEpochDay()) }
    var lembrete by remember { mutableStateOf(3f) }
    var obs by remember { mutableStateOf("") }
    var cor by remember { mutableStateOf(CORES.first()) }
    var carregado by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }
    var mostrarData by remember { mutableStateOf(false) }

    LaunchedEffect(existente) {
        val c = existente
        if (c != null && !carregado) {
            nome = c.nome; categoria = c.categoria; tipo = c.tipo
            valor = String.format(java.util.Locale.ROOT, "%.2f", c.valorParcela).replace(".", ",")
            parcelas = c.numeroParcelas.toString(); dataInicio = c.dataInicio
            lembrete = c.lembreteDiasAntes.toFloat(); obs = c.observacao; cor = c.cor
            carregado = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (contaId == null) "Nova conta" else "Editar conta") },
                navigationIcon = { IconButton(onClick = onVoltar) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } }
            )
        }
    ) { inner ->
        Column(
            Modifier.padding(inner).padding(horizontal = 16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedTextField(
                nome, { nome = it }, label = { Text("Nome da conta") },
                placeholder = { Text("Ex.: Aluguel, Cartão Nubank") },
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )

            Text("Tipo", style = MaterialTheme.typography.labelLarge)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                TipoConta.entries.forEachIndexed { i, t ->
                    SegmentedButton(
                        selected = tipo == t,
                        onClick = { tipo = t },
                        shape = SegmentedButtonDefaults.itemShape(index = i, count = TipoConta.entries.size)
                    ) { Text(t.rotulo) }
                }
            }
            Text(
                when (tipo) {
                    TipoConta.UNICA -> "Pagamento único, só uma vez."
                    TipoConta.PARCELADA -> "Compra parcelada com número fixo de parcelas."
                    TipoConta.RECORRENTE -> "Repete todo mês (aluguel, luz, assinaturas...)."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    valor, { valor = it },
                    label = { Text(if (tipo == TipoConta.PARCELADA) "Valor da parcela" else "Valor") },
                    prefix = { Text("R$ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true, modifier = Modifier.weight(1f)
                )
                if (tipo == TipoConta.PARCELADA) OutlinedTextField(
                    parcelas, { parcelas = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Parcelas") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true, modifier = Modifier.weight(0.6f)
                )
            }
            if (tipo == TipoConta.PARCELADA) {
                val total = parseValor(valor) * (parcelas.toIntOrNull() ?: 0)
                Text("Total: ${formatarMoeda(total)}", style = MaterialTheme.typography.bodyMedium)
            }

            Box {
                OutlinedTextField(
                    formatarData(dataInicio), {},
                    readOnly = true,
                    label = { Text(if (tipo == TipoConta.UNICA) "Data de vencimento" else "Primeiro vencimento") },
                    trailingIcon = { Icon(Icons.Filled.DateRange, null) },
                    modifier = Modifier.fillMaxWidth(),
                    supportingText = {
                        if (tipo != TipoConta.UNICA) Text("As próximas vencem sempre no dia ${LocalDate.ofEpochDay(dataInicio).dayOfMonth}")
                    }
                )
                Box(Modifier.matchParentSize().clickable { mostrarData = true })
            }

            Text("Categoria", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CATEGORIAS.forEach { c ->
                    FilterChip(
                        selected = categoria == c, onClick = { categoria = c }, label = { Text(c) },
                        leadingIcon = { Icon(iconeCategoria(c), null, Modifier.size(18.dp)) }
                    )
                }
            }

            Text("Cor", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CORES.forEach { c ->
                    val sel = cor == c
                    Box(
                        Modifier.size(36.dp).background(Color(c), CircleShape)
                            .border(if (sel) 3.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                            .clickable { cor = c },
                        contentAlignment = Alignment.Center
                    ) { if (sel) Icon(Icons.Filled.Check, null, tint = Color.White) }
                }
            }

            Text("Lembrete: ${lembrete.toInt()} dia(s) antes do vencimento", style = MaterialTheme.typography.labelLarge)
            Slider(value = lembrete, onValueChange = { lembrete = it }, valueRange = 0f..15f, steps = 14)

            OutlinedTextField(
                obs, { obs = it }, label = { Text("Observação (opcional)") },
                modifier = Modifier.fillMaxWidth(), minLines = 2
            )

            erro?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            Button(
                onClick = {
                    val v = parseValor(valor)
                    val n = parcelas.toIntOrNull() ?: 1
                    when {
                        nome.isBlank() -> erro = "Informe o nome da conta."
                        v <= 0 -> erro = "Informe um valor válido."
                        tipo == TipoConta.PARCELADA && n < 1 -> erro = "Número de parcelas inválido."
                        else -> {
                            erro = null
                            vm.salvar(
                                Conta(
                                    id = contaId ?: 0L,
                                    nome = nome.trim(),
                                    categoria = categoria,
                                    tipo = tipo,
                                    valorParcela = v,
                                    numeroParcelas = if (tipo == TipoConta.PARCELADA) n else 1,
                                    diaVencimento = LocalDate.ofEpochDay(dataInicio).dayOfMonth,
                                    dataInicio = dataInicio,
                                    lembreteDiasAntes = lembrete.toInt(),
                                    observacao = obs.trim(),
                                    cor = cor
                                ),
                                onSalvo = onVoltar
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text(if (contaId == null) "Cadastrar conta" else "Salvar alterações") }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (mostrarData) {
        val estado = rememberDatePickerState(initialSelectedDateMillis = dataInicio * MS_DIA)
        DatePickerDialog(
            onDismissRequest = { mostrarData = false },
            confirmButton = {
                TextButton(onClick = {
                    estado.selectedDateMillis?.let { dataInicio = it / MS_DIA }
                    mostrarData = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { mostrarData = false }) { Text("Cancelar") } }
        ) { DatePicker(state = estado) }
    }
}
