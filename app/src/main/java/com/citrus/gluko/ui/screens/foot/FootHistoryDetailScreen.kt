package com.citrus.gluko.ui.screens.foot

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Accessibility
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.citrus.gluko.data.GlukoRepository
import com.citrus.gluko.navigation.Screen
import com.citrus.gluko.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FootHistoryDetailScreen(navController: NavController) {
    val context = LocalContext.current
    val records = remember { GlukoRepository.getRecords(context, "Pies") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Historial de pies", fontWeight = FontWeight.SemiBold, color = TextPrimary) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, tint = TextPrimary)
                    }
                },
                actions = {
                    IconButton(onClick = {}) { Icon(Icons.Outlined.Share, null, tint = TealPrimary) }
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
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Evolución de riesgo", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Spacer(modifier = Modifier.height(16.dp))
                    if (records.isEmpty()) {
                        Text("Aún no hay revisiones de pie registradas.", fontSize = 13.sp, color = TextSecondary)
                    } else {
                        records.take(8).forEach { record ->
                            val color = colorForFootStatus(record.status)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(10.dp).background(color, RoundedCornerShape(5.dp)))
                                    Column {
                                        Text(record.timestamp, fontSize = 13.sp, color = TextSecondary)
                                        Text(record.value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                                    }
                                }
                                Box(modifier = Modifier.background(color.copy(alpha = 0.12f), RoundedCornerShape(20.dp)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                                    Text(record.status, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = color)
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text("Comparación de revisiones", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            Spacer(modifier = Modifier.height(10.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val comparison = records.take(2)
                if (comparison.isEmpty()) {
                    ComparisonCard("Sin revisión", "Pendiente", TealPrimary, Modifier.weight(1f))
                    ComparisonCard("Anterior", "N/D", TextSecondary, Modifier.weight(1f))
                } else {
                    comparison.forEachIndexed { index, record ->
                        ComparisonCard(
                            label = if (index == 0) "Actual" else "Anterior",
                            status = record.status,
                            color = colorForFootStatus(record.status),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (comparison.size == 1) {
                        ComparisonCard("Anterior", "N/D", TextSecondary, Modifier.weight(1f))
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = BlueBackground), elevation = CardDefaults.cardElevation(0.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Seguimiento", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        if (records.isEmpty()) "Realiza tu primera revisión para comparar cambios a través del tiempo."
                        else "GLUKO conserva tus revisiones para comparar evolución, alimentar el chatbot y mejorar las recomendaciones de cuidado.",
                        fontSize = 13.sp,
                        color = TextSecondary,
                        lineHeight = 19.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = { navController.navigate(Screen.FootReviewIntro.route) },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
            ) {
                Icon(Icons.Outlined.CameraAlt, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Nueva revisión", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
private fun ComparisonCard(label: String, status: String, color: Color, modifier: Modifier) {
    Card(modifier = modifier, shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(2.dp)) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, fontSize = 11.sp, color = TextSecondary)
            Spacer(modifier = Modifier.height(8.dp))
            Box(modifier = Modifier.fillMaxWidth().height(100.dp).background(color.copy(alpha = 0.1f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Accessibility, null, tint = color.copy(alpha = 0.45f), modifier = Modifier.size(48.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Box(modifier = Modifier.background(color.copy(alpha = 0.12f), RoundedCornerShape(20.dp)).padding(horizontal = 8.dp, vertical = 3.dp)) {
                Text(status, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = color)
            }
        }
    }
}

private fun colorForFootStatus(status: String): Color = when {
    status.contains("estable", ignoreCase = true) -> RiskGreen
    status.contains("vigilancia", ignoreCase = true) -> RiskYellow
    status.contains("revisión", ignoreCase = true) -> RiskOrange
    status.contains("atención", ignoreCase = true) -> RiskRed
    else -> TealPrimary
}
