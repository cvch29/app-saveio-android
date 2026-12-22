package com.savefinancial.saveio.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.savefinancial.saveio.data.Cartera
import com.savefinancial.saveio.data.MembershipRow
import com.savefinancial.saveio.data.Repo
import com.savefinancial.saveio.data.currentUserId
import com.savefinancial.saveio.data.supabase
import com.savefinancial.saveio.ui.components.customCategorias
import com.savefinancial.saveio.ui.components.parseDate
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.launch

enum class Route {
    Home, Gastos, NuevoGasto, Ingresos, Informe, Perfil, Miembros, Categorias, Exportar, NuevoIngreso, Privacidad, Ayuda, CambiarPassword, Carteras, Recurrentes, Dividir,
    Presupuestos, Tendencias, Calendario, Buscar, Vencimientos, Seguridad, Importar, Conversor, Pendientes, Ajustes,
}
enum class AuthRoute { Login, Register, ResetPassword }

sealed interface SessionState {
    data object Loading : SessionState
    data object LoggedOut : SessionState
    data class LoggedIn(val userId: String, val email: String) : SessionState
}

/**
 * Estado global de la app: sesión (app/_layout.tsx), carteras (CarteraContext en
 * app/(tabs)/_layout.tsx) y la navegación entre pantallas.
 */
class AppViewModel : ViewModel() {
    var session by mutableStateOf<SessionState>(SessionState.Loading)
        private set

    var carteras by mutableStateOf<List<Cartera>>(emptyList())
        private set
    var activeCartera by mutableStateOf<Cartera?>(null)
    var refreshTrigger by mutableIntStateOf(0)
        private set
    /** true cuando terminó la primera carga de carteras (evita mostrar "sin cartera" mientras carga). */
    var carterasLoaded by mutableStateOf(false)
        private set
    /** Invitaciones pendientes recibidas (badge de la campana). */
    var pendingInvites by mutableIntStateOf(0)
        private set

    /** true tras abrir el enlace saveio://reset-confirm: se pide la nueva contraseña. */
    var passwordRecovery by mutableStateOf(false)

    /** Pedidos desde otras pantallas para abrir las hojas de Inicio (nueva / renombrar / eliminar cartera). */
    /** Categoría elegida en "Registro rápido" para precargar el nuevo movimiento. */
    var quickCategory by mutableStateOf<String?>(null)
    var requestNewWallet by mutableStateOf(false)
    var requestRename by mutableStateOf(false)
    var requestDelete by mutableStateOf(false)

    val stack = mutableStateListOf(Route.Home)
    val authStack = mutableStateListOf(AuthRoute.Login)

    val current get() = stack.last()
    val currentAuth get() = authStack.last()

    init {
        viewModelScope.launch {
            supabase.auth.sessionStatus.collect { status ->
                when (status) {
                    is SessionStatus.Authenticated -> {
                        val user = status.session.user
                        val uid = user?.id ?: return@collect
                        val prev = session as? SessionState.LoggedIn
                        session = SessionState.LoggedIn(uid, user.email.orEmpty())
                        if (prev?.userId != uid) {
                            stack.clear(); stack.add(Route.Home)
                            activeCartera = null
                        }
                        // También tras renovar el token si la primera carga falló
                        if (prev?.userId != uid || carteras.isEmpty()) {
                            fetchCarteras()
                            loadCategorias()
                            loadPendingInvites()
                        }
                    }
                    is SessionStatus.NotAuthenticated -> {
                        session = SessionState.LoggedOut
                        carteras = emptyList(); activeCartera = null; customCategorias = emptyList(); carterasLoaded = false
                        passwordRecovery = false
                        authStack.clear(); authStack.add(AuthRoute.Login)
                    }
                    SessionStatus.Initializing -> Unit
                    is SessionStatus.RefreshFailure -> Unit // se mantiene el estado; supabase reintenta
                }
            }
        }
    }

    // ── Navegación ──────────────────────────────────────────────────────────
    fun navigate(route: Route) {
        if (stack.last() == route) return
        stack.remove(route)
        stack.add(route)
    }

