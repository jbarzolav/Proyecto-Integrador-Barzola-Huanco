package com.ejemplo.publicarproducto.view

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ejemplo.publicarproducto.view.components.MascotaBienvenida
import com.ejemplo.publicarproducto.view.theme.CiruelaSuperficie
import com.ejemplo.publicarproducto.view.theme.FondoNeutro
import com.ejemplo.publicarproducto.view.theme.TextoPrincipal
import com.ejemplo.publicarproducto.view.theme.CoralPulgaTecVivo
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTec
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecSuave
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecOscuro
import com.ejemplo.publicarproducto.view.theme.TextoSobreCiruela

private val FondoAutenticacion = FondoNeutro
private val SuperficieAutenticacion = CiruelaSuperficie
private val TextoAutenticacion = TextoPrincipal

@Composable
internal fun PantallaAutenticacion(
    titulo: String,
    descripcion: String,
    contenido: @Composable ColumnScope.() -> Unit
) {
    val entradaCabecera = remember { Animatable(0f) }
    val entradaFormulario = remember { Animatable(0f) }
    LaunchedEffect(titulo) {
        entradaCabecera.animateTo(1f, tween(620, easing = FastOutSlowInEasing))
        entradaFormulario.animateTo(1f, spring(dampingRatio = 0.82f, stiffness = 190f))
    }
    Column(
        modifier = Modifier.fillMaxSize().background(FondoAutenticacion)
            .verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.secondary, MaterialTheme.shapes.large)
                .padding(horizontal = 18.dp, vertical = 12.dp).graphicsLayer {
                alpha = entradaCabecera.value
                scaleX = 0.94f + entradaCabecera.value * 0.06f
                scaleY = 0.94f + entradaCabecera.value * 0.06f
            },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("PULGATEC", color = com.ejemplo.publicarproducto.view.theme.TurquesaTexto,
                    style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(6.dp))
                Text(titulo, color = TextoAutenticacion,
                    style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(5.dp))
                Text(descripcion, color = TextoAutenticacion.copy(alpha = 0.76f),
                    style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.width(4.dp))
            MascotaBienvenida(alto = 142.dp)
        }
        Spacer(Modifier.height(12.dp))
        Card(
            modifier = Modifier.fillMaxWidth().graphicsLayer {
                alpha = entradaFormulario.value
                translationY = (1f - entradaFormulario.value) * 28f
            },
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            colors = CardDefaults.cardColors(containerColor = SuperficieAutenticacion, contentColor = TextoAutenticacion)
        ) {
            Column(
                Modifier.fillMaxWidth().padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = contenido
            )
        }
    }
}

@Composable
internal fun coloresCamposAutenticacion() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = TextoAutenticacion,
    unfocusedTextColor = TextoAutenticacion,
    focusedBorderColor = RojoPulgaTec,
    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
    focusedLabelColor = RojoPulgaTec,
    unfocusedLabelColor = TextoAutenticacion.copy(alpha = 0.78f),
    focusedPlaceholderColor = TextoAutenticacion.copy(alpha = 0.56f),
    unfocusedPlaceholderColor = TextoAutenticacion.copy(alpha = 0.56f),
    cursorColor = RojoPulgaTec,
    focusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedContainerColor = MaterialTheme.colorScheme.surface
)

@Composable
internal fun TextoErrorAutenticacion(texto: String) {
    Text(texto, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
}
