package br.com.contas.notificacoes

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import br.com.contas.MainActivity
import br.com.contas.R
import br.com.contas.data.ParcelaComConta
import br.com.contas.ui.formatarData
import br.com.contas.ui.formatarMoeda

object Notificacoes {
    const val CANAL = "lembretes_contas"

    fun criarCanal(context: Context) {
        val canal = NotificationChannel(
            CANAL, "Lembretes de contas", NotificationManager.IMPORTANCE_HIGH
        ).apply { description = "Avisos de vencimento e contas atrasadas" }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
    }

    private fun temPermissao(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ActivityCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    fun notificarParcela(context: Context, item: ParcelaComConta, hoje: Long) {
        if (!temPermissao(context)) return
        val dias = (item.parcela.vencimento - hoje).toInt()
        val titulo = when {
            dias < 0 -> "⚠️ Conta atrasada: ${item.conta.nome}"
            dias == 0 -> "📅 Vence hoje: ${item.conta.nome}"
            dias == 1 -> "⏰ Vence amanhã: ${item.conta.nome}"
            else -> "⏰ Vence em $dias dias: ${item.conta.nome}"
        }
        val texto = buildString {
            append(formatarMoeda(item.parcela.valor))
            append(" • vencimento ${formatarData(item.parcela.vencimento)}")
            if (item.conta.tipo == br.com.contas.data.TipoConta.PARCELADA)
                append(" • parcela ${item.parcela.numero}/${item.conta.numeroParcelas}")
        }
        enviar(context, item.parcela.id.toInt(), titulo, texto)
    }

    fun enviar(context: Context, id: Int, titulo: String, texto: String) {
        if (!temPermissao(context)) return
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pending = PendingIntent.getActivity(
            context, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, CANAL)
            .setSmallIcon(R.drawable.ic_notificacao)
            .setContentTitle(titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        NotificationManagerCompat.from(context).notify(id, notif)
    }
}
