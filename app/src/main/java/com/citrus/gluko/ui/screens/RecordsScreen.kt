package com.citrus.gluko.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.citrus.gluko.data.GlukoRepository
import com.citrus.gluko.data.HealthRecord
import com.citrus.gluko.data.numericValue
import com.citrus.gluko.navigation.Screen
import com.citrus.gluko.ui.screens.records.LineChart
import com.citrus.gluko.ui.theme.*

private data class RecordTab(
    val label: String,
    val type: String,
    val icon: ImageVector,
    val color: Color,
    val route: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordsScreen(navController: NavController) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(0) }
    val allRecords = remember { GlukoRepository.getRecords(context) }
    val tabs = listOf(
        RecordTab("Glucosa", "Glucosa", Icons.Outlined.WaterDrop, TealPrimary, Screen.GlucoseRegister.route),
        RecordTab("Presión", "Presión", Icons.Outlined.Favorite, Color(0xFFEF4444), Screen.PressureRegister.route),
        RecordTab("Peso", "Peso", Icons.Outlined.MonitorWeight, BlueSecondary, Screen.WeightRegister.route),
        RecordTab("Comida", "Comida", Icons.Outlined.Restaurant, Color(0xFFF97316), Screen.FoodDetector.route),
        RecordTab("Dieta", "Dieta", Icons.Outlined.MenuBook, BlueSecondary, Screen.DietPlan.route),
        RecordTab("Pies", "Pies", Icons.Outlined.Accessibility, TealPrimary, Screen.FootReviewIntro.route)
    )
    val selected = tabs[selectedTab]
    val records = allRecords.filter { it.type == selected.type }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .statusBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Mis registros", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text("${allRecords.size} registros guardados", fontSize = 14.sp, color = TextSecondary)
                }
                IconButton(onClick = { navController.navigate(Screen.History.route) }) {
                    Icon(Icons.Outlined.History, "Historial completo", tint = TealPrimary)
                }
            }
        }

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.White,
            contentColor = TealPrimary,
            edgePadding = 16.dp,
            divider = { HorizontalDivider(color = Color(0xFFF1F5F9)) }
        ) {
            tabs.forEachIndexed { index, tab ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(tab.icon, null, modifier = Modifier.size(15.dp))
                            Text(tab.label, fontSize = 13.sp, fontWeight = if (selectedTab == index) FontWeight.SemiBold else FontWeight.Normal)
                        }
                    },
                    selectedContentColor = TealPrimary,
                    unselectedContentColor = TextSecondary
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))
            DynamicRecordTab(tab = selected, records = records, navController = navController)
            Spacer(modifier = Modifier.height(110.dp))
        }
    }
}

