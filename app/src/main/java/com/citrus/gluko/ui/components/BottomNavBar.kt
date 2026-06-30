package com.citrus.gluko.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.citrus.gluko.navigation.Screen
import com.citrus.gluko.ui.screens.auth.GlukoLogoMark
import com.citrus.gluko.ui.theme.*

data class BottomNavItem(val label: String, val icon: ImageVector, val route: String)

@Composable
fun BottomNavBar(navController: NavController, currentRoute: String?) {
    val items = listOf(
        BottomNavItem("Inicio", Icons.Outlined.Home, Screen.Home.route),
        BottomNavItem("Registros", Icons.Outlined.BarChart, Screen.Records.route),
        BottomNavItem("Asistente", Icons.Outlined.SupportAgent, Screen.Assistant.route),
        BottomNavItem("Perfil", Icons.Outlined.Person, Screen.Profile.route),
    )

    // Outer box accounts for system navigation bar (gesture nav / 3-button nav)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .navigationBarsPadding()     // ← pushes content above Android nav buttons
    ) {
        // Top divider
        HorizontalDivider(
            modifier = Modifier.align(Alignment.TopCenter),
            color = Color(0xFFE5E7EB),
            thickness = 0.5.dp
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // First two items
            items.take(2).forEach { item ->
                NavBarItem(
                    item = item,
                    isSelected = currentRoute == item.route,
                    onClick = {
                        if (currentRoute != item.route) {
                            navController.navigate(item.route) {
                                popUpTo(Screen.Home.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                )
            }

            // Center FAB — Revisar pies con pulso animado
            AnimatedFab { navController.navigate(Screen.FootReviewIntro.route) }

            // Last two items
            items.takeLast(2).forEach { item ->
                NavBarItem(
                    item = item,
                    isSelected = currentRoute == item.route,
                    onClick = {
                        if (currentRoute != item.route) {
                            navController.navigate(item.route) {
                                popUpTo(Screen.Home.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun AnimatedFab(onClick: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition(label = "fab")
    val glowScale by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 1.22f,
        animationSpec = infiniteRepeatable(
            tween(1400, easing = EaseInOut), RepeatMode.Reverse
        ),
        label = "fabGlow"
    )
    val fabScale by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            tween(1400, easing = EaseInOut), RepeatMode.Reverse
        ),
        label = "fabScale"
    )

    Box(
        modifier = Modifier.size(66.dp),
        contentAlignment = Alignment.Center
    ) {
        // Glow ring
        Box(
            modifier = Modifier
                .size(58.dp)
                .scale(glowScale)
                .clip(CircleShape)
                .background(TealPrimary.copy(alpha = 0.18f))
        )
        // FAB button
        Box(
            modifier = Modifier
                .size(58.dp)
                .scale(fabScale)
                .shadow(8.dp, CircleShape)
                .clip(CircleShape)
                .background(TealPrimary)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                GlukoLogoMark(size = 28)
                Text("Pies", fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            }
        }
    }
}

@Composable
private fun NavBarItem(item: BottomNavItem, isSelected: Boolean, onClick: () -> Unit) {
    val iconColor by animateColorAsState(
        targetValue = if (isSelected) TealPrimary else TextSecondary,
        animationSpec = tween(200),
        label = "iconColor"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) TealPrimary.copy(alpha = 0.10f) else Color.Transparent,
        animationSpec = tween(200),
        label = "bgColor"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(bgColor)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(item.icon, contentDescription = item.label, tint = iconColor, modifier = Modifier.size(22.dp))
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = item.label,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            color = iconColor
        )
    }
}
