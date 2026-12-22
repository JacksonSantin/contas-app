package br.com.contas.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

enum class TipoConta(val rotulo: String) {
    UNICA("Única"),
    PARCELADA("Parcelada"),
    RECORRENTE("Mensal")
}

val CATEGORIAS = listOf(
    "Moradia", "Energia", "Água", "Internet", "Telefone", "Cartão",
    "Empréstimo", "Carro", "Saúde", "Educação", "Lazer", "Assinaturas", "Outros"
)

val CORES = listOf(
    0xFF1B5E4BL, 0xFF2962FFL, 0xFFD81B60L, 0xFFF4511EL,
    0xFF6D4C41L, 0xFF7B1FA2L, 0xFF00838FL, 0xFFF9A825L
)

@Entity(tableName = "contas")
data class Conta(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nome: String,
    val categoria: String,
    val tipo: TipoConta,
    val valorParcela: Double,
    val numeroParcelas: Int = 1,
    val diaVencimento: Int,
    val dataInicio: Long,          // epochDay do primeiro vencimento
    val lembreteDiasAntes: Int = 3,
    val observacao: String = "",
    val cor: Long = CORES.first(),
    val ativa: Boolean = true
)

@Entity(
    tableName = "parcelas",
    foreignKeys = [ForeignKey(
        entity = Conta::class,
        parentColumns = ["id"],
        childColumns = ["contaId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("contaId"), Index("vencimento")]
)
data class Parcela(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val contaId: Long,
    val numero: Int,
    val vencimento: Long,          // epochDay
    val valor: Double,
    val pago: Boolean = false,
    val dataPagamento: Long? = null,
    val valorPago: Double? = null
)

data class ParcelaComConta(
    @Embedded val parcela: Parcela,
    @Relation(parentColumn = "contaId", entityColumn = "id") val conta: Conta
)
