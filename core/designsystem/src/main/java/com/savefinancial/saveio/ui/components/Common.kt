package com.savefinancial.saveio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.savefinancial.saveio.ui.theme.C

// ── Alertas (equivalente a Alert.alert) ─────────────────────────────────────
enum class AlertStyle { Default, Cancel, Destructive }
data class AlertAction(val text: String, val style: AlertStyle = AlertStyle.Default, val onClick: () -> Unit = {})
data class AlertSpec(val title: String, val message: String, val actions: List<AlertAction>, val tag: String = "alert-message")

class AlertController {
    var current by mutableStateOf<AlertSpec?>(null)
        private set

    fun show(title: String, message: String = "", actions: List<AlertAction> = listOf(AlertAction("OK")), tag: String = "alert-message") {
        current = AlertSpec(title, message, actions, tag)
    }

    fun confirm(title: String, message: String, confirmText: String, onConfirm: () -> Unit) = show(
        title, message,
        listOf(AlertAction("Cancelar", AlertStyle.Cancel), AlertAction(confirmText, AlertStyle.Destructive, onConfirm)),
    )

    fun dismiss() { current = null }
}

val LocalAlerts = staticCompositionLocalOf { AlertController() }

@Composable
fun AlertHost(controller: AlertController) {
    val spec = controller.current ?: return
    val cancel = spec.actions.firstOrNull { it.style == AlertStyle.Cancel }
    val others = spec.actions.filter { it.style != AlertStyle.Cancel }
    AlertDialog(
        onDismissRequest = { controller.dismiss(); cancel?.onClick?.invoke() },
        containerColor = C.surface,
        title = { Text(spec.title, color = C.text, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
        text = if (spec.message.isNotBlank()) ({
            Text(spec.message, color = C.textMid, fontSize = 14.sp, modifier = Modifier.semantics { testTagsAsResourceId = true }.testTag(spec.tag))
        }) else null,
        confirmButton = {
            Row {
                others.forEach { a ->
                    TextButton(onClick = { controller.dismiss(); a.onClick() }) {
                        Text(a.text, color = if (a.style == AlertStyle.Destructive) C.red else C.primary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        dismissButton = cancel?.let { c ->
            { TextButton(onClick = { controller.dismiss(); c.onClick() }) { Text(c.text, color = C.textSub) } }
        },
    )
}

// ── Básicos ─────────────────────────────────────────────────────────────────
@Composable
fun Ico(name: String, size: Dp = 20.dp, tint: Color = C.text, modifier: Modifier = Modifier) =
    Icon(lucide(name), contentDescription = null, tint = tint, modifier = modifier.size(size))

@Composable
fun Ico(vector: ImageVector, size: Dp = 20.dp, tint: Color = C.text, modifier: Modifier = Modifier) =
    Icon(vector, contentDescription = null, tint = tint, modifier = modifier.size(size))

@Composable
@Suppress("UNUSED_PARAMETER")
fun IconBox(icon: String, color: Color, bg: Color, box: Dp = 40.dp, radius: Dp = 10.dp, iconSize: Dp = 18.dp) {
    // Ícono suelto en su color, sin recuadro ni fondo: el espacio `box` solo mantiene la alineación
    Box(Modifier.size(box), contentAlignment = Alignment.Center) { Ico(icon, iconSize + 3.dp, color) }
}

/** Sin sombra ni contorno: superficies planas. */
@Suppress("UNUSED_PARAMETER")
fun Modifier.softShadow(radius: Dp, elevation: Dp = 0.dp, color: Color = C.border): Modifier = this

/** Superficie estándar: blanca y plana sobre el fondo gris claro, sin borde. */
@Suppress("UNUSED_PARAMETER")
fun Modifier.card(radius: Dp = 12.dp, bordered: Boolean = true, shadow: Boolean = false): Modifier {
    val shape = RoundedCornerShape(16.dp)
    return this.clip(shape).background(C.surface)
}

fun Modifier.tap(enabled: Boolean = true, onClick: () -> Unit): Modifier =
    this.clickable(enabled = enabled, interactionSource = MutableInteractionSource(), indication = null, onClick = onClick)

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, color: Color = C.textSub, size: TextUnit = 13.sp) {
    Text(text, modifier = modifier, color = color, fontSize = if (size < 13.sp) 13.sp else size, fontWeight = FontWeight.SemiBold)
}

// ── Campo de texto ──────────────────────────────────────────────────────────
@Composable
fun AppField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    password: Boolean = false,
    background: Color = C.bg,
    borderColor: Color = C.border,
    radius: Dp = 10.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 13.dp, vertical = 13.dp),
    fontSize: TextUnit = 14.sp,
    autoFocus: Boolean = false,
    capitalize: Boolean = keyboardType == KeyboardType.Text,
    onDone: (() -> Unit)? = null,
    tag: String? = null,
) {
    val focus = remember { FocusRequester() }
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(radius.coerceAtMost(10.dp)))
            .background(background)
            .border(1.dp, borderColor, RoundedCornerShape(radius.coerceAtMost(10.dp)))
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Ico(leadingIcon, 16.dp, C.textMuted)
            Spacer(Modifier.width(8.dp))
        }
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(placeholder, color = C.textMuted, fontSize = fontSize)
            StateTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = TextStyle(color = C.text, fontSize = fontSize, fontFamily = com.savefinancial.saveio.ui.theme.Manrope),
                keyboardOptions = KeyboardOptions(
                    keyboardType = keyboardType,
                    capitalization = if (capitalize) KeyboardCapitalization.Sentences else KeyboardCapitalization.None,
                    autoCorrectEnabled = !(password || keyboardType == KeyboardType.Email || keyboardType == KeyboardType.Password),
                    imeAction = if (onDone != null) ImeAction.Done else ImeAction.Default,
                ),
                onDone = onDone,
                secure = keyboardType == KeyboardType.Password,
                hidden = password,
                modifier = Modifier.fillMaxWidth().focusRequester(focus).then(if (tag != null) Modifier.testTag(tag) else Modifier),
            )
        }
        trailing?.invoke()
    }
    if (autoFocus) LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
}

