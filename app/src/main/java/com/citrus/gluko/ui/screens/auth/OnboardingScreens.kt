package com.citrus.gluko.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.citrus.gluko.navigation.Screen
import com.citrus.gluko.ui.theme.*

@Composable
fun Onboarding1Screen(navController: NavController) {
    OnboardingLayout(
        stepIndex = 0,
        icon = Icons.Outlined.MonitorHeart,
        iconBg = MintBackground,
        iconColor = TealPrimary,
        badge1Icon = Icons.Outlined.WaterDrop,
        badge1Text = "Glucosa",
        badge2Icon = Icons.Outlined.Favorite,
        badge2Text = "Presión",
        title = "Controla tu diabetes con\nacompañamiento inteligente",
        body = "GLUKO te ayuda a registrar glucosa, presión, alimentación y síntomas, conectándote con tu seguimiento diario de forma sencilla.",
        primaryLabel = "Continuar",
        onPrimary = { navController.navigate(Screen.Onboarding2.route) }
    )
}

@Composable
fun Onboarding2Screen(navController: NavController) {
    OnboardingLayout(
        stepIndex = 1,
        icon = Icons.Outlined.DocumentScanner,
        iconBg = Color(0xFFE8F4F8),
        iconColor = BlueSecondary,
        badge1Icon = Icons.Outlined.Accessibility,
        badge1Text = "Detección",
        badge2Icon = Icons.Outlined.Shield,
        badge2Text = "Prevención",
        title = "Prevención temprana del\npie diabético",
        body = "Captura imágenes guiadas de tus pies y recibe una alerta preventiva si se detectan señales de posible riesgo mediante inteligencia artificial.",
        primaryLabel = "Continuar",
        onPrimary = { navController.navigate(Screen.Onboarding3.route) }
    )
}

@Composable
fun Onboarding3Screen(navController: NavController) {
    OnboardingLayout(
        stepIndex = 2,
        icon = Icons.Outlined.People,
        iconBg = Color(0xFFF0F0FF),
        iconColor = Color(0xFF8B5CF6),
        badge1Icon = Icons.Outlined.LocalHospital,
        badge1Text = "Médico",
        badge2Icon = Icons.Outlined.Notifications,
        badge2Text = "Alertas",
        title = "Tu médico puede dar\nseguimiento",
        body = "Comparte tus registros, alertas e historial para recibir una atención más oportuna. Conecta con tu equipo de salud.",
        primaryLabel = "Crear cuenta",
        secondaryLabel = "Iniciar sesión",
        onPrimary = { navController.navigate(Screen.RoleSelection.route) },
        onSecondary = { navController.navigate(Screen.Auth.createRoute("login")) }
    )
}

@Composable
private fun OnboardingLayout(
    stepIndex: Int,
    icon: ImageVector,
    iconBg: Color,
    iconColor: Color,
    badge1Icon: ImageVector,
    badge1Text: String,
    badge2Icon: ImageVector,
    badge2Text: String,
    title: String,
    body: String,
    primaryLabel: String,
    secondaryLabel: String? = null,
    onPrimary: () -> Unit,
    onSecondary: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(60.dp))

        // Illustration area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(180.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = iconColor, modifier = Modifier.size(90.dp))
            }
            // Badge 1
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = 16.dp, y = 40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(badge1Icon, null, tint = TealPrimary, modifier = Modifier.size(16.dp))
                Text(badge1Text, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
            }
            // Badge 2
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-16).dp, y = (-40).dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(badge2Icon, null, tint = BlueSecondary, modifier = Modifier.size(16.dp))
                Text(badge2Text, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Step dots
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(3) { i ->
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (i == stepIndex) TealPrimary else Color(0xFFE5E7EB))
                        .size(if (i == stepIndex) 24.dp else 8.dp, 8.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            title,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            textAlign = TextAlign.Center,
            lineHeight = 34.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            body,
            fontSize = 15.sp,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            lineHeight = 22.sp
        )

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = onPrimary,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
        ) {
            Text(primaryLabel, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }

        if (secondaryLabel != null && onSecondary != null) {
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onSecondary,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TealPrimary)
            ) {
                Text(secondaryLabel, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            }
        }

        Spacer(modifier = Modifier.height(40.dp))
    }
}
