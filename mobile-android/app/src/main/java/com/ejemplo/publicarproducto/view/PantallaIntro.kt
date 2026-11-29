package com.ejemplo.publicarproducto.view

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ejemplo.publicarproducto.R
import kotlinx.coroutines.delay

/** Presentación breve de marca, sin partículas ni elementos que distraigan. */
@Composable
fun PantallaIntro(onFinalizar: () -> Unit) {
    val progreso = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        progreso.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        delay(380)
        onFinalizar()
    }

    Box(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                listOf(com.ejemplo.publicarproducto.view.theme.TurquesaGradienteInicio, com.ejemplo.publicarproducto.view.theme.TurquesaTecsup, com.ejemplo.publicarproducto.view.theme.FondoTurquesaSuave)
            )
        ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.graphicsLayer {
                alpha = progreso.value
                val escala = 0.96f + progreso.value * 0.04f
                scaleX = escala
                scaleY = escala
                translationY = (1f - progreso.value) * 10.dp.toPx()
            },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(R.drawable.pulgatec_splash_logo),
                contentDescription = "PulgaTec",
                modifier = Modifier.size(104.dp).background(Color.White, CircleShape).padding(7.dp)
            )
            Spacer(Modifier.height(16.dp))
            Text(
                "PULGATEC",
                fontWeight = FontWeight.ExtraBold,
                color = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Compra y vende sin complicarte",
                color = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec
            )
        }
    }
}
