package com.financas.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.financas.app.R
import com.financas.app.core.i18n.tr
import com.financas.app.domain.model.AppDesign

@Composable
fun AppDesign.localizedName(): String = when (this) {
    AppDesign.BLOCKS -> tr("Blocos", "Blocks")
    AppDesign.CLASSIC -> tr("Clássico", "Classic")
    AppDesign.STATEMENT -> tr("Extrato", "Statement")
    AppDesign.LEVEL -> tr("Nível", "Level")
}

@Composable
fun DesignLogo(design: AppDesign, size: Dp, modifier: Modifier = Modifier) {
    val (background, foreground) = when (design) {
        AppDesign.BLOCKS -> R.drawable.ic_launcher_background to R.drawable.ic_launcher_foreground
        AppDesign.CLASSIC -> R.drawable.ic_launcher_classic_background to R.drawable.ic_launcher_classic_foreground
        AppDesign.STATEMENT -> R.drawable.ic_launcher_statement_background to R.drawable.ic_launcher_statement_foreground
        AppDesign.LEVEL -> R.drawable.ic_launcher_level_background to R.drawable.ic_launcher_level_foreground
    }
    Box(modifier.size(size).clip(RoundedCornerShape(percent = 24)), contentAlignment = Alignment.Center) {
        Image(painterResource(background), contentDescription = null, modifier = Modifier.requiredSize(size * 1.5f))
        Image(painterResource(foreground), contentDescription = null, modifier = Modifier.requiredSize(size * 1.5f))
    }
}
