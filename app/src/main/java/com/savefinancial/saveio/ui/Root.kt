package com.savefinancial.saveio.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxWidth as fw
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.savefinancial.saveio.R
import com.savefinancial.saveio.ui.components.AlertController
import com.savefinancial.saveio.ui.components.AlertHost
import com.savefinancial.saveio.ui.components.Ico
import com.savefinancial.saveio.ui.components.LocalAlerts
import com.savefinancial.saveio.ui.components.LiquidTab
import com.savefinancial.saveio.ui.components.LiquidTabBar
import com.savefinancial.saveio.ui.components.LiquidActionButton
import com.savefinancial.saveio.ui.screens.AyudaScreen
import com.savefinancial.saveio.ui.screens.CambiarPasswordScreen
import com.savefinancial.saveio.ui.screens.CategoriasScreen
import com.savefinancial.saveio.ui.screens.CarterasScreen
import com.savefinancial.saveio.ui.screens.PrivacidadScreen
import com.savefinancial.saveio.ui.screens.ExportarScreen
import com.savefinancial.saveio.ui.screens.GastosScreen
import com.savefinancial.saveio.ui.screens.HomeScreen
import com.savefinancial.saveio.ui.screens.InformeScreen
import com.savefinancial.saveio.ui.screens.IngresosScreen
import com.savefinancial.saveio.ui.screens.LoginScreen
import com.savefinancial.saveio.ui.screens.MiembrosScreen
import com.savefinancial.saveio.ui.screens.NuevoGastoScreen
import com.savefinancial.saveio.ui.screens.NuevoIngresoScreen
import com.savefinancial.saveio.ui.screens.PerfilScreen
import com.savefinancial.saveio.ui.screens.RegisterScreen
import com.savefinancial.saveio.ui.screens.ResetPasswordScreen
import com.savefinancial.saveio.ui.theme.C
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.savefinancial.saveio.core.analytics.Evento
import com.savefinancial.saveio.core.featureflags.Bandera
import com.savefinancial.saveio.feature.ajustes.Preferencias
import com.savefinancial.saveio.feature.ajustes.ui.AjustesScreen
import com.savefinancial.saveio.feature.busqueda.ui.BusquedaScreen
import com.savefinancial.saveio.feature.calendario.ui.CalendarioScreen
import com.savefinancial.saveio.feature.conversor.ui.ConversorScreen
import com.savefinancial.saveio.feature.importar.ui.ImportarScreen
import com.savefinancial.saveio.feature.presupuestos.ui.PresupuestosScreen
import com.savefinancial.saveio.feature.seguridad.ui.PantallaBloqueo
import com.savefinancial.saveio.feature.seguridad.ui.SeguridadScreen
import com.savefinancial.saveio.feature.sincronizacion.ui.PendientesScreen
import com.savefinancial.saveio.feature.sincronizacion.ui.sincronizar
import com.savefinancial.saveio.feature.tendencias.ui.TendenciasScreen
import com.savefinancial.saveio.feature.vencimientos.ui.VencimientosScreen
import com.savefinancial.saveio.servicios
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

val LocalApp = staticCompositionLocalOf<AppViewModel> { error("AppViewModel no provisto") }
val LocalPreferencias = staticCompositionLocalOf { Preferencias() }

