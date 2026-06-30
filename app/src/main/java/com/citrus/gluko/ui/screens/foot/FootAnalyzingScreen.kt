package com.citrus.gluko.ui.screens.foot

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.citrus.gluko.data.GlukoRepository
import com.citrus.gluko.navigation.Screen
import com.citrus.gluko.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun FootAnalyzingScreen(navController: NavController) {
    val context = LocalContext.current
    var stageIndex by remember { mutableStateOf(0) }

    val stages = listOf(
        Triple(Icons.Outlined.Image, "Revisando imágenes", RiskGreen),
        Triple(Icons.Outlined.Quiz, "Evaluando síntomas", TealPrimary),
        Triple(Icons.Outlined.History, "Comparando con historial", BlueSecondary),
        Triple(Icons.Outlined.NotificationsActive, "Generando alerta preventiva", RiskOrange),
    )

    LaunchedEffect(Unit) {
        repeat(stages.size) { i ->
            delay(900L)
            stageIndex = i + 1
        }
        delay(700L)
        val risk = GlukoRepository.getLatestFootDetection(context)?.riskLevel ?: "medium"
        navController.navigate(Screen.FootResult.createRoute(risk)) {
            popUpTo(Screen.FootReviewIntro.route) { inclusive = true }
        }
    }

    // Pulsing animation
    val infiniteTransition = rememberInfiniteTransition(label = "analyze")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )
    val ringAlpha by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring"
    )
    val ringScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ringScale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(AppBackground, Color(0xFFE8F8F5), AppBackground))
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(28.dp),
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            // Animated scan icon with rings
            Box(
                modifier = Modifier.size(160.dp),
                contentAlignment = Alignment.Center
            ) {
                // Outer ring
                Box(
                    modifier = Modifier
                        .size(140.dp)
                        .scale(ringScale)
                        .alpha(ringAlpha)
                        .clip(CircleShape)
                        .background(TealPrimary.copy(alpha = 0.08f))
                )
                // Inner circle
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .scale(scale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(listOf(MintBackground, Color(0xFFB2EEE6)))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.DocumentScanner, null,
                        tint = TealPrimary,
                        modifier = Modifier.size(58.dp)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "Analizando revisión",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Inteligencia artificial procesando\ntu revisión de pies…",
                    fontSize = 14.sp,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )
            }

            // Stage cards
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                stages.forEachIndexed { index, (icon, label, color) ->
                    val done = index < stageIndex
                    val active = index == stageIndex - 1
                    val itemAlpha by animateFloatAsState(
                        targetValue = if (done || active) 1f else 0.5f,
                        animationSpec = tween(400),
                        label = "itemAlpha_$index"
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(itemAlpha)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                when {
                                    done -> color.copy(alpha = 0.10f)
                                    active -> color.copy(alpha = 0.06f)
                                    else -> Color(0xFFF1F5F9)
                                }
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (done) color.copy(alpha = 0.15f)
                                    else Color(0xFFE2E8F0)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (done) Icons.Outlined.CheckCircle else icon,
                                null,
                                tint = if (done) color else Color(0xFFCBD5E1),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                label,
                                fontSize = 14.sp,
                                fontWeight = if (active) FontWeight.Bold else if (done) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (done || active) TextPrimary else TextSecondary
                            )
                            if (active) {
                                Text("Procesando…", fontSize = 11.sp, color = color, fontWeight = FontWeight.Medium)
                            } else if (done) {
                                Text("Completado", fontSize = 11.sp, color = color, fontWeight = FontWeight.Medium)
                            }
                        }
                        if (done) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                        }
                    }
                }
            }

            // Progress indicator
            LinearProgressIndicator(
                progress = { stageIndex / stages.size.toFloat() },
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).height(6.dp),
                color = TealPrimary,
                trackColor = Color(0xFFE2E8F0)
            )
        }
    }
}
