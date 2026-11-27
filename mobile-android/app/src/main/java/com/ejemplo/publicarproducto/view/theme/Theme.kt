package com.ejemplo.publicarproducto.view.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Tema visual de PulgaTec (rediseño UI/UX).
 * Los colores de marca y sus variantes viven en Color.kt; las pantallas
 * reutilizan estos tokens para conservar contraste y consistencia.
 */
private val EsquemaPulgaTec = lightColorScheme(
    primary = RojoPulgaTec,
    onPrimary = Color.White,
    primaryContainer = RojoPulgaTecSuave,
    onPrimaryContainer = RojoPulgaTecOscuro,
    secondary = RojoPulgaTecOscuro,
    onSecondary = Color.White,
    secondaryContainer = RosaCiruelaSuave,
    onSecondaryContainer = RojoPulgaTecOscuro,
    tertiary = CoralPulgaTecMedio,
    onTertiary = TextoPrincipal,
    tertiaryContainer = RojoPulgaTecSuave,
    onTertiaryContainer = RojoPulgaTecOscuro,
    background = FondoNeutro,
    onBackground = TextoPrincipal,
    surface = GrisTarjeta,
    onSurface = TextoPrincipal,
    surfaceVariant = GrisTarjeta,
    onSurfaceVariant = GrisTexto,
    outline = GrisBordeInteractivo,
    outlineVariant = GrisBorde,
    error = RojoError,
    onError = Color.White,
    errorContainer = RojoErrorFondo,
    onErrorContainer = RojoTextoOscuro
)

private val TipografiaPulgaTec = Typography().run {
    copy(
        headlineSmall = headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.SemiBold),
        titleSmall = titleSmall.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = labelLarge.copy(fontWeight = FontWeight.SemiBold)
    )
}

private val FormasPulgaTec = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun PulgaTecTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EsquemaPulgaTec,
        typography = TipografiaPulgaTec,
        shapes = FormasPulgaTec,
        content = content
    )
}
