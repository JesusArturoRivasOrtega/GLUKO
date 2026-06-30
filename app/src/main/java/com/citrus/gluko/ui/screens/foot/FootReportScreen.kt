package com.citrus.gluko.ui.screens.foot

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.citrus.gluko.data.GlukoRepository
import com.citrus.gluko.data.statusForHumans
import com.citrus.gluko.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FootReportScreen(navController: NavController) {
    val context = LocalContext.current
    val profile = remember { GlukoRepository.getUserProfile(context) }
    val latest = remember { GlukoRepository.getLatestFootDetection(context) }
    val latestGlucose = remember { GlukoRepository.getLatestRecord(context, "Glucosa") }
    val latestPressure = remember { GlukoRepository.getLatestRecord(context, "Presión") }
    val symptoms = remember { GlukoRepository.getLatestRecord(context, "Síntomas") }
    var showShareDialog by remember { mutableStateOf(false) }
    val riskColor = when (latest?.riskLevel) {
        "low" -> RiskGreen
        "medium" -> RiskYellow
        "high" -> RiskOrange
        "critical" -> RiskRed
        else -> TealPrimary
    }

    if (showShareDialog) {
        AlertDialog(
            onDismissRequest = { showShareDialog = false },
            icon = { Icon(Icons.Outlined.PictureAsPdf, null, tint = TealPrimary) },
            title = { Text("Compartir reporte", fontWeight = FontWeight.Bold) },
            text = { Text("El reporte está listo para compartir con tu médico o guardarlo en tu dispositivo.", fontSize = 14.sp, color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = { showShareDialog = false }) { Text("Compartir", fontWeight = FontWeight.SemiBold, color = TealPrimary) }
            },
            dismissButton = {
                TextButton(onClick = { showShareDialog = false }) { Text("Cancelar") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Reporte de revisión", fontWeight = FontWeight.SemiBold, color = TextPrimary) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, tint = TextPrimary)
                    }
                },
                actions = {
                    IconButton(onClick = { showShareDialog = true }) {
                        Icon(Icons.Outlined.Share, null, tint = TealPrimary)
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
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(riskColor.copy(alpha = 0.14f))
                        .padding(20.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("Reporte GLUKO", fontSize = 12.sp, color = TextSecondary)
                            Text(profile?.name?.ifBlank { "Paciente GLUKO" } ?: "Paciente GLUKO", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Text(latest?.timestamp ?: "Sin revisión registrada", fontSize = 13.sp, color = TextSecondary)
                        }
                        Box(modifier = Modifier.background(riskColor, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 6.dp)) {
                            Text(latest?.statusForHumans() ?: "Pendiente", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }

                Column(modifier = Modifier.padding(16.dp)) {
                    ReportRow(Icons.Outlined.Accessibility, "Detección", latest?.displayName ?: "Sin resultado", riskColor)
                    ReportRow(Icons.Outlined.Percent, "Confianza", latest?.confidence?.let { "${(it * 100).toInt()}%" } ?: "N/D", BlueSecondary)
                    ReportRow(Icons.Outlined.WaterDrop, "Última glucosa", latestGlucose?.value ?: "Sin registro", TealPrimary)
                    ReportRow(Icons.Outlined.Favorite, "Última presión", latestPressure?.value ?: "Sin registro", Color(0xFFEF4444))
                    ReportRow(Icons.Outlined.PhotoCamera, "Foto analizada", if (latest == null) "Sin imagen" else "1 imagen", BlueSecondary)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Síntomas reportados", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(symptoms?.detail ?: "No hay síntomas registrados para este reporte.", fontSize = 13.sp, color = TextSecondary, lineHeight = 19.sp)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = riskColor.copy(alpha = 0.12f)),
                elevation = CardDefaults.cardElevation(0.dp)
            ) {
                Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Outlined.MedicalServices, null, tint = riskColor, modifier = Modifier.size(22.dp))
                    Column {
                        Text("Recomendación", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            latest?.advice?.joinToString("\n") { "• $it" }
                                ?: "Realiza una revisión de pie para generar recomendaciones personalizadas.",
                            fontSize = 13.sp,
                            color = TextSecondary,
                            lineHeight = 19.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Outlined.Send, null, tint = TealPrimary, modifier = Modifier.size(18.dp))
                        Text("Listo para compartir", fontSize = 14.sp, color = TextPrimary)
                    }
                    Box(modifier = Modifier.background(RiskGreenBg, RoundedCornerShape(20.dp)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                        Text("Guardado", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = RiskGreen)
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = { showShareDialog = true },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
            ) {
                Icon(Icons.Outlined.PictureAsPdf, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Compartir PDF", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
private fun ReportRow(icon: ImageVector, label: String, value: String, iconColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = iconColor, modifier = Modifier.size(18.dp))
            Text(label, fontSize = 13.sp, color = TextSecondary)
        }
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
    }
}
