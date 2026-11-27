package com.ejemplo.publicarproducto.view

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTec
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecSuave
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecOscuro
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class ParticulaLogo(val origen: Offset, val destino: Offset, val color: Color)

/** Intro de marca: las partículas forman la bolsa y dan paso al login automáticamente. */
@Composable
fun PantallaIntro(onFinalizar: () -> Unit) {
    val progreso = remember { Animatable(0f) }
    val texto = remember { Animatable(0f) }
    val particulas = remember { crearParticulasLogo() }

    LaunchedEffect(Unit) {
        progreso.animateTo(1f, tween(4450, easing = FastOutSlowInEasing))
        texto.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
        delay(450)
        onFinalizar()
    }

    Box(
        modifier = Modifier.fillMaxSize().background(
            RojoPulgaTecOscuro
        ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val unit = minOf(size.width, size.height)
            val escala = unit * 0.28f
            val centroX = size.width * 0.5f
            val centroY = size.height * 0.5f - 4.5.dp.toPx()
            val t = progreso.value
            val disparo = (t / 0.12f).coerceIn(0f, 1f)
            val rearmado = ((t - 0.2f) / 0.8f).coerceIn(0f, 1f)
            val rearmadoSuave = rearmado * rearmado * (3f - 2f * rearmado)

            val bolsa = Path().apply {
                moveTo(centroX - escala * 0.24f, centroY - escala * 0.05f)
                lineTo(centroX + escala * 0.24f, centroY - escala * 0.05f)
                lineTo(centroX + escala * 0.26f, centroY + escala * 0.30f)
                lineTo(centroX - escala * 0.26f, centroY + escala * 0.30f)
                close()
            }
            val asa = Path().apply {
                moveTo(centroX - escala * 0.12f, centroY - escala * 0.05f)
                cubicTo(
                    centroX - escala * 0.12f, centroY - escala * 0.35f,
                    centroX + escala * 0.12f, centroY - escala * 0.35f,
                    centroX + escala * 0.12f, centroY - escala * 0.05f
                )
            }

            // Mismo ícono del splash en el primer fotograma para unir ambas fases.
            drawPath(bolsa, RojoPulgaTec.copy(alpha = 1f - disparo))
            drawPath(asa, RojoPulgaTecSuave.copy(alpha = 1f - disparo), style = Stroke(width = 4.dp.toPx()))

            particulas.forEach { particula ->
                val origen = Offset(particula.origen.x * size.width, particula.origen.y * size.height)
                val destino = Offset(
                    centroX + (particula.destino.x - 0.5f) * escala,
                    centroY + (particula.destino.y - 0.5f) * escala
                )
                val posicion = if (t < 0.12f) {
                    Offset(
                        destino.x + (origen.x - destino.x) * disparo,
                        destino.y + (origen.y - destino.y) * disparo
                    )
                } else {
                    Offset(
                        origen.x + (destino.x - origen.x) * rearmadoSuave,
                        origen.y + (destino.y - origen.y) * rearmadoSuave
                    )
                }
                val radio = (2.2f + 1.3f * rearmadoSuave) * density
                val alpha = if (t < 0.12f) 1f else 0.25f + 0.75f * rearmadoSuave
                drawCircle(particula.color.copy(alpha = alpha), radio, posicion)
            }

            val aparicionLinea = if (t < 0.12f) 1f - disparo
                else ((rearmadoSuave - 0.58f) / 0.42f).coerceIn(0f, 1f)
            drawPath(bolsa, RojoPulgaTecSuave.copy(alpha = aparicionLinea), style = Stroke(width = 3.dp.toPx()))
            drawPath(asa, RojoPulgaTecSuave.copy(alpha = aparicionLinea), style = Stroke(width = 4.dp.toPx()))
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.graphicsLayer {
                alpha = texto.value
                scaleX = 0.88f + texto.value * 0.12f
                scaleY = 0.88f + texto.value * 0.12f
                translationY = 124.dp.toPx()
            }
        ) {
            Text(
                "PULGATEC",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = MaterialTheme.typography.headlineMedium.letterSpacing,
                color = Color.White
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Compra y vende sin complicarte",
                style = MaterialTheme.typography.bodyMedium,
                color = RojoPulgaTecSuave
            )
        }
    }
}

private fun crearParticulasLogo(): List<ParticulaLogo> {
    val puntos = mutableListOf<Offset>()
    fun segmento(x1: Float, y1: Float, x2: Float, y2: Float, cantidad: Int) {
        for (i in 0 until cantidad) {
            val t = i.toFloat() / (cantidad - 1).coerceAtLeast(1)
            puntos += Offset(x1 + (x2 - x1) * t, y1 + (y2 - y1) * t)
        }
    }
    // Contorno de la bolsa, espaciado uniforme y suavizado por el trazo final.
    segmento(0.26f, 0.45f, 0.74f, 0.45f, 12)
    segmento(0.74f, 0.45f, 0.76f, 0.80f, 10)
    segmento(0.76f, 0.80f, 0.24f, 0.80f, 14)
    segmento(0.24f, 0.80f, 0.26f, 0.45f, 10)
    // Asa semicircular.
    for (i in 0..14) {
        val theta = PI - (PI * i / 14.0)
        puntos += Offset(
            0.5f + (cos(theta) * 0.12).toFloat(),
            0.45f - (sin(theta) * 0.30).toFloat()
        )
    }
    // Destellos que se reúnen cerca de la marca.
    puntos += listOf(
        Offset(0.18f, 0.36f), Offset(0.82f, 0.36f),
        Offset(0.16f, 0.62f), Offset(0.84f, 0.62f),
        Offset(0.5f, 0.81f), Offset(0.5f, 0.31f)
    )
    val azar = Random(247)
    return puntos.mapIndexed { index, point ->
        ParticulaLogo(Offset(azar.nextFloat(), azar.nextFloat()), point,
            if (index % 5 == 0) RojoPulgaTecSuave else RojoPulgaTec)
    }
}







