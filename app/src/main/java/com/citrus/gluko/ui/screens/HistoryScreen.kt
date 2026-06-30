package com.citrus.gluko.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.citrus.gluko.data.GlukoRepository
import com.citrus.gluko.data.HealthRecord
import com.citrus.gluko.navigation.Screen
import com.citrus.gluko.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(navController: NavController) {
    val context = LocalContext.current
    var selectedFilter by remember { mutableStateOf("Todo") }
    val entries = remember { GlukoRepository.getRecords(context) }
    val filters = listOf("Todo") + entries.map { it.type }.distinct()
    val filtered = if (selectedFilter == "Todo") entries else entries.filter { it.type == selectedFilter }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Historial", fontWeight = FontWeight.SemiBold, color = TextPrimary) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, tint = TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = AppBackground
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            LazyRow(
                modifier = Modifier.background(Color.White).padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filters) { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter, fontSize = 13.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TealPrimary,
                            selectedLabelColor = Color.White,
                            containerColor = Color(0xFFF1F5F9),
                            labelColor = TextSecondary
                        ),
                        shape = RoundedCornerShape(20.dp),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedFilter == filter,
                            borderColor = Color.Transparent,
                            selectedBorderColor = Color.Transparent
                        )
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (filtered.isEmpty()) {
                    item { EmptyHistoryCard() }
                } else {
                    items(filtered) { entry ->
                        HistoryCard(entry = entry, onClick = {
                            when (entry.type) {
                                "Pies" -> navController.navigate(Screen.FootHistoryDetail.route)
                                "Glucosa" -> navController.navigate(Screen.GlucoseDetail.route)
                                "Presión" -> navController.navigate(Screen.PressureDetail.route)
                                "Peso" -> navController.navigate(Screen.WeightDetail.route)
                                "Comida" -> navController.navigate(Screen.FoodDetector.route)
                                "Dieta" -> navController.navigate(Screen.DietPlan.route)
                            }
                        })
                    }
                }
                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }
    }
}

@Composable
private fun EmptyHistoryCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Outlined.History, null, tint = TealPrimary, modifier = Modifier.size(34.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text("Aún no hay historial", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text("Cada medición, dieta, alimento o revisión aparecerá aquí.", fontSize = 12.sp, color = TextSecondary)
        }
    }
}

@Composable
private fun HistoryCard(entry: HealthRecord, onClick: () -> Unit) {
    val icon = iconForType(entry.type)
    val color = colorForType(entry.type, entry.status)
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(color.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = color, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(entry.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                Text("${entry.value} · ${entry.detail}", fontSize = 12.sp, color = TextSecondary, lineHeight = 16.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text(entry.timestamp, fontSize = 11.sp, color = TextSecondary)
            }
            Column(horizontalAlignment = Alignment.End) {
                Box(modifier = Modifier.background(color.copy(alpha = 0.12f), RoundedCornerShape(20.dp)).padding(horizontal = 8.dp, vertical = 4.dp)) {
                    Text(entry.status, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = color)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Icon(Icons.Outlined.ChevronRight, null, tint = TextSecondary, modifier = Modifier.size(16.dp))
            }
        }
    }
}

private fun iconForType(type: String): ImageVector = when (type) {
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

private fun colorForType(type: String, status: String): Color = when {
    status.contains("atención", ignoreCase = true) -> RiskRed
    status.contains("alta", ignoreCase = true) -> RiskOrange
    status.contains("elevada", ignoreCase = true) -> RiskYellow
    status.contains("vigilancia", ignoreCase = true) -> RiskYellow
    status.contains("normal", ignoreCase = true) -> RiskGreen
    status.contains("rango", ignoreCase = true) -> RiskGreen
    type == "Presión" -> Color(0xFFEF4444)
    type == "Comida" -> Color(0xFFF97316)
    type == "Peso" -> BlueSecondary
    type == "Dieta" -> BlueSecondary
    else -> TealPrimary
}
