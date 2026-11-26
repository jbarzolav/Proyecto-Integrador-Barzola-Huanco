package com.ejemplo.publicarproducto.view.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.ejemplo.publicarproducto.R

@Composable
fun AnimacionCorazonPulga(modifier: Modifier = Modifier, repetir: Boolean = false) {
    val composition = rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.pulga_corazon))
    LottieAnimation(
        composition = composition.value,
        modifier = modifier,
        iterations = if (repetir) LottieConstants.IterateForever else 1
    )
}
