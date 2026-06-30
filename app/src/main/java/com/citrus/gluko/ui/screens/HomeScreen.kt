package com.citrus.gluko.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.citrus.gluko.data.GlukoRepository
import com.citrus.gluko.data.HealthRecord
import com.citrus.gluko.navigation.Screen
import com.citrus.gluko.ui.screens.auth.GlukoLogoMark
import com.citrus.gluko.ui.theme.*

private data class HomeAction(
    val icon: ImageVector,
    val color: Color,
    val bg: Color,
    val label: String,
    val route: String
)

@Composable
fun HomeScreen(navController: NavController) {
    val context = LocalContext.current
    val profile = remember { GlukoRepository.getUserProfile(context) }
    val records = remember { GlukoRepository.getRecords(context) }
    val medications = remember { GlukoRepository.getMedications(context) }
    val latestFoot = remember { GlukoRepository.getLatestFootDetection(context) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .verticalScroll(rememberScrollState())
    ) {
        HomeHeader(navController, profileName = profile?.name.orEmpty(), records = records)

        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Spacer(modifier = Modifier.height(18.dp))
            FootReviewCard(navController, latestStatus = latestFoot?.displayName, latestRisk = latestFoot?.riskLevel)
            Spacer(modifier = Modifier.height(22.dp))
            SectionHeader("Registrar ahora")
            Spacer(modifier = Modifier.height(12.dp))
            QuickActionsGrid(navController)
            Spacer(modifier = Modifier.height(20.dp))
            DietShortcutCard(navController)
            Spacer(modifier = Modifier.height(14.dp))
            MedicationReminderCard(navController, medicationsTaken = medications.count { it.taken }, medicationsTotal = medications.size, nextMedication = medications.firstOrNull { !it.taken }?.let { "${it.name} ${it.dose} · ${it.time}" })
            Spacer(modifier = Modifier.height(22.dp))
            SectionHeader("Actividad reciente")
            Spacer(modifier = Modifier.height(10.dp))
            RecentActivity(records.take(4), navController)
            Spacer(modifier = Modifier.height(22.dp))
            TipCard()
            Spacer(modifier = Modifier.height(110.dp))
        }
    }
}

@Composable
private fun HomeHeader(navController: NavController, profileName: String, records: List<HealthRecord>) {
    val displayName = profileName.ifBlank { "paciente" }.trim().split(" ").firstOrNull().orEmpty().replaceFirstChar { it.uppercase() }
    val latestGlucose = records.firstOrNull { it.type == "Glucosa" }?.value ?: "N/D"
    val latestPressure = records.firstOrNull { it.type == "Presión" }?.value ?: "N/D"
    val latestWeight = records.firstOrNull { it.type == "Peso" }?.value ?: "N/D"

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color(0xFF065F5F), TealDark, TealPrimary, Color(0xFF1ABABA))))
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    GlukoLogoMark(size = 44)
                    Column {
                        Text("Bienvenido de vuelta", color = Color.White.copy(alpha = 0.75f), fontSize = 13.sp)
                        Text("Hola, $displayName", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    HeaderIcon(Icons.Outlined.Notifications) { navController.navigate(Screen.Notifications.route) }
                    HeaderIcon(Icons.Outlined.Person) { navController.navigate(Screen.Profile.route) }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MiniStat(Modifier.weight(1f), Icons.Outlined.WaterDrop, latestGlucose, "Glucosa", Color(0xFF7FF5E8)) {
                    navController.navigate(Screen.GlucoseDetail.route)
                }
                MiniStat(Modifier.weight(1f), Icons.Outlined.Favorite, latestPressure, "Presión", Color(0xFFFF8A80)) {
                    navController.navigate(Screen.PressureDetail.route)
                }
                MiniStat(Modifier.weight(1f), Icons.Outlined.MonitorWeight, latestWeight, "Peso", Color(0xFF93C5FD)) {
                    navController.navigate(Screen.WeightDetail.route)
                }
            }
        }
    }
}