    fun back(): Boolean {
        if (stack.size <= 1) return false
        stack.removeAt(stack.lastIndex); return true
    }

    fun navigateAuth(route: AuthRoute) { authStack.add(route) }
    fun replaceAuth(route: AuthRoute) { authStack.clear(); authStack.add(route) }
    fun backAuth(): Boolean {
        if (authStack.size <= 1) return false
        authStack.removeAt(authStack.lastIndex); return true
    }

    // ── Carteras ────────────────────────────────────────────────────────────
    fun triggerRefresh() {
        refreshTrigger++
        viewModelScope.launch { fetchCarteras(); loadPendingInvites() }
    }

    /** Generación de la última carga: descarta respuestas viejas que lleguen tarde. */
    private var fetchGen = 0

    suspend fun fetchCarteras(retry: Boolean = true) {
        val uid = currentUserId() ?: return
        val gen = ++fetchGen
        try {
            val owned = supabase.from("carteras").select {
                filter { eq("owner_id", uid) }
                order("created_at", Order.DESCENDING)
            }.decodeList<Cartera>()
            val map = LinkedHashMap<String, Cartera>()
            owned.forEach { map[it.id] = it.copy(myRole = "owner") }

            runCatching {
                val mem = supabase.from("cartera_miembros")
                    .select(Columns.list("cartera_id", "role")) { filter { eq("user_id", uid) } }
                    .decodeList<MembershipRow>()
                val sharedIds = mem.map { it.carteraId }.filter { it !in map }
                if (sharedIds.isNotEmpty()) {
                    val roles = mem.associate { it.carteraId to it.role }
                    supabase.from("carteras").select { filter { isIn("id", sharedIds) } }
                        .decodeList<Cartera>()
                        .forEach { map[it.id] = it.copy(myRole = roles[it.id] ?: "member") }
                }
            }

            val list = map.values.sortedByDescending { parseDate(it.createdAt)?.toEpochSecond() ?: 0L }
            // Una carga iniciada antes (p. ej. antes de crear una cartera) no debe pisar a la más reciente:
            // con la lista vieja no encontraba la cartera activa y volvía a la primera en silencio.
            if (gen != fetchGen) return
            carteras = list
            carterasLoaded = true
            val prev = activeCartera
            activeCartera = if (prev != null) list.find { it.id == prev.id } ?: list.firstOrNull() else list.firstOrNull()
        } catch (_: Exception) {
            // Reintento único (p. ej. token renovándose); sin red se mantiene lo último cargado
            if (retry) { kotlinx.coroutines.delay(1500); fetchCarteras(retry = false) } else carterasLoaded = true
        }
    }

    /**
     * Crea una cartera y la deja activa. Corre en el scope del ViewModel: si el usuario navega
     * mientras se crea, la operación no se cancela a medias (antes la cartera se creaba pero
     * seguía activa la anterior, y los siguientes movimientos caían en ella).
     */
    fun createCartera(nombre: String, onResult: (Throwable?) -> Unit) = viewModelScope.launch {
        val uid = currentUserId() ?: return@launch
        try {
            val c = Repo.createCartera(nombre, uid)
            activeCartera = c
            fetchCarteras()
            activeCartera = carteras.find { it.id == c.id } ?: c
            onResult(null)
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            onResult(e)
        }
    }

    suspend fun loadPendingInvites() {
        val email = com.savefinancial.saveio.data.currentUserEmail().ifBlank { return }
        runCatching {
            supabase.from("invitaciones").select(Columns.list("id")) {
                filter { eq("invited_email", email); eq("status", "pending") }
            }.decodeList<com.savefinancial.saveio.data.IdRow>().size
        }.onSuccess { pendingInvites = it }
    }

    suspend fun loadCategorias() {
        val uid = currentUserId() ?: return
        runCatching { Repo.categorias(uid) }.onSuccess { customCategorias = it }
    }

    fun signOut() = viewModelScope.launch { runCatching { supabase.auth.signOut() } }
}
