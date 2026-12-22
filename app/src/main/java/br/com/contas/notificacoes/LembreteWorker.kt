package br.com.contas.notificacoes

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import br.com.contas.data.AppDatabase
import br.com.contas.data.Prefs
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

class LembreteWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val ctx = applicationContext
        if (!Prefs(ctx).ativas.first()) return Result.success()

        val dao = AppDatabase.get(ctx).dao()
        val hoje = LocalDate.now().toEpochDay()

        val proximas = dao.pendentesEntre(hoje, hoje + 31)
            .filter { it.parcela.vencimento - hoje <= it.conta.lembreteDiasAntes }
        val vencidas = dao.vencidas(hoje)

        (vencidas + proximas).distinctBy { it.parcela.id }
            .forEach { Notificacoes.notificarParcela(ctx, it, hoje) }

        return Result.success()
    }

    companion object {
        private const val NOME = "lembretes_diarios"

        /** Agenda a verificação diária no horário escolhido (0-23). */
        fun agendar(context: Context, hora: Int) {
            val agora = LocalDateTime.now()
            var proximo = LocalDateTime.of(LocalDate.now(), LocalTime.of(hora.coerceIn(0, 23), 0))
            if (!proximo.isAfter(agora)) proximo = proximo.plusDays(1)
            val atraso = Duration.between(agora, proximo).toMinutes()

            val request = PeriodicWorkRequestBuilder<LembreteWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(atraso, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(NOME, ExistingPeriodicWorkPolicy.UPDATE, request)
        }

        fun cancelar(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(NOME)
        }
    }
}
