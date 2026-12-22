package br.com.contas

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import br.com.contas.data.Prefs
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import br.com.contas.notificacoes.LembreteWorker
import br.com.contas.ui.ContasApp
import br.com.contas.ui.theme.ContasTheme

class MainActivity : ComponentActivity() {

    private val pedirPermissao =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            pedirPermissao.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        lifecycleScope.launch {
            val prefs = Prefs(this@MainActivity)
            if (prefs.ativas.first()) LembreteWorker.agendar(this@MainActivity, prefs.hora.first())
        }

        setContent {
            ContasTheme { ContasApp() }
        }
    }
}
