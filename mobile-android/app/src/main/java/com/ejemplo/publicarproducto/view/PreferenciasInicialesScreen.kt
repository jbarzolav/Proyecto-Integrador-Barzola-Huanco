package com.ejemplo.publicarproducto.view

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DevicesOther
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class CategoriaInicio(val nombre: String, val icono: ImageVector)

private val categoriasDisponibles = listOf(
    CategoriaInicio("Accesorios", Icons.Filled.Watch),
    CategoriaInicio("Audio y video", Icons.Filled.Headphones),
    CategoriaInicio("Celulares y tablets", Icons.Filled.PhoneAndroid),
    CategoriaInicio("Componentes de PC", Icons.Filled.Memory),
    CategoriaInicio("Computadoras", Icons.Filled.Computer),
    CategoriaInicio("Electrónica", Icons.Filled.DevicesOther),
    CategoriaInicio("Periféricos", Icons.Filled.Keyboard),
    CategoriaInicio("Otros", Icons.Filled.Category)
)

private val AmarilloPulga = com.ejemplo.publicarproducto.view.theme.TurquesaGradienteInicio
private val NaranjaPulga = com.ejemplo.publicarproducto.view.theme.TurquesaTecsup
private val AzulPulga = com.ejemplo.publicarproducto.view.theme.TurquesaTecsup
private val FondoIntereses = Color(0xFFF5F6F8)
private val TextoIntereses = Color(0xFF242A32)

/** Personaliza las categorías sin cambiar el flujo de guardado del onboarding. */
@Composable
fun PreferenciasInicialesScreen(
    rol: String,
    seleccionInicial: Set<String>,
    onContinuar: (Set<String>) -> Unit
) {
    val vendedor = rol.equals("VENDEDOR", ignoreCase = true)
    val seleccionadas = remember(seleccionInicial) {
        mutableStateListOf<String>().apply { addAll(seleccionInicial) }
    }
    val conteo = seleccionadas.size

    Column(
        modifier = Modifier.fillMaxSize().background(FondoIntereses),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        EncabezadoIntereses(vendedor)

        Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        "Categorías",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextoIntereses
                    )
                    Text(
                        "Elige todas las que te interesen",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF68717E)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (conteo > 0) com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec else com.ejemplo.publicarproducto.view.theme.GrisTextoAccesible
                ) {
                    Text(
                        "$conteo elegidas",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (conteo > 0) AzulPulga else Color(0xFF68717E)
                    )
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 20.dp, end = 20.dp, top = 4.dp, bottom = 12.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(categoriasDisponibles, key = { it.nombre }) { categoria ->
                    val activa = categoria.nombre in seleccionadas
                    CategoriaInteresCard(
                        categoria = categoria,
                        activa = activa,
                        onClick = {
                            if (activa) seleccionadas.remove(categoria.nombre)
                            else seleccionadas.add(categoria.nombre)
                        }
                    )
                }
            }
        }

        Surface(
            color = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec,
            shadowElevation = 10.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth()
                    .padding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom).asPaddingValues())
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Button(
                    onClick = { onContinuar(seleccionadas.toSet()) },
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AzulPulga,
                        contentColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec
                    )
                ) {
                    Text(
                        if (conteo == 0) "Continuar" else "Continuar · $conteo",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                }
                Text(
                    "Podrás cambiar tus intereses cuando quieras.",
                    modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF68717E)
                )
            }
        }
    }
}

@Composable
private fun EncabezadoIntereses(vendedor: Boolean) {
    Box(
        modifier = Modifier.fillMaxWidth().background(
            Brush.horizontalGradient(listOf(AmarilloPulga, NaranjaPulga, com.ejemplo.publicarproducto.view.theme.FondoTurquesaSuave))
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 18.dp, top = 18.dp, bottom = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("PULGATEC", style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold, color = AzulPulga)
                    Text("·", color = Color(0xFF242A32))
                    Text("PARA TI", style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold, color = Color(0xFF242A32))
                }
                Spacer(Modifier.height(7.dp))
                Text(
                    if (vendedor) "Encuentra tu próximo\nproducto estrella" else "Tu próxima gran\ncompra empieza aquí",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 28.sp,
                    color = TextoIntereses
                )
                Text(
                    if (vendedor) "Elige qué quieres ofrecer" else "Elige qué te gustaría descubrir",
                    modifier = Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF242A32)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconosDecorativosIntereses()
            }
        }
    }
}

@Composable
private fun IconosDecorativosIntereses() {
    Box(modifier = Modifier.size(width = 100.dp, height = 100.dp)) {
        Surface(
            modifier = Modifier.align(Alignment.Center).size(68.dp),
            shape = RoundedCornerShape(22.dp), color = Color.White.copy(alpha = 0.88f),
            shadowElevation = 4.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Storefront, contentDescription = null,
                    tint = AzulPulga, modifier = Modifier.size(34.dp))
            }
        }
        Surface(
            modifier = Modifier.align(Alignment.TopEnd).size(32.dp),
            shape = CircleShape, color = Color.White
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Headphones, contentDescription = null,
                    tint = com.ejemplo.publicarproducto.view.theme.TurquesaTecsup, modifier = Modifier.size(18.dp))
            }
        }
        Surface(
            modifier = Modifier.align(Alignment.BottomStart).size(32.dp),
            shape = CircleShape, color = com.ejemplo.publicarproducto.view.theme.FondoTurquesaSuave
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.PhoneAndroid, contentDescription = null,
                    tint = AzulPulga, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun CategoriaInteresCard(
    categoria: CategoriaInicio,
    activa: Boolean,
    onClick: () -> Unit
) {
    val fondo by animateColorAsState(
        targetValue = if (activa) com.ejemplo.publicarproducto.view.theme.FondoTurquesaSuave else Color.White,
        animationSpec = tween(160), label = "fondo-categoria"
    )
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(78.dp).animateContentSize(tween(150)),
        shape = RoundedCornerShape(17.dp),
        border = BorderStroke(
            if (activa) 1.5.dp else 1.dp,
            if (activa) AzulPulga else Color(0xFFE4E7EC)
        ),
        colors = CardDefaults.cardColors(containerColor = fondo),
        elevation = CardDefaults.cardElevation(defaultElevation = if (activa) 2.dp else 0.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Surface(
                modifier = Modifier.size(38.dp),
                shape = RoundedCornerShape(12.dp),
                color = if (activa) AzulPulga else com.ejemplo.publicarproducto.view.theme.FondoTurquesaSuave
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        categoria.icono,
                        contentDescription = null,
                        tint = if (activa) com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec else Color(0xFF5A6573),
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
            Text(
                categoria.nombre,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (activa) FontWeight.Bold else FontWeight.Medium,
                lineHeight = 17.sp,
                color = TextoIntereses
            )
            if (activa) {
                Icon(Icons.Filled.Check, contentDescription = "Seleccionada",
                    tint = AzulPulga, modifier = Modifier.size(18.dp))
            }
        }
    }
}
