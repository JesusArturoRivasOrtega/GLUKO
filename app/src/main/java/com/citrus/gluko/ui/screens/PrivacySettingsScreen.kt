package com.citrus.gluko.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.citrus.gluko.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacySettingsScreen(navController: NavController) {
    var shareWithDoctor by remember { mutableStateOf(true) }
    var shareWithCaregiver by remember { mutableStateOf(true) }
    var allowPdfReports by remember { mutableStateOf(true) }
    var allowAnonymousData by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Privacidad", fontWeight = FontWeight.SemiBold, color = TextPrimary) },
                navigationIcon = { IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.Outlined.ArrowBack, null, tint = TextPrimary) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = AppBackground
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Spacer(modifier = Modifier.height(16.dp))

            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MintBackground), elevation = CardDefaults.cardElevation(0.dp)) {
                Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Outlined.Lock, null, tint = TealPrimary, modifier = Modifier.size(20.dp))
                    Text("Tú controlas con quién se comparte tu información. Puedes cambiar estos permisos en cualquier momento.", fontSize = 13.sp, color = TealDark, lineHeight = 19.sp)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            PrivacySectionCard(title = "Compartir información") {
                PrivacyToggle(
                    icon = Icons.Outlined.MedicalServices,
                    iconColor = BlueSecondary,
                    title = "Compartir alertas con médico",
                    subtitle = "El médico verá tus alertas de riesgo e historial",
                    checked = shareWithDoctor,
                    onChecked = { shareWithDoctor = it }
                )
                HorizontalDivider(color = Color(0xFFF1F5F9), modifier = Modifier.padding(vertical = 4.dp))
                PrivacyToggle(
                    icon = Icons.Outlined.People,
                    iconColor = Color(0xFF8B5CF6),
                    title = "Compartir alertas con cuidador",
                    subtitle = "Tu cuidador recibirá notificaciones importantes",
                    checked = shareWithCaregiver,
                    onChecked = { shareWithCaregiver = it }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            PrivacySectionCard(title = "Datos y reportes") {
                PrivacyToggle(
                    icon = Icons.Outlined.PictureAsPdf,
                    iconColor = RiskOrange,
                    title = "Permitir reportes PDF",
                    subtitle = "Generar y exportar reportes de tus revisiones",
                    checked = allowPdfReports,
                    onChecked = { allowPdfReports = it }
                )
                HorizontalDivider(color = Color(0xFFF1F5F9), modifier = Modifier.padding(vertical = 4.dp))
                PrivacyToggle(
                    icon = Icons.Outlined.Analytics,
                    iconColor = TealPrimary,
                    title = "Datos anonimizados para estadísticas",
                    subtitle = "Ayuda a mejorar GLUKO. Sin información identificable.",
                    checked = allowAnonymousData,
                    onChecked = { allowAnonymousData = it }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Data deletion
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(2.dp)) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Zona de peligro", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = RiskRed)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RiskRed),
                        border = androidx.compose.foundation.BorderStroke(1.dp, RiskRed.copy(alpha = 0.5f))
                    ) {
                        Icon(Icons.Outlined.DeleteForever, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Eliminar cuenta y datos", fontSize = 14.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            icon = { Icon(Icons.Outlined.Warning, null, tint = RiskRed, modifier = Modifier.size(32.dp)) },
            title = { Text("¿Eliminar cuenta?", fontWeight = FontWeight.Bold) },
            text = { Text("Esta acción es permanente. Todos tus datos, historial y registros serán eliminados y no se pueden recuperar.", lineHeight = 20.sp) },
            confirmButton = { Button(onClick = { showDeleteDialog = false }, colors = ButtonDefaults.buttonColors(containerColor = RiskRed), shape = RoundedCornerShape(10.dp)) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("Cancelar") } },
            shape = RoundedCornerShape(20.dp)
        )
    }
}

@Composable
private fun PrivacySectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(2.dp)) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun PrivacyToggle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onChecked: (Boolean) -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(icon, null, tint = iconColor, modifier = Modifier.size(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, color = TextPrimary)
            Text(subtitle, fontSize = 12.sp, color = TextSecondary, lineHeight = 16.sp)
        }
        Switch(checked = checked, onCheckedChange = onChecked, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = TealPrimary))
    }
}
