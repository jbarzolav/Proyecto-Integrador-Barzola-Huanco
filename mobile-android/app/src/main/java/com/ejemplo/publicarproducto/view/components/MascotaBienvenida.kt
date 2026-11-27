package com.ejemplo.publicarproducto.view.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecOscuro
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTec
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecOscuro
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecSuave

/** Mascota vectorial: entra, saluda una vez y permanece quieta junto al login. */
@Composable
fun MascotaBienvenida(modifier: Modifier = Modifier, alto: Dp = 164.dp) {
    val entrada = remember { Animatable(0f) }
    val saludo = remember { Animatable(0f) }
    val zoom = remember { Animatable(0f) }
    val densidad = LocalDensity.current.density

    LaunchedEffect(Unit) {
        entrada.animateTo(1f, tween(720, easing = FastOutSlowInEasing))
        zoom.animateTo(1f, tween(440, easing = FastOutSlowInEasing))
        repeat(2) { ciclo ->
            saludo.animateTo(1f, tween(170))
            saludo.animateTo(-0.48f, tween(190))
            if (ciclo == 0) saludo.animateTo(0.68f, tween(170))
        }
        zoom.animateTo(0.56f, spring(dampingRatio = 0.78f, stiffness = 190f))
        saludo.animateTo(0f, spring(dampingRatio = 0.68f, stiffness = 280f))
    }

    Canvas(
        modifier = modifier
            .size(width = alto * 0.88f, height = alto)
            .graphicsLayer {
                translationY = (1f - entrada.value) * 22f * densidad
                alpha = entrada.value
            }
    ) {
        val unit = minOf(size.width / 140f, size.height / 164f)
        fun x(value: Float) = value * unit
        fun y(value: Float) = value * unit

        // Sombra/halo pastel detrás del personaje.
        drawCircle(
            color = RojoPulgaTecSuave.copy(alpha = 0.88f),
            radius = x(62f),
            center = androidx.compose.ui.geometry.Offset(x(70f), y(88f))
        )

        // Piernas y zapatos.
        drawLine(RojoPulgaTec, androidx.compose.ui.geometry.Offset(x(58f), y(129f)),
            androidx.compose.ui.geometry.Offset(x(54f), y(150f)), strokeWidth = x(10f), cap = StrokeCap.Round)
        drawLine(RojoPulgaTec, androidx.compose.ui.geometry.Offset(x(82f), y(129f)),
            androidx.compose.ui.geometry.Offset(x(86f), y(150f)), strokeWidth = x(10f), cap = StrokeCap.Round)
        drawLine(RojoPulgaTec, androidx.compose.ui.geometry.Offset(x(54f), y(150f)),
            androidx.compose.ui.geometry.Offset(x(43f), y(151f)), strokeWidth = x(9f), cap = StrokeCap.Round)
        drawLine(RojoPulgaTec, androidx.compose.ui.geometry.Offset(x(86f), y(150f)),
            androidx.compose.ui.geometry.Offset(x(97f), y(151f)), strokeWidth = x(9f), cap = StrokeCap.Round)

        // Cuerpo de la mascota.
        drawRoundRect(
            color = RojoPulgaTec,
            topLeft = androidx.compose.ui.geometry.Offset(x(39f), y(76f)),
            size = androidx.compose.ui.geometry.Size(x(62f), y(60f)),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(x(23f))
        )
        drawRoundRect(
            color = Color.White,
            topLeft = androidx.compose.ui.geometry.Offset(x(51f), y(91f)),
            size = androidx.compose.ui.geometry.Size(x(38f), y(27f)),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(x(10f))
        )
        drawCircle(RojoPulgaTec, radius = x(4f), center = androidx.compose.ui.geometry.Offset(x(61f), y(104f)))
        drawCircle(RojoPulgaTec, radius = x(4f), center = androidx.compose.ui.geometry.Offset(x(79f), y(104f)))

        // Brazo derecho saluda y luego termina en posición de descanso.
        val angulo = saludo.value
        val manoX = 117f + (angulo * 8f)
        val manoY = 78f - (angulo * 12f)
        drawLine(RojoPulgaTec, androidx.compose.ui.geometry.Offset(x(94f), y(88f)),
            androidx.compose.ui.geometry.Offset(x(manoX), y(manoY)), strokeWidth = x(10f), cap = StrokeCap.Round)
        drawCircle(RojoPulgaTec, radius = x(7f), center = androidx.compose.ui.geometry.Offset(x(manoX), y(manoY)))
        drawLine(RojoPulgaTec, androidx.compose.ui.geometry.Offset(x(45f), y(89f)),
            androidx.compose.ui.geometry.Offset(x(28f), y(108f)), strokeWidth = x(9f), cap = StrokeCap.Round)
        drawCircle(RojoPulgaTec, radius = x(6f), center = androidx.compose.ui.geometry.Offset(x(28f), y(108f)))

        // Cabeza, ojos y sonrisa.
        drawCircle(RojoPulgaTec, radius = x(34f), center = androidx.compose.ui.geometry.Offset(x(70f), y(48f)))
        drawRoundRect(color = RojoPulgaTecSuave, topLeft = androidx.compose.ui.geometry.Offset(x(50f), y(24f)),
            size = androidx.compose.ui.geometry.Size(x(40f), y(13f)),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(x(7f)))
        drawCircle(Color.White, radius = x(4f), center = androidx.compose.ui.geometry.Offset(x(59f), y(48f)))
        drawCircle(Color.White, radius = x(4f), center = androidx.compose.ui.geometry.Offset(x(81f), y(48f)))
        drawCircle(RojoPulgaTecOscuro, radius = x(1.8f), center = androidx.compose.ui.geometry.Offset(x(60f), y(48f)))
        drawCircle(RojoPulgaTecOscuro, radius = x(1.8f), center = androidx.compose.ui.geometry.Offset(x(82f), y(48f)))
        drawArc(
            color = Color.White,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = androidx.compose.ui.geometry.Offset(x(61f), y(52f)),
            size = androidx.compose.ui.geometry.Size(x(18f), y(12f)),
            style = Stroke(width = x(2.4f), cap = StrokeCap.Round)
        )
    }
}

