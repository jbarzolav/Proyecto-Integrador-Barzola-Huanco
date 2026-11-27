package com.ejemplo.publicarproducto.view

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val categoriasDisponibles = listOf(
    "Accesorios", "Audio y video", "Celulares y tablets", "Componentes de PC",
    "Computadoras", "Electrónica", "Periféricos", "Otros"
)

/** Primera experiencia autenticada: recoge intereses de compra o categorías de venta. */
@Composable
fun PreferenciasInicialesScreen(
    rol: String,
    seleccionInicial: Set<String>,
    onContinuar: (Set<String>) -> Unit
) {
    val vendedor = rol.equals("VENDEDOR", ignoreCase = true)
    val seleccionadas = remember(seleccionInicial) { mutableStateListOf<String>().apply { addAll(seleccionInicial) } }
    val colorSeleccionado = MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = RoundedCornerShape(18.dp), color = colorSeleccionado.copy(alpha = 0.12f)) {
                Icon(
                    imageVector = if (vendedor) Icons.Default.Storefront else Icons.Default.Tune,
                    contentDescription = null,
                    tint = colorSeleccionado,
                    modifier = Modifier.padding(13.dp).size(25.dp)
                )
            }
            Column {
                Text("PulgaTec", style = MaterialTheme.typography.labelLarge, color = colorSeleccionado)
                Text("Personaliza tu inicio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(2.dp))
        Text(
            if (vendedor) "¿Qué categorías te interesa vender?" else "¿Qué te gustaría descubrir?",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            if (vendedor) {
                "Elige tus rubros. Te los dejaremos a mano para explorar el mercado y preparar tus publicaciones."
            } else {
                "Elige tus intereses para tener esas categorías a mano cuando explores productos."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Tune, contentDescription = null, tint = colorSeleccionado)
                Text(
                    if (seleccionadas.isEmpty()) "Selecciona una o más categorías" else "${seleccionadas.size} categorías seleccionadas",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(categoriasDisponibles) { categoria ->
                val activa = categoria in seleccionadas
                Card(
                    onClick = {
                        if (activa) seleccionadas.remove(categoria) else seleccionadas.add(categoria)
                    },
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(
                        if (activa) 2.dp else 1.dp,
                        if (activa) colorSeleccionado else MaterialTheme.colorScheme.outlineVariant
                    ),
                    colors = CardDefaults.cardColors(
                        containerColor = if (activa) colorSeleccionado.copy(alpha = 0.10f)
                        else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(76.dp).padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            categoria,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (activa) FontWeight.Bold else FontWeight.Medium
                        )
                        if (activa) Icon(Icons.Default.Check, contentDescription = "Seleccionada", tint = colorSeleccionado)
                    }
                }
            }
        }

        Button(
            onClick = { onContinuar(seleccionadas.toSet()) },
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            Text(if (seleccionadas.isEmpty()) "Continuar" else "Continuar con mis intereses")
        }
        Text(
            "Luego podrás usar tus categorías como filtros rápidos del catálogo.",
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
