package com.citrus.gluko.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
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
import com.citrus.gluko.ui.theme.*

data class NotificationItem(
    val title: String,
    val body: String,
    val time: String,
    val icon: ImageVector,
    val color: Color,
    val isNew: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(navController: NavController) {
    val context = LocalContext.current
    var notifications by remember { mutableStateOf(buildNotifications(context)) }
    val newCount = notifications.count { it.isNew }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Notificaciones", fontWeight = FontWeight.SemiBold, color = TextPrimary) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, tint = TextPrimary)
                    }
                },
                actions = {
                    if (newCount > 0) {
                        TextButton(onClick = { notifications = notifications.map { it.copy(isNew = false) } }) {
                            Text("Leer todo ($newCount)", color = TealPrimary, fontSize = 13.sp)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = AppBackground
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (notifications.isEmpty()) {
                item { EmptyNotificationsCard() }
            } else {
                items(notifications) { notif ->
                    NotificationCard(notif)
                }
            }
            item { Spacer(modifier = Modifier.height(80.dp)) }
        }
    }
}

@Composable
private fun EmptyNotificationsCard() {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(2.dp)) {
        Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Outlined.NotificationsNone, null, tint = TealPrimary, modifier = Modifier.size(34.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text("Sin notificaciones", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text("GLUKO generará recordatorios conforme registres datos.", fontSize = 12.sp, color = TextSecondary)
        }
    }
}

@Composable
private fun NotificationCard(notif: NotificationItem) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = if (notif.isNew) Color.White else Color(0xFFFAFAFA)),
        elevation = CardDefaults.cardElevation(if (notif.isNew) 3.dp else 1.dp)
    ) {
        Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Top) {
            Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(notif.color.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                Icon(notif.icon, null, tint = notif.color, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    Text(notif.title, fontSize = 14.sp, fontWeight = if (notif.isNew) FontWeight.SemiBold else FontWeight.Normal, color = TextPrimary, modifier = Modifier.weight(1f), lineHeight = 19.sp)
                    if (notif.isNew) Box(modifier = Modifier.padding(top = 4.dp, start = 8.dp).size(8.dp).clip(CircleShape).background(TealPrimary))
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(notif.body, fontSize = 12.sp, color = TextSecondary, lineHeight = 17.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Text(notif.time, fontSize = 11.sp, color = TextSecondary)
            }
        }
    }
}

private fun buildNotifications(context: android.content.Context): List<NotificationItem> {
    val records = GlukoRepository.getRecords(context)
    val medications = GlukoRepository.getMedications(context)
    val latestFoot = GlukoRepository.getLatestFootDetection(context)
    val items = mutableListOf<NotificationItem>()

    if (records.none { it.type == "Glucosa" }) {
        items += NotificationItem("Glucosa pendiente", "Registra tu primera medición para activar gráficas y recomendaciones.", "Hoy", Icons.Outlined.WaterDrop, RiskYellow, true)
    }
    if (records.none { it.type == "Peso" }) {
        items += NotificationItem("Peso pendiente", "Agrega tu peso para que la dieta calcule mejor las porciones.", "Hoy", Icons.Outlined.MonitorWeight, BlueSecondary, true)
    }
    if (latestFoot == null) {
        items += NotificationItem("Revisión de pies pendiente", "Haz una revisión con cámara para guardar tu punto de partida.", "Hoy", Icons.Outlined.Accessibility, TealPrimary, true)
    } else if (latestFoot.riskLevel in listOf("high", "critical")) {
        items += NotificationItem("Atención de pie recomendada", latestFoot.summary, latestFoot.timestamp, Icons.Outlined.MedicalServices, RiskOrange, true)
    }
    val nextMedication = medications.firstOrNull { !it.taken }
    if (nextMedication != null) {
        items += NotificationItem("Medicamento pendiente", "${nextMedication.name} ${nextMedication.dose} · ${nextMedication.time}", nextMedication.timestamp, Icons.Outlined.Medication, Color(0xFF8B5CF6))
    }
    records.take(4).forEach { record ->
        items += NotificationItem(record.title, "${record.value} · ${record.detail}", record.timestamp, iconForNotification(record.type), colorForNotification(record.type))
    }
    return items
}

private fun iconForNotification(type: String): ImageVector = when (type) {
    "Glucosa" -> Icons.Outlined.WaterDrop
    "Presión" -> Icons.Outlined.Favorite
    "Peso" -> Icons.Outlined.MonitorWeight
    "Comida" -> Icons.Outlined.Restaurant
    "Dieta" -> Icons.AutoMirrored.Outlined.MenuBook
    "Pies" -> Icons.Outlined.Accessibility
    "Medicamento" -> Icons.Outlined.Medication
    else -> Icons.Outlined.Notifications
}

private fun colorForNotification(type: String): Color = when (type) {
    "Presión" -> Color(0xFFEF4444)
    "Peso" -> BlueSecondary
    "Comida" -> Color(0xFFF97316)
    "Dieta" -> BlueSecondary
    "Medicamento" -> Color(0xFF8B5CF6)
    else -> TealPrimary
}
