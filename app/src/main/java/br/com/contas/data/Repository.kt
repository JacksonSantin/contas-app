package br.com.contas.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

class Repository(private val dao: ContaDao) {

    val contas = dao.observarContas()
    val parcelas = dao.observarTodasParcelas()

    fun conta(id: Long) = dao.observarConta(id)
    fun parcelasDaConta(id: Long) = dao.observarParcelas(id)

    suspend fun salvar(conta: Conta): Long {
        return if (conta.id == 0L) {
            val id = dao.inserir(conta)
            dao.inserirParcelas(gerarParcelas(conta.copy(id = id)))
            id
        } else {
            // mantem o status de pagamento das parcelas ja pagas
            val pagas = dao.listarParcelas(conta.id).filter { it.pago }.associateBy { it.numero }
            dao.atualizar(conta)
            dao.excluirParcelas(conta.id)
            dao.inserirParcelas(gerarParcelas(conta).map { p ->
                pagas[p.numero]?.let { p.copy(pago = true, dataPagamento = it.dataPagamento, valorPago = it.valorPago) } ?: p
            })
            conta.id
        }
    }

    suspend fun excluir(conta: Conta) = dao.excluir(conta)

    // ---------- Backup / restauração (JSON) ----------

    suspend fun exportarJson(): String {
        val contas = JSONArray()
        dao.listarContas().forEach { c ->
            contas.put(JSONObject().apply {
                put("id", c.id); put("nome", c.nome); put("categoria", c.categoria)
                put("tipo", c.tipo.name); put("valorParcela", c.valorParcela)
                put("numeroParcelas", c.numeroParcelas); put("diaVencimento", c.diaVencimento)
                put("dataInicio", c.dataInicio); put("lembreteDiasAntes", c.lembreteDiasAntes)
                put("observacao", c.observacao); put("cor", c.cor); put("ativa", c.ativa)
            })
        }
        val parcelas = JSONArray()
        dao.listarTodasParcelas().forEach { p ->
            parcelas.put(JSONObject().apply {
                put("id", p.id); put("contaId", p.contaId); put("numero", p.numero)
                put("vencimento", p.vencimento); put("valor", p.valor); put("pago", p.pago)
                put("dataPagamento", p.dataPagamento ?: JSONObject.NULL)
                put("valorPago", p.valorPago ?: JSONObject.NULL)
            })
        }
        return JSONObject().apply {
            put("app", "MinhasContas"); put("versao", 1)
            put("geradoEm", LocalDate.now().toString())
            put("contas", contas); put("parcelas", parcelas)
        }.toString(2)
    }

    /** Substitui TODOS os dados atuais pelos do backup. Retorna (contas, parcelas) importadas. */
    suspend fun importarJson(json: String): Pair<Int, Int> {
        val raiz = JSONObject(json)
        require(raiz.optString("app") == "MinhasContas") { "Arquivo não é um backup do Minhas Contas" }
        val contasJson = raiz.getJSONArray("contas")
        val parcelasJson = raiz.getJSONArray("parcelas")

        val contas = (0 until contasJson.length()).map { i ->
            val o = contasJson.getJSONObject(i)
            Conta(
                id = o.getLong("id"), nome = o.getString("nome"), categoria = o.getString("categoria"),
                tipo = TipoConta.valueOf(o.getString("tipo")), valorParcela = o.getDouble("valorParcela"),
                numeroParcelas = o.optInt("numeroParcelas", 1), diaVencimento = o.getInt("diaVencimento"),
                dataInicio = o.getLong("dataInicio"), lembreteDiasAntes = o.optInt("lembreteDiasAntes", 3),
                observacao = o.optString("observacao", ""), cor = o.optLong("cor", CORES.first()),
                ativa = o.optBoolean("ativa", true)
            )
        }
        val parcelas = (0 until parcelasJson.length()).map { i ->
            val o = parcelasJson.getJSONObject(i)
            Parcela(
                id = o.getLong("id"), contaId = o.getLong("contaId"), numero = o.getInt("numero"),
                vencimento = o.getLong("vencimento"), valor = o.getDouble("valor"),
                pago = o.optBoolean("pago", false),
                dataPagamento = if (o.isNull("dataPagamento")) null else o.getLong("dataPagamento"),
                valorPago = if (o.isNull("valorPago")) null else o.getDouble("valorPago")
            )
        }

        dao.apagarTudo() // CASCADE apaga as parcelas
        contas.forEach { dao.inserir(it) }
        dao.inserirParcelas(parcelas)
        return contas.size to parcelas.size
    }

    suspend fun alternarPago(parcela: Parcela) {
        val hoje = LocalDate.now().toEpochDay()
        dao.atualizarParcela(
            if (parcela.pago) parcela.copy(pago = false, dataPagamento = null, valorPago = null)
            else parcela.copy(pago = true, dataPagamento = hoje, valorPago = parcela.valor)
        )
    }

    private fun gerarParcelas(conta: Conta): List<Parcela> {
        val qtd = when (conta.tipo) {
            TipoConta.UNICA -> 1
            TipoConta.PARCELADA -> conta.numeroParcelas.coerceAtLeast(1)
            TipoConta.RECORRENTE -> 36 // 3 anos a frente
        }
        val inicio = LocalDate.ofEpochDay(conta.dataInicio)
        return (0 until qtd).map { i ->
            val base = inicio.plusMonths(i.toLong())
            val dia = conta.diaVencimento.coerceIn(1, base.lengthOfMonth())
            Parcela(
                contaId = conta.id,
                numero = i + 1,
                vencimento = base.withDayOfMonth(dia).toEpochDay(),
                valor = conta.valorParcela
            )
        }
    }
}
