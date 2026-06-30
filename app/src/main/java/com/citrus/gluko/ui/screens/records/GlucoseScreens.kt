package com.citrus.gluko.ui.screens.records

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.citrus.gluko.data.GlukoRepository
import com.citrus.gluko.data.HealthRecord
import com.citrus.gluko.data.numericValue
import com.citrus.gluko.navigation.Screen
import com.citrus.gluko.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlucoseRegisterScreen(navController: NavController) {
    val context = LocalContext.current
    var glucoseValue by remember { mutableStateOf("") }
    var selectedMoment by remember { mutableStateOf(-1) }
    var note by remember { mutableStateOf("") }
    val moments = listOf("En ayunas", "Antes de comer", "Después de comer", "Antes de dormir", "Otro")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Registrar glucosa", fontWeight = FontWeight.SemiBold, color = TextPrimary) },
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
                    Icon(Icons.Outlined.WaterDrop, null, tint = TealPrimary, modifier = Modifier.size(36.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Valor de glucosa", fontSize = 14.sp, color = TextSecondary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = glucoseValue,
                            onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) glucoseValue = it },
                            textStyle = androidx.compose.ui.text.TextStyle(
                                fontSize = 48.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                textAlign = TextAlign.Center
                            ),
                            modifier = Modifier.width(160.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = TealPrimary,
                                unfocusedBorderColor = Color(0xFFE5E7EB)
                            ),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true
                        )
                        Text("mg/dL", fontSize = 18.sp, fontWeight = FontWeight.Medium, color = TextSecondary, modifier = Modifier.padding(bottom = 14.dp))
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("<70" to RiskRed, "70-180" to RiskGreen, "181-250" to RiskYellow, ">250" to RiskOrange).forEach { (label, color) ->
                            Box(modifier = Modifier.background(color.copy(alpha = 0.1f), RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 3.dp)) {
                                Text(label, fontSize = 10.sp, color = color, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("¿Cuándo tomaste la medición?", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                    Spacer(modifier = Modifier.height(12.dp))
                    moments.chunked(2).forEachIndexed { rowIdx, rowItems ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowItems.forEachIndexed { colIdx, moment ->
                                val idx = rowIdx * 2 + colIdx
                                val isSelected = selectedMoment == idx
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(if (isSelected) TealPrimary else Color(0xFFF1F5F9), RoundedCornerShape(10.dp))
                                        .clickable { selectedMoment = idx }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(moment, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal, color = if (isSelected) Color.White else TextSecondary)
                                }
                            }
                            if (rowItems.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                        if (rowIdx < moments.chunked(2).lastIndex) Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Nota opcional", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        placeholder = { Text("¿Cómo te sientes?", color = TextSecondary) },
                        modifier = Modifier.fillMaxWidth().height(80.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TealPrimary,
                            unfocusedBorderColor = Color(0xFFE5E7EB)
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    GlukoRepository.saveGlucoseRecord(
                        context = context,
                        value = glucoseValue,
                        moment = moments.getOrElse(selectedMoment) { "Otro" },
                        note = note
                    )
                    navController.navigate(Screen.GlucoseDetail.route) {
                        popUpTo(Screen.GlucoseRegister.route) { inclusive = true }
                    }
                },
                enabled = glucoseValue.isNotBlank() && selectedMoment >= 0,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
            ) {
                Icon(Icons.Outlined.Check, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Guardar registro", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlucoseDetailScreen(navController: NavController) {
    val context = LocalContext.current
    val records = remember { GlukoRepository.getRecords(context, "Glucosa") }
    val values = records.mapNotNull { it.numericValue() }
    val chartValues = values.take(14).reversed()
    val average = values.takeIf { it.isNotEmpty() }?.average()?.toInt()
    val highest = values.maxOrNull()?.toInt()
    val lowest = values.minOrNull()?.toInt()
    val inRange = values.count { it in 70f..180f }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Historial de glucosa", fontWeight = FontWeight.SemiBold, color = TextPrimary) },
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
                listOf(
                    Triple("Promedio", average?.toString() ?: "N/D", "mg/dL"),
                    Triple("Más alto", highest?.toString() ?: "N/D", "mg/dL"),
                    Triple("Más bajo", lowest?.toString() ?: "N/D", "mg/dL"),
                ).forEach { (label, value, unit) ->
                    StatCard(Modifier.weight(1f), label, value, unit, TealPrimary)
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
                    Text("Tendencia registrada", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Spacer(modifier = Modifier.height(12.dp))
                    LineChart(values = chartValues, color = TealPrimary)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MintBackground),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("En rango", fontSize = 12.sp, color = TealDark)
                        Text("$inRange / ${values.size}", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TealPrimary)
                        Text("registros", fontSize = 11.sp, color = TealDark)
                    }
                }
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = RiskYellowBg),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Total", fontSize = 12.sp, color = Color(0xFF7B6000))
                        Text("${values.size}", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = RiskYellow)
                        Text("mediciones", fontSize = 11.sp, color = Color(0xFF7B6000))
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            RecentHealthRecords(records, Icons.Outlined.WaterDrop, TealPrimary)
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
fun StatCard(modifier: Modifier, label: String, value: String, unit: String, color: Color) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, fontSize = 11.sp, color = TextSecondary)
            Text(value, fontSize = 21.sp, fontWeight = FontWeight.Bold, color = color)
            Text(unit, fontSize = 10.sp, color = TextSecondary)
        }
    }
}

@Composable
fun RecentHealthRecords(records: List<HealthRecord>, icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color) {
    Text("Registros recientes", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
    Spacer(modifier = Modifier.height(10.dp))
    if (records.isEmpty()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Text("Aún no hay registros.", fontSize = 13.sp, color = TextSecondary, modifier = Modifier.padding(16.dp))
        }
        return
    }
    records.take(8).forEach { record ->
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(44.dp).background(color.copy(alpha = 0.10f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                        Icon(icon, null, tint = color, modifier = Modifier.size(22.dp))
                    }
                    Column {
                        Text(record.value, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text(record.detail.ifBlank { record.title }, fontSize = 12.sp, color = TextSecondary, lineHeight = 16.sp)
                        Text(record.timestamp, fontSize = 11.sp, color = TextSecondary)
                    }
                }
                Text(record.status, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = color)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
fun LineChart(values: List<Float>, color: Color) {
    if (values.size < 2) {
        EmptyChartMessage("Registra al menos dos datos para ver la tendencia.")
        return
    }
    val maxV = values.maxOrNull() ?: 1f
    val minV = values.minOrNull() ?: 0f

    Canvas(modifier = Modifier.fillMaxWidth().height(100.dp)) {
        val stepX = size.width / (values.size - 1)
        val path = Path()
        values.forEachIndexed { i, v ->
            val x = i * stepX
            val y = size.height - ((v - minV) / (maxV - minV + 1f)) * size.height * 0.8f - size.height * 0.1f
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color = color, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))

        values.forEachIndexed { i, v ->
            val x = i * stepX
            val y = size.height - ((v - minV) / (maxV - minV + 1f)) * size.height * 0.8f - size.height * 0.1f
            drawCircle(color = color, radius = 4.dp.toPx(), center = Offset(x, y))
            drawCircle(color = Color.White, radius = 2.dp.toPx(), center = Offset(x, y))
        }
    }
}

@Composable
fun EmptyChartMessage(text: String) {
    Box(modifier = Modifier.fillMaxWidth().height(90.dp), contentAlignment = Alignment.Center) {
        Text(text, fontSize = 12.sp, color = TextSecondary)
    }
}
