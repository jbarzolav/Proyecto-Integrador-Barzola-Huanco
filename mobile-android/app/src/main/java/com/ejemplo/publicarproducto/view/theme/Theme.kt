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
import androidx.compose.ui.unit.sp

/** Sistema visual PulgaTec basado en superficies claras, azul de acción y amarillo de marca. */
private val EsquemaPulgaTec = lightColorScheme(
    primary = RojoPulgaTec,
    onPrimary = Color.White,
    primaryContainer = RojoPulgaTecSuave,
    onPrimaryContainer = Color(0xFF174EA6),
    secondary = CoralPulgaTecVivo,
    onSecondary = TextoPrincipal,
    secondaryContainer = Color(0xFFFFF6CC),
    onSecondaryContainer = TextoPrincipal,
    tertiary = CoralPulgaTecMedio,
    onTertiary = Color.White,
    tertiaryContainer = VerdeExitoFondo,
    onTertiaryContainer = VerdeExito,
    background = FondoNeutro,
    onBackground = TextoPrincipal,
    surface = GrisTarjeta,
    onSurface = TextoPrincipal,
    surfaceVariant = RosaCiruelaSuave,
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
        headlineMedium = headlineMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 34.sp),
        headlineSmall = headlineSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 30.sp),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.Medium),
        titleSmall = titleSmall.copy(fontWeight = FontWeight.Medium),
        labelLarge = labelLarge.copy(fontWeight = FontWeight.SemiBold)
    )
}

private val FormasPulgaTec = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun PulgaTecTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = EsquemaPulgaTec, typography = TipografiaPulgaTec, shapes = FormasPulgaTec, content = content)
}
