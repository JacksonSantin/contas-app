package br.com.contas.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import br.com.contas.ContasViewModel
import br.com.contas.ui.screens.AjustesScreen
import br.com.contas.ui.screens.ContasScreen
import br.com.contas.ui.screens.DetalheContaScreen
import br.com.contas.ui.screens.FormContaScreen
import br.com.contas.ui.screens.GraficosScreen
import br.com.contas.ui.screens.HomeScreen

sealed class Rota(val rota: String, val titulo: String, val icone: ImageVector, val iconeSel: ImageVector) {
    data object Home : Rota("home", "Início", Icons.Outlined.Home, Icons.Filled.Home)
    data object Contas : Rota("contas", "Contas", Icons.Outlined.ReceiptLong, Icons.Filled.ReceiptLong)
    data object Graficos : Rota("graficos", "Gráficos", Icons.Outlined.PieChart, Icons.Filled.PieChart)
    data object Ajustes : Rota("ajustes", "Ajustes", Icons.Outlined.Settings, Icons.Filled.Settings)
}

private val abas = listOf(Rota.Home, Rota.Contas, Rota.Graficos, Rota.Ajustes)

@Composable
fun ContasApp(vm: ContasViewModel = viewModel()) {
    val nav = rememberNavController()
    val entrada by nav.currentBackStackEntryAsState()
    val rotaAtual = entrada?.destination?.route
    val mostrarBarra = abas.any { it.rota == rotaAtual }

    Scaffold(
        bottomBar = {
            if (mostrarBarra) NavigationBar {
                abas.forEach { aba ->
                    val sel = rotaAtual == aba.rota
                    NavigationBarItem(
                        selected = sel,
                        onClick = {
                            nav.navigate(aba.rota) {
                                popUpTo(nav.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(if (sel) aba.iconeSel else aba.icone, aba.titulo) },
                        label = { Text(aba.titulo) }
                    )
                }
            }
        }
    ) { inner ->
        NavHost(nav, startDestination = Rota.Home.rota, modifier = Modifier.padding(inner)) {
            composable(Rota.Home.rota) {
                HomeScreen(vm, onAbrirConta = { nav.navigate("conta/$it") })
            }
            composable(Rota.Contas.rota) {
                ContasScreen(vm, onNova = { nav.navigate("form") }, onAbrir = { nav.navigate("conta/$it") })
            }
            composable(Rota.Graficos.rota) { GraficosScreen(vm) }
            composable(Rota.Ajustes.rota) { AjustesScreen(vm) }

            composable(
                "form?id={id}",
                arguments = listOf(navArgument("id") { type = NavType.LongType; defaultValue = -1L })
            ) { e ->
                val id = e.arguments?.getLong("id")?.takeIf { it >= 0 }
                FormContaScreen(vm, contaId = id, onVoltar = { nav.popBackStack() })
            }
            composable(
                "conta/{id}",
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) { e ->
                val id = e.arguments?.getLong("id") ?: return@composable
                DetalheContaScreen(
                    vm, contaId = id,
                    onEditar = { nav.navigate("form?id=$id") },
                    onVoltar = { nav.popBackStack() }
                )
            }
        }
    }
}
