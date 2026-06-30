package com.citrus.gluko.ui.screens.foot

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.citrus.gluko.navigation.Screen
import com.citrus.gluko.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FootReviewIntroScreen(navController: NavController) {
    var showPhotoGuide by remember { mutableStateOf(false) }

    if (showPhotoGuide) {
        AlertDialog(
            onDismissRequest = { showPhotoGuide = false },
            title = { Text("Foto correcta", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PhotoGuideItem("Buena iluminación", "Usa luz natural o una lámpara. Evita sombras sobre la herida.", Icons.Outlined.LightMode, RiskYellow)
                    PhotoGuideItem("Herida centrada", "Coloca solo el área lesionada dentro del recuadro.", Icons.Outlined.CenterFocusStrong, TealPrimary)
                    PhotoGuideItem("Imagen estable", "Apoya el teléfono o sosténlo firme para evitar desenfoque.", Icons.Outlined.CheckCircle, RiskGreen)
                }
            },
            confirmButton = {
                TextButton(onClick = { showPhotoGuide = false }) { Text("Entendido") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Regresar", tint = TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color.White
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(4.dp))
            Text("Detección de\nherida en pie", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = TextPrimary, lineHeight = 34.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Text("Una sola foto con inteligencia artificial local", fontSize = 14.sp, color = TealPrimary, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(22.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.linearGradient(listOf(MintBackground, Color(0xFFEAF4FF)))),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Outlined.CenterFocusStrong, null, tint = TealPrimary, modifier = Modifier.size(66.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("1 foto · resultado inmediato", fontSize = 13.sp, color = TealPrimary, fontWeight = FontWeight.Medium)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            Text(
                "Centra la herida dentro del recuadro. GLUKO analizará la zona enfocada con el modelo de pie diabético incluido en la app y te mostrará el hallazgo con consejos de cuidado.",
                fontSize = 15.sp,
                color = TextSecondary,
                lineHeight = 22.sp
            )

            Spacer(modifier = Modifier.height(24.dp))
            Text("Sigue estos pasos:", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            Spacer(modifier = Modifier.height(14.dp))
            StepItem(number = 1, icon = Icons.Outlined.LightMode, iconColor = RiskYellow, text = "Busca luz clara y evita sombras sobre la herida")
            Spacer(modifier = Modifier.height(10.dp))
            StepItem(number = 2, icon = Icons.Outlined.CenterFocusStrong, iconColor = TealPrimary, text = "Enfoca la herida dentro del recuadro central")
            Spacer(modifier = Modifier.height(10.dp))
            StepItem(number = 3, icon = Icons.Outlined.PhotoCamera, iconColor = RiskGreen, text = "Toma una sola foto y espera el resultado")

            Spacer(modifier = Modifier.height(28.dp))
            Button(
                onClick = { navController.navigate(Screen.FootCamera.route) },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
            ) {
                Icon(Icons.Outlined.CameraAlt, null, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text("Tomar foto", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(12.dp))
            TextButton(onClick = { showPhotoGuide = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.ImageSearch, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Ver guía de enfoque", fontSize = 14.sp, color = TealPrimary)
            }

            Spacer(modifier = Modifier.height(16.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1))
            ) {
                Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Outlined.Info, null, tint = RiskYellow, modifier = Modifier.size(20.dp))
                    Text(
                        "GLUKO no emite diagnósticos médicos. Si tienes dolor intenso, fiebre, secreción, mal olor o cambio de color oscuro, acude a valoración médica.",
                        fontSize = 12.sp,
                        color = Color(0xFF7B6000),
                        lineHeight = 18.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
private fun PhotoGuideItem(title: String, desc: String, icon: ImageVector, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        Box(modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).background(color.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
        }
        Column {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            Text(desc, fontSize = 12.sp, color = TextSecondary, lineHeight = 17.sp)
        }
    }
}

@Composable
private fun StepItem(number: Int, icon: ImageVector, iconColor: Color, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Box(modifier = Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(iconColor.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = iconColor, modifier = Modifier.size(22.dp))
        }
        Column {
            Text("Paso $number", fontSize = 11.sp, color = TextSecondary)
            Text(text, fontSize = 14.sp, color = TextPrimary, lineHeight = 20.sp)
        }
    }
}
