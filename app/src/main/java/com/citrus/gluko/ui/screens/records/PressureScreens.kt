package com.citrus.gluko.ui.screens.records

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.citrus.gluko.data.GlukoRepository
import com.citrus.gluko.data.numericValue
import com.citrus.gluko.data.secondaryNumericValue
import com.citrus.gluko.navigation.Screen
import com.citrus.gluko.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PressureRegisterScreen(navController: NavController) {
    val context = LocalContext.current
    var systolic by remember { mutableStateOf("") }
    var diastolic by remember { mutableStateOf("") }
    var pulse by remember { mutableStateOf("") }
    var selectedState by remember { mutableStateOf(-1) }
    val states = listOf("Tranquilo", "Mareado", "Dolor de cabeza", "Cansado")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Registrar presión", fontWeight = FontWeight.SemiBold, color = TextPrimary) },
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
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Outlined.Favorite, null, tint = Color(0xFFEF4444), modifier = Modifier.size(36.dp))
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.Bottom) {
                        PressureNumberField("Sistólica", systolic) { if (it.length <= 3 && it.all(Char::isDigit)) systolic = it }
                        Text("/", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = TextSecondary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp))
                        PressureNumberField("Diastólica", diastolic) { if (it.length <= 3 && it.all(Char::isDigit)) diastolic = it }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("mmHg", fontSize = 14.sp, color = TextSecondary)
                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = Color(0xFFF1F5F9))
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Outlined.FavoriteBorder, null, tint = BlueSecondary, modifier = Modifier.size(22.dp))
                        Text("Pulso (bpm):", fontSize = 14.sp, color = TextSecondary)
                        OutlinedTextField(
                            value = pulse,
                            onValueChange = { if (it.length <= 3 && it.all(Char::isDigit)) pulse = it },
                            modifier = Modifier.width(90.dp).height(52.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = TealPrimary, unfocusedBorderColor = Color(0xFFE5E7EB)),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(2.dp)) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("¿Cómo te sientes?", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        states.forEachIndexed { i, state ->
                            val selected = selectedState == i
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) TealPrimary else Color(0xFFF1F5F9))
                                    .clickable { selectedState = i }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(state, fontSize = 11.sp, color = if (selected) Color.White else TextSecondary, textAlign = TextAlign.Center, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    GlukoRepository.savePressureRecord(
                        context = context,
                        systolic = systolic,
                        diastolic = diastolic,
                        pulse = pulse,
                        state = states.getOrElse(selectedState) { "Sin detalle" }
                    )
                    navController.navigate(Screen.PressureDetail.route) {
                        popUpTo(Screen.PressureRegister.route) { inclusive = true }
                    }
                },
                enabled = systolic.isNotBlank() && diastolic.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
            ) {
                Icon(Icons.Outlined.Check, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Guardar registro", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1)), elevation = CardDefaults.cardElevation(0.dp)) {
                Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Outlined.Info, null, tint = RiskYellow, modifier = Modifier.size(18.dp))
                    Text("Si presentas síntomas intensos, dolor en el pecho o dificultad para respirar, consulta a un profesional.", fontSize = 12.sp, color = Color(0xFF7B6000), lineHeight = 17.sp)
                }
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
private fun PressureNumberField(label: String, value: String, onValue: (String) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 12.sp, color = TextSecondary)
        OutlinedTextField(
            value = value,
            onValueChange = onValue,
            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 40.sp, fontWeight = FontWeight.Bold, color = TextPrimary, textAlign = TextAlign.Center),
            modifier = Modifier.width(120.dp),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = TealPrimary, unfocusedBorderColor = Color(0xFFE5E7EB)),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PressureDetailScreen(navController: NavController) {
    val context = LocalContext.current
    val records = remember { GlukoRepository.getRecords(context, "Presión") }
    val systolicValues = records.mapNotNull { it.numericValue() }
    val diastolicValues = records.mapNotNull { it.secondaryNumericValue() }
    val chartValues = systolicValues.take(14).reversed()
    val avgSys = systolicValues.takeIf { it.isNotEmpty() }?.average()?.toInt()
    val avgDia = diastolicValues.takeIf { it.isNotEmpty() }?.average()?.toInt()
    val highestRecord = records.maxByOrNull { it.numericValue() ?: 0f }
    val normalCount = records.count { it.status == "Normal" }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Historial de presión", fontWeight = FontWeight.SemiBold, color = TextPrimary) },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(Modifier.weight(1f), "Promedio", if (avgSys != null && avgDia != null) "$avgSys/$avgDia" else "N/D", "mmHg", Color(0xFFEF4444))
                StatCard(Modifier.weight(1f), "Más alta", highestRecord?.value ?: "N/D", "", RiskOrange)
                StatCard(Modifier.weight(1f), "Normal", "$normalCount / ${records.size}", "registros", RiskGreen)
            }

            Spacer(modifier = Modifier.height(14.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Tendencia sistólica", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Spacer(modifier = Modifier.height(12.dp))
                    LineChart(values = chartValues, color = Color(0xFFEF4444))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            RecentHealthRecords(records, Icons.Outlined.Favorite, Color(0xFFEF4444))
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}