@Composable
private fun DynamicRecordTab(tab: RecordTab, records: List<HealthRecord>, navController: NavController) {
    val values = records.mapNotNull { it.numericValue() }
    val latest = records.firstOrNull()
    val average = values.takeIf { it.isNotEmpty() }?.average()?.toInt()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(46.dp).clip(RoundedCornerShape(13.dp)).background(tab.color.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(tab.icon, null, tint = tab.color, modifier = Modifier.size(25.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(tab.label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Text(latest?.let { "Último: ${it.value}" } ?: "Aún no hay datos registrados", fontSize = 12.sp, color = TextSecondary)
                }
                Text("${records.size}", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = tab.color)
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (tab.type) {
                "Comida" -> FoodSummary(records)
                "Dieta" -> Text("Los menús generados con Groq se guardan aquí para dar contexto al chatbot y a futuras recomendaciones.", fontSize = 13.sp, color = TextSecondary, lineHeight = 19.sp)
                "Pies" -> FootSummary(records)
                else -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SummaryChip(Modifier.weight(1f), "Promedio", average?.toString() ?: "N/D", tab.color)
                        SummaryChip(Modifier.weight(1f), "Registros", records.size.toString(), BlueSecondary)
                        SummaryChip(Modifier.weight(1f), "Estado", latest?.status ?: "N/D", RiskGreen)
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    LineChart(values = values.take(12).reversed(), color = tab.color)
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    Button(
        onClick = { navController.navigate(tab.route) },
        modifier = Modifier.fillMaxWidth().height(50.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = tab.color)
    ) {
        Icon(if (tab.type == "Comida") Icons.Outlined.CameraAlt else Icons.Outlined.Add, null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(actionLabel(tab.type), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }

    Spacer(modifier = Modifier.height(16.dp))
    Text("Registros recientes", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
    Spacer(modifier = Modifier.height(10.dp))

    if (records.isEmpty()) {
        EmptyRecordsCard(tab)
    } else {
        records.take(8).forEach { record ->
            RecordCard(record = record, icon = tab.icon, color = tab.color) {
                when (tab.type) {
                    "Glucosa" -> navController.navigate(Screen.GlucoseDetail.route)
                    "Presión" -> navController.navigate(Screen.PressureDetail.route)
                    "Peso" -> navController.navigate(Screen.WeightDetail.route)
                    "Pies" -> navController.navigate(Screen.FootHistoryDetail.route)
                    "Comida" -> navController.navigate(Screen.FoodDetector.route)
                    "Dieta" -> navController.navigate(Screen.DietPlan.route)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun FoodSummary(records: List<HealthRecord>) {
    val kcal = records.mapNotNull { it.numericValue() }.sum().toInt()
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SummaryChip(Modifier.weight(1f), "Hoy", records.size.toString(), Color(0xFFF97316))
        SummaryChip(Modifier.weight(1f), "Kcal", kcal.toString(), RiskYellow)
        SummaryChip(Modifier.weight(1f), "Estado", if (records.isEmpty()) "N/D" else "Activo", RiskGreen)
    }
}

@Composable
private fun FootSummary(records: List<HealthRecord>) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val recent = records.take(3)
        if (recent.isEmpty()) {
            SummaryChip(Modifier.weight(1f), "Última", "N/D", TealPrimary)
            SummaryChip(Modifier.weight(1f), "Riesgo", "N/D", RiskYellow)
            SummaryChip(Modifier.weight(1f), "Fotos", "0", BlueSecondary)
        } else {
            recent.forEach { record ->
                SummaryChip(Modifier.weight(1f), record.timestamp.take(6), record.status, colorForStatus(record.status))
            }
        }
    }
}

@Composable
private fun SummaryChip(modifier: Modifier, label: String, value: String, color: Color) {
    Column(
        modifier = modifier
            .background(color.copy(alpha = 0.10f), RoundedCornerShape(12.dp))
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            value,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Text(label, fontSize = 10.sp, color = TextSecondary, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun EmptyRecordsCard(tab: RecordTab) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(tab.icon, null, tint = tab.color, modifier = Modifier.size(32.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text("Sin registros de ${tab.label.lowercase()}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text("Cuando captures datos, aparecerán aquí y en las gráficas.", fontSize = 12.sp, color = TextSecondary)
        }
    }
}

@Composable
private fun RecordCard(record: HealthRecord, icon: ImageVector, color: Color, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(color.copy(alpha = 0.10f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = color, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(record.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(record.value, fontSize = 13.sp, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (record.detail.isNotBlank()) {
                    Text(record.detail, fontSize = 12.sp, color = TextSecondary, lineHeight = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Text(record.timestamp, fontSize = 11.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            StatusPill(status = record.status)
        }
    }
}

@Composable
private fun StatusPill(status: String) {
    val statusColor = colorForStatus(status)
    Box(
        modifier = Modifier
            .widthIn(min = 68.dp, max = 116.dp)
            .background(statusColor.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
            .padding(horizontal = 9.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            status,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = statusColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun actionLabel(type: String): String = when (type) {
    "Glucosa" -> "Registrar glucosa"
    "Presión" -> "Registrar presión"
    "Peso" -> "Registrar peso"
    "Comida" -> "Detectar alimento"
    "Dieta" -> "Crear dieta personalizada"
    "Pies" -> "Nueva revisión"
    else -> "Agregar registro"
}

private fun colorForStatus(status: String): Color = when {
    status.contains("normal", ignoreCase = true) -> RiskGreen
    status.contains("rango", ignoreCase = true) -> RiskGreen
    status.contains("estable", ignoreCase = true) -> RiskGreen
    status.contains("alta", ignoreCase = true) -> RiskOrange
    status.contains("elevada", ignoreCase = true) -> RiskYellow
    status.contains("atención", ignoreCase = true) -> RiskRed
    status.contains("revisión", ignoreCase = true) -> RiskOrange
    status.contains("vigilancia", ignoreCase = true) -> RiskYellow
    else -> TealPrimary
}