@Composable
private fun HeaderIcon(icon: ImageVector, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.15f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun MiniStat(modifier: Modifier, icon: ImageVector, value: String, label: String, iconColor: Color, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.16f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp)
    ) {
        Column {
            Box(modifier = Modifier.size(28.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.20f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = iconColor, modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
            Spacer(modifier = Modifier.height(3.dp))
            Text(label, fontSize = 10.sp, color = Color.White.copy(alpha = 0.82f))
        }
    }
}

@Composable
private fun FootReviewCard(navController: NavController, latestStatus: String?, latestRisk: String?) {
    val statusText = latestStatus ?: "Sin revisión registrada"
    val riskColor = when (latestRisk) {
        "low" -> RiskGreen
        "medium" -> RiskYellow
        "high" -> RiskOrange
        "critical" -> RiskRed
        else -> TealPrimary
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(58.dp).clip(RoundedCornerShape(18.dp)).background(MintBackground), contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Accessibility, null, tint = TealPrimary, modifier = Modifier.size(34.dp))
                    }
                    Column {
                        Text("Revisión de pies", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text(statusText, fontSize = 12.sp, color = TextSecondary)
                        Text("Modelo local + Groq Vision", fontSize = 11.sp, color = TealPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
                Box(modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(riskColor.copy(alpha = 0.12f)).padding(horizontal = 10.dp, vertical = 5.dp)) {
                    Text(if (latestRisk == null) "Pendiente" else "Actual", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = riskColor)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text("Enfoca la herida en el recuadro cuadrado. GLUKO analiza exactamente esa zona y guarda el resultado en tu historial.", fontSize = 13.sp, color = TextSecondary, lineHeight = 19.sp)
            Spacer(modifier = Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { navController.navigate(Screen.FootReviewIntro.route) },
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                ) {
                    Icon(Icons.Outlined.Accessibility, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Revisar pies", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { navController.navigate(Screen.FootHistoryDetail.route) },
                    modifier = Modifier.height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TealPrimary)
                ) {
                    Icon(Icons.Outlined.History, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Historial", fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
private fun QuickActionsGrid(navController: NavController) {
    val actions = listOf(
        HomeAction(Icons.Outlined.WaterDrop, TealPrimary, MintBackground, "Glucosa", Screen.GlucoseRegister.route),
        HomeAction(Icons.Outlined.Favorite, Color(0xFFEF4444), Color(0xFFFEE2E2), "Presión", Screen.PressureRegister.route),
        HomeAction(Icons.Outlined.MonitorWeight, BlueSecondary, BlueBackground, "Peso", Screen.WeightRegister.route),
        HomeAction(Icons.Outlined.Restaurant, Color(0xFFF97316), Color(0xFFFFEDD5), "Comida", Screen.FoodDetector.route),
        HomeAction(Icons.Outlined.HealthAndSafety, Color(0xFF8B5CF6), Color(0xFFF3E8FF), "Síntomas", Screen.SymptomsRegister.route),
        HomeAction(Icons.Outlined.Medication, Color(0xFF7C3AED), Color(0xFFEDE9FE), "Medicinas", Screen.Medications.route),
    )
    actions.chunked(3).forEach { row ->
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { action ->
                QuickActionCard(Modifier.weight(1f), action) { navController.navigate(action.route) }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun QuickActionCard(modifier: Modifier, action: HomeAction, onClick: () -> Unit) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(modifier = Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(action.bg), contentAlignment = Alignment.Center) {
                Icon(action.icon, null, tint = action.color, modifier = Modifier.size(25.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(action.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
        }
    }
}

@Composable
private fun DietShortcutCard(navController: NavController) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { navController.navigate(Screen.DietPlan.route) },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(BlueBackground), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.MenuBook, null, tint = BlueSecondary, modifier = Modifier.size(28.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Dieta GLUKO", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text("Menú semanal con tus registros, peso, detecciones y Groq", fontSize = 12.sp, color = TextSecondary, lineHeight = 17.sp)
                }
            }
            Box(modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(BlueSecondary).padding(horizontal = 12.dp, vertical = 7.dp)) {
                Text("Crear", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
private fun MedicationReminderCard(navController: NavController, medicationsTaken: Int, medicationsTotal: Int, nextMedication: String?) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { navController.navigate(Screen.Medications.route) },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFFEDE9FE)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Medication, null, tint = Color(0xFF7C3AED), modifier = Modifier.size(28.dp))
                }
                Column {
                    Text(if (nextMedication == null) "Medicamentos" else "Próximo medicamento", fontSize = 11.sp, color = TextSecondary)
                    Text(nextMedication ?: "Agrega tu tratamiento", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text(if (medicationsTotal == 0) "Sin registros aún" else "$medicationsTaken de $medicationsTotal tomados", fontSize = 12.sp, color = Color(0xFF7C3AED), fontWeight = FontWeight.Medium)
                }
            }
            Icon(Icons.Outlined.ChevronRight, null, tint = TextSecondary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun RecentActivity(records: List<HealthRecord>, navController: NavController) {
    if (records.isEmpty()) {
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(2.dp)) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Empieza registrando tu primer dato", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text("Las gráficas, el chatbot y las dietas se alimentarán de lo que captures aquí.", fontSize = 12.sp, color = TextSecondary, lineHeight = 18.sp)
            }
        }
        return
    }

    records.forEach { record ->
        Card(
            modifier = Modifier.fillMaxWidth().clickable { navController.navigate(Screen.History.route) },
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(iconForRecord(record.type), null, tint = colorForRecord(record.type), modifier = Modifier.size(22.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(record.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Text("${record.value} · ${record.timestamp}", fontSize = 12.sp, color = TextSecondary)
                }
                Text(record.status, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colorForRecord(record.type))
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun TipCard() {
    val tip = remember {
        listOf(
            "Revisa si hay cambios de color, heridas pequeñas o zonas con resequedad en tus pies.",
            "Mantén tus pies hidratados con crema, evitando el área entre los dedos.",
            "Registra tu glucosa después de cada comida para detectar picos.",
            "Actualiza tu peso con regularidad para que la dieta ajuste porciones con más contexto."
        ).random()
    }

    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(2.dp)) {
        Row(modifier = Modifier.padding(18.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Top) {
            Box(modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(MintBackground), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Lightbulb, null, tint = TealPrimary, modifier = Modifier.size(24.dp))
            }
            Column {
                Text("Consejo del día", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TealDark)
                Spacer(modifier = Modifier.height(5.dp))
                Text(tip, fontSize = 13.sp, color = TextSecondary, lineHeight = 19.sp)
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
}

private fun iconForRecord(type: String): ImageVector = when (type) {
    "Glucosa" -> Icons.Outlined.WaterDrop
    "Presión" -> Icons.Outlined.Favorite
    "Peso" -> Icons.Outlined.MonitorWeight
    "Comida" -> Icons.Outlined.Restaurant
    "Dieta" -> Icons.Outlined.MenuBook
    "Pies" -> Icons.Outlined.Accessibility
    "Medicamento" -> Icons.Outlined.Medication
    "Síntomas" -> Icons.Outlined.HealthAndSafety
    else -> Icons.Outlined.Description
}

private fun colorForRecord(type: String): Color = when (type) {
    "Presión" -> Color(0xFFEF4444)
    "Peso" -> BlueSecondary
    "Comida" -> Color(0xFFF97316)
    "Dieta" -> BlueSecondary
    "Medicamento" -> Color(0xFF7C3AED)
    else -> TealPrimary
}