@Composable
fun SaveIORoot(vm: AppViewModel = viewModel()) {
    val alerts = remember { AlertController() }
    var showSplash by rememberSaveable { mutableStateOf(true) }
    val servicios = androidx.compose.ui.platform.LocalContext.current.servicios
    var preferencias by remember { mutableStateOf(servicios.preferencias.leer()) }
    var bloqueada by rememberSaveable { mutableStateOf(servicios.bloqueo.activo) }
    var salida by remember { mutableStateOf<Instant?>(null) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { salida = Instant.now() }
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        if (salida != null && servicios.banderas.activa(Bandera.BLOQUEO_PIN) && servicios.bloqueo.debeBloquear(salida, preferencias.minutosBloqueo)) bloqueada = true
    }

    // Íconos claros en la barra de estado sobre pantallas con encabezado oscuro
    val view = androidx.compose.ui.platform.LocalView.current
    val darkTop = !showSplash && vm.session is SessionState.LoggedIn && !vm.passwordRecovery &&
        vm.current in setOf(Route.Home, Route.Gastos, Route.Ingresos, Route.NuevoGasto, Route.NuevoIngreso, Route.Informe)
    LaunchedEffect(darkTop) {
        val window = (view.context as? android.app.Activity)?.window ?: return@LaunchedEffect
        androidx.core.view.WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTop
    }

    CompositionLocalProvider(LocalApp provides vm, LocalAlerts provides alerts, LocalPreferencias provides preferencias) {
        Box(Modifier.fillMaxSize().background(C.bg)) {
            when (vm.session) {
                SessionState.Loading -> Unit
                SessionState.LoggedOut -> AuthFlow(vm)
                is SessionState.LoggedIn -> if (bloqueada && servicios.bloqueo.activo && servicios.banderas.activa(Bandera.BLOQUEO_PIN)) {
                    PantallaBloqueo(servicios.bloqueo, onDesbloquear = { bloqueada = false }) {
                        servicios.bloqueo.olvidar()
                        bloqueada = false
                        vm.signOut()
                    }
                } else MainFlow(vm) { preferencias = it }
            }
            if (showSplash) com.savefinancial.saveio.ui.components.AuthSplash { showSplash = false }
        }
        AlertHost(alerts)
    }
}

@Composable
private fun AuthFlow(vm: AppViewModel) {
    BackHandler(enabled = vm.authStack.size > 1) { vm.backAuth() }
    AnimatedContent(vm.currentAuth, transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) }, label = "auth") { r ->
        when (r) {
            AuthRoute.Login -> LoginScreen()
            AuthRoute.Register -> RegisterScreen()
            AuthRoute.ResetPassword -> ResetPasswordScreen()
        }
    }
}

