package com.financas.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.ui.theme.FinflowBackground
import com.financas.app.ui.theme.FinflowTextPrimary
import com.financas.app.ui.theme.LocalAppDesign
import kotlinx.coroutines.delay

@Composable
fun FinflowStartupSplash(onAnimationComplete: () -> Unit, modifier: Modifier = Modifier) {
    val growth = remember { Animatable(0f) }
    val fade = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        growth.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        delay(260)
        fade.animateTo(0f, tween(220))
        onAnimationComplete()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .alpha(fade.value)
            .background(FinflowBackground)
            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }, onClick = onAnimationComplete),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        DesignLogo(LocalAppDesign.current, 116.dp, Modifier.scale(0.7f + 0.3f * growth.value).alpha(growth.value))
        Text("Finflow", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = FinflowTextPrimary, modifier = Modifier.padding(top = 22.dp).alpha(growth.value))
    }
}
