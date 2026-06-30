package com.citrus.gluko.ui.screens.foot

import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.citrus.gluko.data.GlukoRepository
import com.citrus.gluko.data.statusForHumans
import com.citrus.gluko.navigation.Screen
import com.citrus.gluko.ui.theme.*
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class RiskConfig(
    val level: String,
    val icon: ImageVector,
    val color: Color,
    val bgColor: Color,
    val title: String,
    val subtitle: String,
    val message: String,
    val primaryAction: String,
    val secondaryAction: String,
    val primaryIcon: ImageVector,
    val secondaryIcon: ImageVector,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FootResultScreen(navController: NavController, riskLevel: String) {
    val context = LocalContext.current
    val latestDetection = remember(riskLevel) { GlukoRepository.getLatestFootDetection(context) }
    val confidence = latestDetection?.confidence?.let { "${(it * 100).toInt()}%" } ?: "N/D"
    val advice = latestDetection?.advice ?: defaultAdvice(riskLevel)
    val config = when (riskLevel) {
        "low" -> RiskConfig(
            level = "Estable",
            icon = Icons.Outlined.CheckCircle,
            color = RiskGreen,
            bgColor = RiskGreenBg,
            title = latestDetection?.displayName ?: "Sin señales de alarma",
            subtitle = "Revisión estable",
            message = latestDetection?.summary ?: "No se observaron señales visuales relevantes. Continúa con tus cuidados diarios y realiza revisiones periódicas.",
            primaryAction = "Guardar en historial",
            secondaryAction = "Ver reporte completo",
            primaryIcon = Icons.Outlined.Save,
            secondaryIcon = Icons.Outlined.Description,
        )
        "medium" -> RiskConfig(
            level = "Vigilancia",
            icon = Icons.Outlined.Warning,
            color = RiskYellow,
            bgColor = RiskYellowBg,
            title = latestDetection?.displayName ?: "Señales que requieren vigilancia",
            subtitle = "Monitoreo recomendado",
            message = latestDetection?.summary ?: "GLUKO identificó datos que podrían requerir seguimiento. Repite la revisión en 48 horas o consulta a tu médico si los síntomas aumentan.",
            primaryAction = "Enviar a mi médico",
            secondaryAction = "Ver reporte completo",
            primaryIcon = Icons.AutoMirrored.Outlined.Send,
            secondaryIcon = Icons.Outlined.Description,
        )
        "high" -> RiskConfig(
            level = "Revisión recomendada",
            icon = Icons.Outlined.MedicalServices,
            color = RiskOrange,
            bgColor = RiskOrangeBg,
            title = latestDetection?.displayName ?: "Revisión médica recomendada",
            subtitle = "Se detectaron señales de riesgo",
            message = latestDetection?.summary ?: "Se recomienda valoración médica para evitar que avance una complicación. Muestra este reporte a tu médico.",
            primaryAction = "Ver reporte completo",
            secondaryAction = "Enviar alerta al médico",
            primaryIcon = Icons.Outlined.Description,
            secondaryIcon = Icons.AutoMirrored.Outlined.Send,
        )
        "critical" -> RiskConfig(
            level = "Atención prioritaria",
            icon = Icons.Outlined.PriorityHigh,
            color = RiskRed,
            bgColor = RiskRedBg,
            title = latestDetection?.displayName ?: "Atención médica urgente",
            subtitle = "Busca atención hoy",
            message = latestDetection?.summary ?: "La imagen muestra señales que requieren atención médica lo antes posible.",
            primaryAction = "Ver reporte completo",
            secondaryAction = "Enviar alerta al médico",
            primaryIcon = Icons.Outlined.Description,
            secondaryIcon = Icons.AutoMirrored.Outlined.Send,
        )
        "invalid" -> RiskConfig(
            level = "Repetir foto",
            icon = Icons.Outlined.CenterFocusStrong,
            color = RiskOrange,
            bgColor = RiskOrangeBg,
            title = latestDetection?.displayName ?: "Imagen no válida",
            subtitle = "La herida no se aprecia con claridad",
            message = latestDetection?.summary ?: "La herida debe quedar centrada, iluminada y enfocada dentro del recuadro.",
            primaryAction = "Tomar otra foto",
            secondaryAction = "Volver al inicio",
            primaryIcon = Icons.Outlined.CameraAlt,
            secondaryIcon = Icons.Outlined.Home,
        )
        else -> RiskConfig(
            level = latestDetection?.statusForHumans() ?: "Sin clasificar",
            icon = Icons.Outlined.Info,
            color = TealPrimary,
            bgColor = MintBackground,
            title = latestDetection?.displayName ?: "Resultado GLUKO",
            subtitle = "Análisis completado",
            message = latestDetection?.summary ?: "GLUKO completó el análisis de la imagen.",
            primaryAction = "Ver reporte completo",
            secondaryAction = "Ir al inicio",
            primaryIcon = Icons.Outlined.Description,
            secondaryIcon = Icons.Outlined.Home,
        )
    }

    val dateStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm"))

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Resultado de revisión", fontWeight = FontWeight.SemiBold, color = TextPrimary) },
                navigationIcon = {
                    IconButton(onClick = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Home.route) { inclusive = true }
                        }
                    }) {
                        Icon(Icons.Outlined.Home, "Inicio", tint = TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = AppBackground
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(20.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = config.bgColor),
                elevation = CardDefaults.cardElevation(0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    RippleRiskIcon(color = config.color, icon = config.icon)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(config.title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TextPrimary, textAlign = TextAlign.Center)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(config.subtitle, fontSize = 14.sp, color = TextSecondary, textAlign = TextAlign.Center)
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(modifier = Modifier.background(config.color, RoundedCornerShape(20.dp)).padding(horizontal = 16.dp, vertical = 6.dp)) {
                        Text(config.level, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            InfoCard(config = config, dateStr = dateStr)
            Spacer(modifier = Modifier.height(16.dp))
            AdviceCard(advice = advice, color = config.color)
            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Datos analizados", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Spacer(modifier = Modifier.height(12.dp))
                    SummaryRow(Icons.Outlined.PhotoCamera, "Foto analizada", "1 de 1", TealPrimary)
                    SummaryRow(Icons.Outlined.CenterFocusStrong, "Detección", latestDetection?.displayName ?: config.title, config.color)
                    SummaryRow(Icons.Outlined.Percent, "Confianza", confidence, BlueSecondary)
                    SummaryRow(Icons.Outlined.Schedule, "Fecha", dateStr, TextSecondary)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = {
                    if (riskLevel == "invalid") {
                        navController.navigate(Screen.FootCamera.route)
                    } else {
                        navController.navigate(Screen.FootReport.route)
                    }
                },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = config.color)
            ) {
                Icon(config.primaryIcon, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(config.primaryAction, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = {
                    if (riskLevel == "invalid") {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Home.route) { inclusive = true }
                        }
                    } else {
                        navController.navigate(Screen.FootReport.route)
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TealPrimary)
            ) {
                Icon(config.secondaryIcon, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(config.secondaryAction, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                "Esta orientación no sustituye una consulta médica profesional. Ante dolor intenso, fiebre, secreción, mal olor o cambio de color oscuro, busca atención médica.",
                fontSize = 11.sp,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
private fun InfoCard(config: RiskConfig, dateStr: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Info, null, tint = TealPrimary, modifier = Modifier.size(18.dp))
                Text("Interpretacion GLUKO", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(config.message, fontSize = 14.sp, color = TextSecondary, lineHeight = 21.sp)
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = Color(0xFFF1F5F9))
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Schedule, null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                Text(dateStr, fontSize = 12.sp, color = TextSecondary)
            }
        }
    }
}

@Composable
private fun AdviceCard(advice: List<String>, color: Color) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.HealthAndSafety, null, tint = color, modifier = Modifier.size(18.dp))
                Text("Consejos inmediatos", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            }
            advice.forEach { item ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                    Box(modifier = Modifier.size(22.dp).clip(CircleShape).background(color.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Check, null, tint = color, modifier = Modifier.size(14.dp))
                    }
                    Text(item, fontSize = 13.sp, color = TextSecondary, lineHeight = 18.sp, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun RippleRiskIcon(color: Color, icon: ImageVector) {
    val infiniteTransition = rememberInfiniteTransition(label = "risk")
    val ringScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.7f,
        animationSpec = infiniteRepeatable(tween(1800, easing = EaseOut)),
        label = "ringScale"
    )
    val ringAlpha by infiniteTransition.animateFloat(
        initialValue = 0.34f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(1800, easing = EaseOut)),
        label = "ringAlpha"
    )
    val iconScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1200, easing = EaseInOut), RepeatMode.Reverse),
        label = "iconScale"
    )

    Box(modifier = Modifier.size(120.dp), contentAlignment = Alignment.Center) {
        Box(modifier = Modifier.size(88.dp).scale(ringScale).clip(CircleShape).background(color.copy(alpha = ringAlpha)))
        Box(
            modifier = Modifier.size(88.dp).scale(iconScale).clip(CircleShape).background(color.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = color, modifier = Modifier.size(48.dp))
        }
    }
}

@Composable
private fun SummaryRow(icon: ImageVector, label: String, value: String, iconColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(iconColor.copy(alpha = 0.10f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = iconColor, modifier = Modifier.size(16.dp))
            }
            Text(label, fontSize = 13.sp, color = TextSecondary)
        }
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextPrimary, textAlign = TextAlign.End, modifier = Modifier.weight(1.25f))
    }
}

private fun defaultAdvice(riskLevel: String): List<String> = when (riskLevel) {
    "invalid" -> listOf("Toma otra foto con mas luz.", "Centra la herida dentro del recuadro.", "Evita sombras y movimiento.")
    "critical" -> listOf("Busca atención médica hoy.", "No presiones la herida.", "Acude a urgencias si hay fiebre, mal olor o color oscuro.")
    "high" -> listOf("Agenda valoración médica pronto.", "Mantén la herida limpia y cubierta.", "Evita apoyar peso sobre la zona.")
    "medium" -> listOf("Vigila cambios durante 24-48 horas.", "Limpia suavemente la zona.", "Consulta si aumenta dolor, enrojecimiento o inflamación.")
    else -> listOf("Revisa tus pies diariamente.", "Usa calzado cómodo y seco.", "Repite la revisión si aparece una herida o cambio de color.")
}
