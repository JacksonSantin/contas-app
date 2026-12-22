package br.com.contas

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.com.contas.data.AppDatabase
import br.com.contas.data.Conta
import br.com.contas.data.Parcela
import br.com.contas.data.ParcelaComConta
import br.com.contas.data.TipoConta
import br.com.contas.data.Prefs
import br.com.contas.data.Repository
import br.com.contas.notificacoes.LembreteWorker
import br.com.contas.notificacoes.Notificacoes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class ResumoMes(
    val mes: YearMonth = YearMonth.now(),
    val total: Double = 0.0,
    val pago: Double = 0.0,
    val vencido: Double = 0.0,
    /** Tudo que está em atraso HOJE, em qualquer mês (não pago e já venceu) */
    val atrasadasValor: Double = 0.0,
    val atrasadasQtd: Int = 0,
    val itens: List<ParcelaComConta> = emptyList()
) {
    val pendente get() = total - pago
    val progresso get() = if (total > 0) (pago / total).toFloat() else 0f
    val qtdPagas get() = itens.count { it.parcela.pago }
}

/**
 * Visão geral de TODAS as contas, somando todas as parcelas.
 * Dívidas (única + parcelada) são separadas das mensais/recorrentes, porque
 * as recorrentes geram parcelas 3 anos à frente e inflariam o "quanto devo".
 */
data class VisaoGeral(
    val dividaTotal: Double = 0.0,      // soma de todas as parcelas (única + parcelada)
    val dividaPaga: Double = 0.0,
    val dividaParcelasTotal: Int = 0,
    val dividaParcelasPagas: Int = 0,
    val qtdContasDivida: Int = 0,
    val mensalPorMes: Double = 0.0,     // soma do valor mensal das contas recorrentes
    val qtdContasMensais: Int = 0,
    val mensalEmAbertoAteHoje: Double = 0.0 // parcelas recorrentes já vencidas e não pagas
) {
    val dividaRestante get() = dividaTotal - dividaPaga
    val dividaParcelasRestantes get() = dividaParcelasTotal - dividaParcelasPagas
    val progresso get() = if (dividaTotal > 0) (dividaPaga / dividaTotal).toFloat() else 0f
    /** Tudo que falta pagar hoje: dívidas em aberto + mensais já vencidas */
    val totalEmAberto get() = dividaRestante + mensalEmAbertoAteHoje
}

sealed class ResultadoBackup {
    data class Ok(val mensagem: String) : ResultadoBackup()
    data class Erro(val mensagem: String) : ResultadoBackup()
}

class ContasViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = Repository(AppDatabase.get(app).dao())
    private val prefs = Prefs(app)

    val contas = repo.contas.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val parcelas = repo.parcelas.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _mes = MutableStateFlow(YearMonth.now())
    val mes = _mes.asStateFlow()

    val resumoMes = combine(parcelas, _mes) { ps, m -> calcularResumo(ps, m) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ResumoMes())

    val visaoGeral = parcelas.map { calcularVisaoGeral(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), VisaoGeral())

    private val _backup = MutableStateFlow<ResultadoBackup?>(null)
    val backup = _backup.asStateFlow()
    fun limparResultadoBackup() { _backup.value = null }

    val notificacoesAtivas = prefs.ativas.stateIn(viewModelScope, SharingStarted.Eagerly, true)
    val horaNotificacao = prefs.hora.stateIn(viewModelScope, SharingStarted.Eagerly, 9)

    fun mesAnterior() { _mes.value = _mes.value.minusMonths(1) }
    fun proximoMes() { _mes.value = _mes.value.plusMonths(1) }
    fun irParaHoje() { _mes.value = YearMonth.now() }

    fun conta(id: Long) = repo.conta(id)
    fun parcelasDaConta(id: Long) = repo.parcelasDaConta(id)

    fun salvar(conta: Conta, onSalvo: () -> Unit) = viewModelScope.launch {
        repo.salvar(conta)
        onSalvo()
    }

    fun excluir(conta: Conta) = viewModelScope.launch { repo.excluir(conta) }
    fun alternarPago(p: Parcela) = viewModelScope.launch { repo.alternarPago(p) }

    fun setNotificacoes(ativas: Boolean) = viewModelScope.launch {
        prefs.setAtivas(ativas)
        val ctx = getApplication<Application>()
        if (ativas) LembreteWorker.agendar(ctx, horaNotificacao.value) else LembreteWorker.cancelar(ctx)
    }

    fun setHora(hora: Int) = viewModelScope.launch {
        prefs.setHora(hora)
        if (notificacoesAtivas.value) LembreteWorker.agendar(getApplication(), hora)
    }

    fun exportarBackup(uri: Uri) = viewModelScope.launch {
        _backup.value = try {
            val json = repo.exportarJson()
            withContext(Dispatchers.IO) {
                getApplication<Application>().contentResolver.openOutputStream(uri, "wt")?.use {
                    it.write(json.toByteArray())
                } ?: error("Não foi possível abrir o arquivo")
            }
            ResultadoBackup.Ok("Backup salvo com sucesso")
        } catch (e: Exception) {
            ResultadoBackup.Erro("Falha ao exportar: ${e.message}")
        }
    }

    fun importarBackup(uri: Uri) = viewModelScope.launch {
        _backup.value = try {
            val json = withContext(Dispatchers.IO) {
                getApplication<Application>().contentResolver.openInputStream(uri)?.use {
                    it.readBytes().toString(Charsets.UTF_8)
                } ?: error("Não foi possível ler o arquivo")
            }
            val (c, p) = repo.importarJson(json)
            ResultadoBackup.Ok("Restaurado: $c conta(s) e $p parcela(s)")
        } catch (e: Exception) {
            ResultadoBackup.Erro("Falha ao importar: ${e.message}")
        }
    }

    fun testarNotificacao() {
        Notificacoes.enviar(
            getApplication(), 9999, "🔔 Notificações funcionando!",
            "Você receberá avisos de vencimento das suas contas neste horário."
        )
    }

    companion object {
        fun calcularResumo(ps: List<ParcelaComConta>, m: YearMonth): ResumoMes {
            val hoje = LocalDate.now().toEpochDay()
            val atrasadas = ps.filter { !it.parcela.pago && it.parcela.vencimento < hoje }
            val itens = ps.filter { YearMonth.from(LocalDate.ofEpochDay(it.parcela.vencimento)) == m }
                .sortedWith(compareBy({ it.parcela.pago }, { it.parcela.vencimento }))
            return ResumoMes(
                mes = m,
                total = itens.sumOf { it.parcela.valor },
                pago = itens.filter { it.parcela.pago }.sumOf { it.parcela.valor },
                vencido = itens.filter { !it.parcela.pago && it.parcela.vencimento < hoje }.sumOf { it.parcela.valor },
                atrasadasValor = atrasadas.sumOf { it.parcela.valor },
                atrasadasQtd = atrasadas.size,
                itens = itens
            )
        }

        fun calcularVisaoGeral(ps: List<ParcelaComConta>): VisaoGeral {
            val hoje = LocalDate.now().toEpochDay()
            val divida = ps.filter { it.conta.tipo != TipoConta.RECORRENTE }
            val mensais = ps.filter { it.conta.tipo == TipoConta.RECORRENTE }
            val contasMensais = mensais.map { it.conta }.distinctBy { it.id }
            return VisaoGeral(
                dividaTotal = divida.sumOf { it.parcela.valor },
                dividaPaga = divida.filter { it.parcela.pago }.sumOf { it.parcela.valor },
                dividaParcelasTotal = divida.size,
                dividaParcelasPagas = divida.count { it.parcela.pago },
                qtdContasDivida = divida.map { it.conta.id }.distinct().size,
                mensalPorMes = contasMensais.sumOf { it.valorParcela },
                qtdContasMensais = contasMensais.size,
                mensalEmAbertoAteHoje = mensais.filter { !it.parcela.pago && it.parcela.vencimento <= hoje }.sumOf { it.parcela.valor }
            )
        }
    }
}
