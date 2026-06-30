package com.citrus.gluko.ui.screens.records

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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

data class SymptomItem(val label: String, val icon: ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SymptomsRegisterScreen(navController: NavController) {
    val context = LocalContext.current
    val symptoms = listOf(
        SymptomItem("Mareo", Icons.Outlined.Adjust),
        SymptomItem("Cansancio", Icons.Outlined.BatteryAlert),
        SymptomItem("Dolor de cabeza", Icons.Outlined.HeadsetOff),
        SymptomItem("Visión borrosa", Icons.Outlined.VisibilityOff),
        SymptomItem("Mucha sed", Icons.Outlined.LocalDrink),
        SymptomItem("Dolor en pie", Icons.Outlined.Accessibility),
        SymptomItem("Ardor en pie", Icons.Outlined.LocalFireDepartment),
        SymptomItem("Entumecimiento", Icons.Outlined.SignalCellularNodata),
        SymptomItem("Herida visible", Icons.Outlined.Warning),
    )

    val selectedSymptoms = remember { mutableStateSetOf<String>() }
    val intensities = remember { mutableStateMapOf<String, Int>() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Registrar síntomas", fontWeight = FontWeight.SemiBold, color = TextPrimary) },
                navigationIcon = { IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.Outlined.ArrowBack, null, tint = TextPrimary) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = AppBackground
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MintBackground), elevation = CardDefaults.cardElevation(0.dp)) {
                    Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Outlined.Info, null, tint = TealPrimary, modifier = Modifier.size(18.dp))
                        Text("Selecciona los síntomas que estás sintiendo y su intensidad.", fontSize = 13.sp, color = TealDark, lineHeight = 18.sp)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text("¿Cómo te sientes hoy?", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                Spacer(modifier = Modifier.height(12.dp))

                // Symptom grid
                symptoms.chunked(3).forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { symptom ->
                            val isSelected = selectedSymptoms.contains(symptom.label)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (isSelected) TealPrimary.copy(alpha = 0.1f) else Color.White)
                                    .clickable {
                                        if (isSelected) selectedSymptoms.remove(symptom.label)
                                        else selectedSymptoms.add(symptom.label)
                                    }
                                    .padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    symptom.icon, null,
                                    tint = if (isSelected) TealPrimary else TextSecondary,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    symptom.label, fontSize = 10.sp,
                                    color = if (isSelected) TealPrimary else TextSecondary,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    lineHeight = 14.sp,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                if (isSelected) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Box(modifier = Modifier.size(8.dp).clip(androidx.compose.foundation.shape.CircleShape).background(TealPrimary))
                                }
                            }
                        }
                        repeat(3 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // Intensity for selected symptoms
                if (selectedSymptoms.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Intensidad", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Spacer(modifier = Modifier.height(12.dp))

                    selectedSymptoms.forEach { label ->
                        val intensity = intensities[label] ?: 0
                        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(2.dp)) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("Leve", "Moderado", "Fuerte").forEachIndexed { i, level ->
                                        val sel = intensity == i + 1
                                        val color = when (i) { 0 -> RiskYellow; 1 -> RiskOrange; else -> RiskRed }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (sel) color.copy(alpha = 0.12f) else Color(0xFFF1F5F9))
                                                .clickable { intensities[label] = i + 1 }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(level, fontSize = 12.sp, color = if (sel) color else TextSecondary, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal)
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }

            Box(modifier = Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 16.dp, vertical = 12.dp)) {
                Button(
                    onClick = {
                        val selected = selectedSymptoms.associateWith { intensities[it] ?: 1 }
                        GlukoRepository.saveSymptomsRecord(context, selected)
                        navController.popBackStack()
                    },
                    enabled = selectedSymptoms.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                ) {
                    Icon(Icons.Outlined.Check, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Guardar síntomas (${selectedSymptoms.size})", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
