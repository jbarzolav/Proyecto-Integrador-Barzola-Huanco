package com.ejemplo.publicarproducto.view.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ejemplo.publicarproducto.R

/**
 * Vendedora fotorrealista que entra desde la derecha y abajo siguiendo un
 * arco corto, y termina quieta junto al saludo del inicio de sesión.
 */
@Composable
fun MascotaBienvenida(modifier: Modifier = Modifier, alto: Dp = 164.dp) {
    val progreso = remember { Animatable(0f) }
    val densidad = LocalDensity.current.density

    LaunchedEffect(Unit) {
        progreso.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1450, easing = FastOutSlowInEasing)
        )
    }

    Image(
        painter = painterResource(R.drawable.login_vendedora),
        contentDescription = "Vendedora de PulgaTec con un paquete listo para entregar",
        contentScale = ContentScale.Fit,
        modifier = modifier
            .size(width = alto * 0.78f, height = alto)
            .graphicsLayer {
                val t = progreso.value
                val inverso = 1f - t
                // Curva cuadrática: empieza abajo y a la derecha, sube con
                // suavidad y aterriza alineada en el costado del formulario.
                val anchoPx = alto.value * 0.78f * densidad
                val altoPx = alto.value * densidad
                translationX = (inverso * inverso * 0.52f + 2f * inverso * t * 0.22f) * anchoPx
                translationY = (inverso * inverso * 0.46f - 2f * inverso * t * 0.18f) * altoPx
                val escala = 0.86f + 0.14f * t
                scaleX = escala
                scaleY = escala
                rotationZ = (1f - t) * 7f
                alpha = (t / 0.24f).coerceIn(0f, 1f)
            }
    )
}
