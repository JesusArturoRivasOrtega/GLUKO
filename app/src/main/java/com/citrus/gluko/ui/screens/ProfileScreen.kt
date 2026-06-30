package com.citrus.gluko.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.citrus.gluko.data.GlukoRepository
import com.citrus.gluko.navigation.Screen
import com.citrus.gluko.ui.theme.*

@Composable
fun ProfileScreen(navController: NavController) {
    val context = LocalContext.current
    val profile = remember { GlukoRepository.getUserProfile(context) }
    val records = remember { GlukoRepository.getRecords(context) }
    val pendingFirebase = remember { GlukoRepository.pendingFirebaseItems(context) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            icon = { Icon(Icons.Outlined.Logout, null, tint = RiskRed) },
            title = { Text("¿Cerrar sesión?", fontWeight = FontWeight.Bold) },
            text = { Text("Se cerrará tu sesión en este dispositivo. Tus datos locales quedarán guardados para la próxima sincronización.", fontSize = 14.sp, color = TextSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        GlukoRepository.logout(context)
                        showLogoutDialog = false
                        navController.navigate(Screen.Auth.createRoute("login")) {
                            popUpTo(Screen.Home.route) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = RiskRed)
                ) { Text("Cerrar sesión", fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) { Text("Cancelar") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .verticalScroll(rememberScrollState())
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color(0xFF065F5F), TealDark, TealPrimary, Color(0xFF1ABABA))))
                .statusBarsPadding()
                .padding(top = 20.dp, bottom = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(modifier = Modifier.size(88.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Person, null, tint = Color.White, modifier = Modifier.size(52.dp))
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(profile?.name?.ifBlank { "Usuario GLUKO" } ?: "Usuario GLUKO", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("${profile?.diabetesType?.ifBlank { "Diabetes no especificada" } ?: "Perfil pendiente"} · ${profile?.age?.ifBlank { "edad N/D" } ?: "edad N/D"} años", color = Color.White.copy(alpha = 0.82f), fontSize = 14.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Box(modifier = Modifier.background(Color.White.copy(alpha = 0.18f), RoundedCornerShape(20.dp)).padding(horizontal = 14.dp, vertical = 5.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.CloudSync, null, tint = Color(0xFFFFD54F), modifier = Modifier.size(16.dp))
                        Text("$pendingFirebase elementos listos para Firebase", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Spacer(modifier = Modifier.height(20.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickStat(Modifier.weight(1f), "${records.size}", "Registros", TealPrimary)
                QuickStat(Modifier.weight(1f), "${records.count { it.type == "Pies" }}", "Revisiones", BlueSecondary)
                QuickStat(Modifier.weight(1f), profile?.weightKg?.ifBlank { "N/D" } ?: "N/D", "Peso kg", RiskYellow)
            }

            Spacer(modifier = Modifier.height(18.dp))

            SectionCard(title = "Datos médicos") {
                InfoRow(Icons.Outlined.WaterDrop, "Tipo de diabetes", profile?.diabetesType?.ifBlank { "Pendiente" } ?: "Pendiente", TealPrimary)
                Divider()
                InfoRow(Icons.Outlined.Schedule, "Años con diabetes", profile?.yearsWithDiabetes?.ifBlank { "Pendiente" } ?: "Pendiente", BlueSecondary)
                Divider()
                InfoRow(Icons.Outlined.MonitorWeight, "Peso registrado", profile?.weightKg?.let { "$it kg" } ?: "Pendiente", RiskGreen)
                Divider()
                InfoRow(Icons.Outlined.Height, "Estatura", profile?.heightCm?.let { "$it cm" } ?: "Pendiente", Color(0xFF8B5CF6))
                Divider()
                InfoRow(Icons.Outlined.Medication, "Usa insulina", if (profile?.usesInsulin == true) "Sí" else "No", RiskYellow)
            }

            Spacer(modifier = Modifier.height(14.dp))

            SectionCard(title = "Contactos de salud") {
                InfoRow(Icons.Outlined.LocalHospital, "Médico o centro", profile?.doctor?.ifBlank { "No registrado" } ?: "No registrado", TealPrimary)
                Divider()
                InfoRow(Icons.Outlined.Phone, "Emergencia", profile?.emergencyContact?.ifBlank { "No registrado" } ?: "No registrado", RiskOrange)
                Divider()
                InfoRow(Icons.Outlined.Share, "Compartir alertas", if (profile?.shareWithDoctor == true) "Activado" else "Desactivado", BlueSecondary)
            }

            Spacer(modifier = Modifier.height(14.dp))

            SectionCard(title = "Mi cuenta") {
                MenuOption(Icons.Outlined.History, "Historial completo", "Todos tus registros") {
                    navController.navigate(Screen.History.route)
                }
                Divider()
                MenuOption(Icons.Outlined.Notifications, "Notificaciones", "Alertas y recordatorios") {
                    navController.navigate(Screen.Notifications.route)
                }
                Divider()
                MenuOption(Icons.Outlined.Lock, "Privacidad y datos", "Compartir con médico y cuidadores") {
                    navController.navigate(Screen.PrivacySettings.route)
                }
                Divider()
                MenuOption(Icons.Outlined.CloudSync, "Firebase", "$pendingFirebase cambios en cola local") {}
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = { showLogoutDialog = true },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RiskRedBg, contentColor = RiskRed),
                elevation = ButtonDefaults.buttonElevation(0.dp)
            ) {
                Icon(Icons.Outlined.Logout, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Cerrar sesión", fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                "GLUKO es una herramienta de apoyo preventivo y no sustituye una consulta médica profesional. v1.0.0",
                fontSize = 11.sp,
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            Spacer(modifier = Modifier.height(110.dp))
        }
    }
}

@Composable
private fun QuickStat(modifier: Modifier, value: String, label: String, color: Color) {
    Card(modifier = modifier, shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(2.dp)) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = color, maxLines = 1)
            Text(label, fontSize = 10.sp, color = TextSecondary)
        }
    }
}

@Composable
private fun Divider() {
    HorizontalDivider(modifier = Modifier.padding(horizontal = 4.dp), color = Color(0xFFF1F5F9))
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(2.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun InfoRow(icon: ImageVector, label: String, value: String, iconColor: Color) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(iconColor.copy(alpha = 0.10f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = iconColor, modifier = Modifier.size(16.dp))
            }
            Text(label, fontSize = 13.sp, color = TextSecondary)
        }
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
    }
}

@Composable
private fun MenuOption(icon: ImageVector, label: String, subtitle: String, onClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(TealPrimary.copy(alpha = 0.10f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = TealPrimary, modifier = Modifier.size(18.dp))
            }
            Column {
                Text(label, fontSize = 14.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
                Text(subtitle, fontSize = 11.sp, color = TextSecondary)
            }
        }
        IconButton(onClick = onClick, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Outlined.ChevronRight, null, tint = TextSecondary, modifier = Modifier.size(18.dp))
        }
    }
}
