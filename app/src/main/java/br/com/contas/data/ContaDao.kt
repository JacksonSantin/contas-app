package br.com.contas.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ContaDao {
    @Query("SELECT * FROM contas ORDER BY nome")
    fun observarContas(): Flow<List<Conta>>

    @Query("SELECT * FROM contas WHERE id = :id")
    fun observarConta(id: Long): Flow<Conta?>

    @Query("SELECT * FROM contas WHERE id = :id")
    suspend fun buscarConta(id: Long): Conta?

    @Query("SELECT * FROM contas ORDER BY id")
    suspend fun listarContas(): List<Conta>

    @Query("SELECT * FROM parcelas ORDER BY id")
    suspend fun listarTodasParcelas(): List<Parcela>

    @Query("DELETE FROM contas")
    suspend fun apagarTudo()

    @Insert suspend fun inserir(conta: Conta): Long
    @Update suspend fun atualizar(conta: Conta)
    @Delete suspend fun excluir(conta: Conta)

    @Transaction
    @Query("SELECT * FROM parcelas ORDER BY vencimento")
    fun observarTodasParcelas(): Flow<List<ParcelaComConta>>

    @Query("SELECT * FROM parcelas WHERE contaId = :contaId ORDER BY numero")
    fun observarParcelas(contaId: Long): Flow<List<Parcela>>

    @Query("SELECT * FROM parcelas WHERE contaId = :contaId ORDER BY numero")
    suspend fun listarParcelas(contaId: Long): List<Parcela>

    @Insert suspend fun inserirParcelas(parcelas: List<Parcela>)
    @Update suspend fun atualizarParcela(parcela: Parcela)

    @Query("DELETE FROM parcelas WHERE contaId = :contaId")
    suspend fun excluirParcelas(contaId: Long)

    @Transaction
    @Query("SELECT * FROM parcelas WHERE pago = 0 AND vencimento BETWEEN :de AND :ate ORDER BY vencimento")
    suspend fun pendentesEntre(de: Long, ate: Long): List<ParcelaComConta>

    @Transaction
    @Query("SELECT * FROM parcelas WHERE pago = 0 AND vencimento < :hoje ORDER BY vencimento")
    suspend fun vencidas(hoje: Long): List<ParcelaComConta>
}
