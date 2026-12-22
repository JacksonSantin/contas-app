package br.com.contas.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

fun iconeCategoria(cat: String): ImageVector = when (cat) {
    "Moradia" -> Icons.Filled.Home
    "Energia" -> Icons.Filled.Bolt
    "Água" -> Icons.Filled.WaterDrop
    "Internet" -> Icons.Filled.Wifi
    "Telefone" -> Icons.Filled.Phone
    "Cartão" -> Icons.Filled.CreditCard
    "Empréstimo" -> Icons.Filled.RequestQuote
    "Carro" -> Icons.Filled.DirectionsCar
    "Saúde" -> Icons.Filled.Favorite
    "Educação" -> Icons.Filled.School
    "Lazer" -> Icons.Filled.SportsEsports
    "Assinaturas" -> Icons.Filled.Subscriptions
    else -> Icons.Filled.MoreHoriz
}

@Composable
fun BolinhaCategoria(categoria: String, cor: Long, tamanho: Dp = 44.dp) {
    Box(
        Modifier.size(tamanho).background(Color(cor), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(iconeCategoria(categoria), categoria, tint = Color.White, modifier = Modifier.size(tamanho / 2))
    }
}
