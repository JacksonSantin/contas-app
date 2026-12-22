package br.com.contas

import android.app.Application
import br.com.contas.notificacoes.Notificacoes

class ContasApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        Notificacoes.criarCanal(this)
    }
}
