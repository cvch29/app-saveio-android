package com.savefinancial.saveio.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.savefinancial.saveio.core.designsystem.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Font

/**
 * Paleta sobria: neutros fríos, un único azul de acento y estados con buen contraste.
 * Los fondos de color (…Bg) son tintes muy suaves para no recargar la interfaz.
 */
object C {
    val bg = Color(0xFFF6F7F9)
    val surface = Color(0xFFFFFFFF)
    val surface2 = Color(0xFFF2F4F7)

    // Azul del logo de SaveIO
    val primary = Color(0xFF1F75EE)
    val primaryDk = Color(0xFF1A5FD0)
    val primaryLt = Color(0xFFE8F2FE)
    val blueLight = Color(0xFFB9DDF8)
    val sky = Color(0xFF8ED0F6)       // celeste del logo
    val navy = Color(0xFF10305F)      // azul marino del logotipo

    // Superficies oscuras (encabezados estilo fintech)
    val ink = Color(0xFF070B14)
    val ink2 = Color(0xFF0E1526)
    val inkLine = Color(0x1FFFFFFF)

    val text = Color(0xFF101828)
    val textSub = Color(0xFF475467)
    val textMid = Color(0xFF344054)
    val textMuted = Color(0xFF98A2B3)

    val border = Color(0xFFE4E7EC)
    val divider = Color(0xFFEEF0F3)

    // Rampa de la marca: tonos derivados del logo para categorías, gráficos e íconos.
    // Así todas las vistas (Inicio, Movimientos, Carteras, Informe) comparten colores.
    val azul = primary;                 val azulBg = primaryLt
    val marino = navy;                  val marinoBg = Color(0xFFE7ECF4)
    val cian = Color(0xFF0E9CC4);       val cianBg = Color(0xFFE6F6FB)
    val indigo = Color(0xFF4F6BED);     val indigoBg = Color(0xFFEEF1FE)
    val celeste = Color(0xFF3FA9E8);    val celesteBg = Color(0xFFE7F4FD)
    val pizarra = Color(0xFF5B6B86);    val pizarraBg = Color(0xFFF1F4F8)

    // Series de gráficos: ingresos en azul del logo, gastos en azul marino
    val chartIn = primary
    val chartOut = navy

    val green = Color(0xFF067647); val greenBg = Color(0xFFECFDF3)
    val red = Color(0xFFB42318); val redBg = Color(0xFFFEF3F2)
    val orange = Color(0xFFC4320A); val orangeBg = Color(0xFFFFF6ED)
    val purple = Color(0xFF5925DC); val purpleBg = Color(0xFFF4F3FF)
    val yellow = Color(0xFFB54708); val yellowBg = Color(0xFFFFFAEB)
    val pink = Color(0xFFC11574); val pinkBg = Color(0xFFFDF2FA)
}

/** Tipografía de la marca: Manrope (SIL Open Font License), en cuatro pesos estáticos. */
val Manrope = FontFamily(
    Font(R.font.manrope_regular, FontWeight.Normal),
    Font(R.font.manrope_medium, FontWeight.Medium),
    Font(R.font.manrope_semibold, FontWeight.SemiBold),
    Font(R.font.manrope_bold, FontWeight.Bold),
)

/** "#RRGGBB" → Color (fallback primary). */
fun hexColor(hex: String?): Color = try {
    val h = hex.orEmpty().removePrefix("#")
    when (h.length) {
        6 -> Color(("FF$h").toLong(16))
        8 -> Color(h.toLong(16))
        else -> C.primary
    }
} catch (_: Exception) { C.primary }

@Composable
fun SaveIOTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        // Manrope en todos los estilos, con dígitos tabulares: los montos se alinean en
        // columnas y no "bailan" al cambiar
        typography = Typography().let { t ->
            val m = { st: TextStyle -> st.copy(fontFamily = Manrope, fontFeatureSettings = "tnum") }
            t.copy(displayLarge = m(t.displayLarge), displayMedium = m(t.displayMedium), displaySmall = m(t.displaySmall),
                headlineLarge = m(t.headlineLarge), headlineMedium = m(t.headlineMedium), headlineSmall = m(t.headlineSmall),
                titleLarge = m(t.titleLarge), titleMedium = m(t.titleMedium), titleSmall = m(t.titleSmall),
                bodyLarge = m(t.bodyLarge), bodyMedium = m(t.bodyMedium), bodySmall = m(t.bodySmall),
                labelLarge = m(t.labelLarge), labelMedium = m(t.labelMedium), labelSmall = m(t.labelSmall))
        },
        colorScheme = lightColorScheme(
            primary = C.primary,
            onPrimary = Color.White,
            background = C.bg,
            surface = C.surface,
            onSurface = C.text,
            onBackground = C.text,
            error = C.red,
        ),
        content = content,
    )
}