// ── Botones ─────────────────────────────────────────────────────────────────
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = C.primary,
    textColor: Color = Color.White,
    enabled: Boolean = true,
    radius: Dp = 10.dp,
    vertical: Dp = 14.dp,
    icon: String? = null,
    border: Color? = null,
    fontSize: TextUnit = 15.sp,
    shape: Shape = RoundedCornerShape(radius.coerceAtMost(10.dp)),
) {
    Row(
        modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f)
            .clip(shape)
            .background(color)
            .then(if (border != null) Modifier.border(1.dp, border, shape) else Modifier)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = vertical),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Ico(icon, 20.dp, textColor); Spacer(Modifier.width(8.dp)) }
        Text(text, color = textColor, fontWeight = FontWeight.Bold, fontSize = fontSize)
    }
}

@Composable
fun GhostButton(text: String, onClick: () -> Unit, color: Color = C.textMuted) {
    Text(
        text, color = color, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(12.dp),
    )
}

@Composable
@Suppress("UNUSED_PARAMETER")
fun SquareIconButton(icon: String, tint: Color, bg: Color, onClick: () -> Unit, size: Dp = 36.dp, radius: Dp = 10.dp, border: Color? = null, iconSize: Dp = 20.dp) {
    // Solo el ícono, sin recuadro. Si el botón era "relleno" (ícono blanco sobre color),
    // el ícono toma ese color para conservar el énfasis.
    val color = if (tint == Color.White) bg else tint
    Box(
        Modifier.size(size.coerceAtLeast(40.dp)).clip(CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Ico(icon, iconSize + 4.dp, color) }
}

@Composable
fun FilterChip(text: String, active: Boolean, onClick: () -> Unit, activeColor: Color = C.primary, activeBg: Color = C.primaryLt, icon: String? = null) {
    val shape = RoundedCornerShape(8.dp)
    Row(
        Modifier.clip(shape).background(if (active) activeBg else C.surface)
            .border(1.dp, if (active) activeColor else C.border, shape)
            .clickable(onClick = onClick).padding(horizontal = 13.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Ico(icon, 13.dp, if (active) activeColor else C.textMuted); Spacer(Modifier.width(4.dp)) }
        Text(text, color = if (active) activeColor else C.textMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

// ── Hoja inferior (Modal animationType="slide") ─────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSheet(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded)),
        containerColor = C.surface,
        scrimColor = Color.Black.copy(alpha = 0.25f),
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        dragHandle = {
            Box(Modifier.padding(top = 12.dp, bottom = 8.dp).size(40.dp, 4.dp).clip(CircleShape).background(C.border))
        },
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = 12.dp, bottom = 28.dp).navigationBarsPadding()) {
            content()
        }
    }
}

