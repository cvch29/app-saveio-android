package com.savefinancial.saveio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.savefinancial.saveio.ui.theme.C

/**
 * Tono de una cartera. Todos salen de la paleta del logo (azul, celeste y azul marino)
 * para que Inicio, Carteras e Informe se vean homologados.
 */
data class WalletTone(val top: Color, val bottom: Color, val dark: Color, val bg: Color)

val WALLET_TONES = listOf(
    WalletTone(C.primary, C.primaryDk, C.navy, C.primaryLt),
    WalletTone(Color(0xFF3FA9E8), Color(0xFF1F86D6), C.navy, Color(0xFFE7F4FD)),
    WalletTone(Color(0xFF2B5C9E), C.navy, Color(0xFF0A1F40), Color(0xFFE7ECF4)),
    WalletTone(Color(0xFF0E9CC4), Color(0xFF0B7FA0), C.navy, Color(0xFFE6F6FB)),
)

fun walletTone(index: Int) = WALLET_TONES[((index % WALLET_TONES.size) + WALLET_TONES.size) % WALLET_TONES.size]

/** Ícono de cartera: glifo de línea en el tono de la cartera, sin recuadro. */
@Composable
fun WalletIcon(tone: WalletTone, size: Dp, modifier: Modifier = Modifier, color: Color = tone.top) {
    Box(modifier.size(size), contentAlignment = Alignment.Center) { Ico("wallet-outline", size, color) }
}