@Composable
private fun MainFlow(vm: AppViewModel, onPreferencias: (Preferencias) -> Unit) {
    if (vm.passwordRecovery) { CambiarPasswordScreen(recovery = true); return }
    BackHandler(enabled = vm.stack.size > 1) { vm.back() }
    // Movimientos recurrentes vencidos: se registran al abrir la app (una vez cargadas las carteras)
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val alerts = com.savefinancial.saveio.ui.components.LocalAlerts.current
    val servicios = ctx.servicios
    val preferencias = LocalPreferencias.current
    LaunchedEffect(vm.carterasLoaded) {
        if (!vm.carterasLoaded || vm.carteras.isEmpty()) return@LaunchedEffect
        val avisos = mutableListOf<String>()
        val n = RecurrentesRunner.ejecutar(ctx, vm.carteras.map { it.id }.toSet())
        if (n > 0) avisos += if (n == 1) "Se registró 1 movimiento recurrente." else "Se registraron $n movimientos recurrentes."
        if (servicios.banderas.activa(Bandera.MOVIMIENTOS_SIN_CONEXION) && servicios.cola.pendientes().isNotEmpty()) {
            val r = sincronizar(servicios.cola)
            servicios.analitica.registrar(Evento.SincronizacionTerminada(r.enviadas, r.pendientes))
            if (r.enviadas > 0) avisos += if (r.enviadas == 1) "Se envió 1 movimiento guardado sin conexión." else "Se enviaron ${r.enviadas} movimientos guardados sin conexión."
        }
        if (n > 0 || avisos.isNotEmpty()) vm.triggerRefresh()
        val hoy = LocalDate.now().toString()
        if (servicios.banderas.activa(Bandera.VENCIMIENTOS) && servicios.ajustes.texto(AVISO_VENCIMIENTOS) != hoy) {
            val porAtender = servicios.vencimientos.porAtender(preferencias.diasAviso)
            if (porAtender.isNotEmpty()) {
                servicios.ajustes.guardarTexto(AVISO_VENCIMIENTOS, hoy)
                avisos += if (porAtender.size == 1) "Tienes 1 pago vencido o por vencer: ${porAtender.first().vencimiento.nombre}." else "Tienes ${porAtender.size} pagos vencidos o por vencer."
            }
        }
        if (avisos.isNotEmpty()) alerts.show("Novedades", avisos.joinToString("\n"))
    }
    LaunchedEffect(vm.current) { servicios.analitica.registrar(Evento.PantallaVista(vm.current.name)) }
    Box(Modifier.fillMaxSize()) {
        // El contenido termina detrás de la barra flotante (efecto vidrio)
        val sinBarra = vm.current == Route.NuevoGasto || vm.current == Route.NuevoIngreso
        Box(Modifier.fillMaxSize().padding(bottom = if (sinBarra) 0.dp else 84.dp)) {
            AnimatedContent(vm.current, transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(100)) }, label = "main") { r ->
                when (r) {
                    Route.Home -> HomeScreen()
                    Route.Gastos -> GastosScreen()
                    Route.NuevoGasto -> NuevoGastoScreen()
                    Route.Ingresos -> IngresosScreen()
                    Route.Informe -> InformeScreen()
                    Route.Perfil -> PerfilScreen()
                    Route.Miembros -> MiembrosScreen()
                    Route.Categorias -> CategoriasScreen()
                    Route.Exportar -> ExportarScreen()
                    Route.NuevoIngreso -> NuevoIngresoScreen()
                    Route.Privacidad -> PrivacidadScreen()
                    Route.Ayuda -> AyudaScreen()
                    Route.CambiarPassword -> CambiarPasswordScreen(recovery = false)
                    Route.Carteras -> CarterasScreen()
                    Route.Recurrentes -> com.savefinancial.saveio.ui.screens.RecurrentesScreen()
                    Route.Dividir -> com.savefinancial.saveio.ui.screens.DividirScreen()
                    Route.Presupuestos -> PresupuestosScreen(vm.activeCartera, preferencias.diaCorte) { vm.back() }
                    Route.Tendencias -> TendenciasScreen(vm.activeCartera, preferencias.diaCorte) { vm.back() }
                    Route.Calendario -> CalendarioScreen(vm.activeCartera) { vm.back() }
                    Route.Buscar -> BusquedaScreen(vm.activeCartera) { vm.back() }
                    Route.Vencimientos -> VencimientosScreen(preferencias.diasAviso) { vm.back() }
                    Route.Seguridad -> SeguridadScreen(
                        servicios.bloqueo, preferencias.minutosBloqueo, Preferencias.MINUTOS_BLOQUEO,
                        onMinutos = { m -> servicios.preferencias.guardar(preferencias.copy(minutosBloqueo = m)).valorOrNull()?.let(onPreferencias) },
                    ) { vm.back() }
                    Route.Importar -> ImportarScreen(vm.activeCartera, onBack = { vm.back() }) { n ->
                        servicios.analitica.registrar(Evento.ImportacionTerminada(n, 0))
                        vm.triggerRefresh()
                    }
                    Route.Conversor -> ConversorScreen(preferencias.moneda) { vm.back() }
                    Route.Pendientes -> PendientesScreen(servicios.cola, onSincronizado = { vm.triggerRefresh() }) { vm.back() }
                    Route.Ajustes -> AjustesScreen(servicios.preferencias, servicios.banderas, onPreferencias) { vm.back() }
                }
            }
        }
        // Barra flotante: píldora de vidrio + botón circular de acción (oculta en el teclado de montos)
        if (vm.current != Route.NuevoGasto && vm.current != Route.NuevoIngreso) {
            Row(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LiquidTabBar(
                    tabs = LIQUID_TABS,
                    selectedKey = if (vm.current == Route.Ingresos) Route.Gastos else vm.current,
                    onSelect = { vm.navigate(it as Route) },
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(10.dp))
                LiquidActionButton("add", "Nuevo gasto") { vm.navigate(Route.NuevoGasto) }
            }
        }
    }
}

// ── Barra inferior "liquid glass" ───────────────────────────────────────────
private val LIQUID_TABS = listOf(
    LiquidTab(Route.Home, "Inicio", "home-outline", "home"),
    LiquidTab(Route.Gastos, "Movimientos", "swap-horizontal", "swap-horizontal"),
    LiquidTab(Route.Carteras, "Carteras", "wallet-outline", "wallet"),
    LiquidTab(Route.Informe, "Informe", "bar-chart-outline", "bar-chart"),
)

private const val AVISO_VENCIMIENTOS = "vencimientos.ultimo_aviso"