@Composable
fun SheetTitle(text: String, sub: String? = null) {
    Text(text, color = C.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp))
    if (sub != null) Text(sub, color = C.textSub, fontSize = 14.sp, lineHeight = 18.sp, modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp))
    else Spacer(Modifier.size(10.dp))
}

@Composable
fun EmptyState(icon: String, text: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)) {
        Ico(icon, 40.dp, C.textMuted)
        Text(text, color = C.textMuted, fontSize = 14.sp, textAlign = TextAlign.Center)
        action?.invoke()
    }
}

// ── Encabezado con botón atrás ──────────────────────────────────────────────
@Composable
fun ScreenHeader(title: String, sub: String? = null, onBack: () -> Unit, trailing: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp).padding(top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SquareIconButton("arrow-back", C.textSub, C.surface, onBack, radius = 12.dp, border = C.border)
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(title, color = C.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            if (sub != null) Text(sub, color = C.textMid, fontSize = 12.sp, maxLines = 1)
        }
        trailing()
    }
}

/**
 * Campo de texto sobre la API basada en estado (TextFieldState), manteniendo una interfaz
 * value/onValueChange. Para contraseñas usa BasicSecureTextField.
 */
@Composable
fun StateTextField(
    value: String,
    onValueChange: (String) -> Unit,
    textStyle: TextStyle,
    keyboardOptions: KeyboardOptions,
    modifier: Modifier = Modifier,
    onDone: (() -> Unit)? = null,
    secure: Boolean = false,
    hidden: Boolean = true,
    cursorColor: Color = C.primary,
    filter: ((String) -> String)? = null,
) {
    val state = rememberTextFieldState(value)
    val latestChange by rememberUpdatedState(onValueChange)
    val latestFilter by rememberUpdatedState(filter)
    // Último valor emitido por el propio campo: permite distinguir cambios externos
    // (p. ej. limpiar el formulario) de los que provienen de lo que el usuario escribe.
    val emitted = remember { arrayOf(value) }
    // estado externo → campo: solo si el valor no lo produjo el propio campo
    LaunchedEffect(value) {
        if (value != emitted[0] && state.text.toString() != value) {
            emitted[0] = value
            state.setTextAndPlaceCursorAtEnd(value)
        }
    }
    // campo → estado externo
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.collect { t ->
            val f = latestFilter?.invoke(t) ?: t
            if (f != t) { state.setTextAndPlaceCursorAtEnd(f); return@collect }
            if (f != emitted[0]) { emitted[0] = f; latestChange(f) }
        }
    }
    val action = KeyboardActionHandler { onDone?.invoke() }
    if (secure) {
        BasicSecureTextField(
            state = state, modifier = modifier, textStyle = textStyle, keyboardOptions = keyboardOptions,
            onKeyboardAction = action, cursorBrush = SolidColor(cursorColor),
            textObfuscationMode = if (hidden) TextObfuscationMode.RevealLastTyped else TextObfuscationMode.Visible,
        )
    } else {
        BasicTextField(
            state = state, modifier = modifier, textStyle = textStyle, keyboardOptions = keyboardOptions,
            onKeyboardAction = action, lineLimits = TextFieldLineLimits.SingleLine, cursorBrush = SolidColor(cursorColor),
        )
    }
}
