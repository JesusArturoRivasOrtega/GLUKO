package com.citrus.gluko.ui.screens.records

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.outlined.ShowChart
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
import com.citrus.gluko.data.numericValue
import com.citrus.gluko.navigation.Screen
import com.citrus.gluko.ui.theme.*
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeightRegisterScreen(navController: NavController) {
    val context = LocalContext.current
    val latest = remember { GlukoRepository.getLatestRecord(context, "Peso")?.numericValue() }
    var weight by remember { mutableStateOf(latest?.let { "%.1f".format(Locale.US, it) } ?: "") }
    var note by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Registrar peso", fontWeight = FontWeight.SemiBold, color = TextPrimary) },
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
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Outlined.MonitorWeight, null, tint = BlueSecondary, modifier = Modifier.size(38.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Peso actual", fontSize = 14.sp, color = TextSecondary)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = weight,
                            onValueChange = { value ->
                                weight = value.filter { it.isDigit() || it == '.' || it == ',' }.take(6)
                            },
                            textStyle = androidx.compose.ui.text.TextStyle(
                                fontSize = 46.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                textAlign = TextAlign.Center
                            ),
                            modifier = Modifier.width(170.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BlueSecondary,
                                unfocusedBorderColor = Color(0xFFE5E7EB)
                            ),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true
                        )
                        Text("kg", fontSize = 20.sp, fontWeight = FontWeight.Medium, color = TextSecondary, modifier = Modifier.padding(bottom = 14.dp))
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
                        placeholder = { Text("Ej. después de despertar, antes de desayunar", color = TextSecondary) },
                        modifier = Modifier.fillMaxWidth().height(86.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BlueSecondary,
                            unfocusedBorderColor = Color(0xFFE5E7EB)
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    GlukoRepository.saveWeightRecord(context, weight, note)
                    navController.navigate(Screen.WeightDetail.route) {
                        popUpTo(Screen.WeightRegister.route) { inclusive = true }
                    }
                },
                enabled = weight.replace(',', '.').toDoubleOrNull() != null,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BlueSecondary)
            ) {
                Icon(Icons.Outlined.Check, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Guardar peso", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeightDetailScreen(navController: NavController) {
    val context = LocalContext.current
    val records = remember { GlukoRepository.getRecords(context, "Peso") }
    val values = records.mapNotNull { it.numericValue() }.take(12).reversed()
    val latest = values.lastOrNull()
    val previous = values.dropLast(1).lastOrNull()
    val change = if (latest != null && previous != null) latest - previous else null
    val profile = remember { GlukoRepository.getUserProfile(context) }
    val heightM = profile?.heightCm?.replace(',', '.')?.toDoubleOrNull()?.div(100.0)
    val bmi = if (latest != null && heightM != null && heightM > 0.0) latest / (heightM * heightM) else null

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Historial de peso", fontWeight = FontWeight.SemiBold, color = TextPrimary) },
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
                WeightStat(Modifier.weight(1f), "Actual", latest?.let { "%.1f".format(Locale.US, it) } ?: "N/D", "kg", BlueSecondary)
                WeightStat(Modifier.weight(1f), "Cambio", change?.let { "%+.1f".format(Locale.US, it) } ?: "N/D", "kg", if ((change ?: 0f) <= 0f) RiskGreen else RiskYellow)
                WeightStat(Modifier.weight(1f), "IMC", bmi?.let { "%.1f".format(Locale.US, it) } ?: "N/D", "kg/m²", TealPrimary)
            }

            Spacer(modifier = Modifier.height(14.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.ShowChart, null, tint = BlueSecondary, modifier = Modifier.size(20.dp))
                        Text("Tendencia registrada", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    if (values.size >= 2) {
                        WeightLineChart(values = values, color = BlueSecondary)
                    } else {
                        EmptyWeightState()
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { navController.navigate(Screen.WeightRegister.route) },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BlueSecondary)
            ) {
                Icon(Icons.Outlined.FitnessCenter, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Registrar nuevo peso", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text("Registros recientes", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            Spacer(modifier = Modifier.height(10.dp))

            records.forEach { record ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(42.dp).background(BlueBackground, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.MonitorWeight, null, tint = BlueSecondary, modifier = Modifier.size(22.dp))
                            }
                            Column {
                                Text(record.value, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                Text(record.detail, fontSize = 12.sp, color = TextSecondary, lineHeight = 16.sp)
                                Text(record.timestamp, fontSize = 11.sp, color = TextSecondary)
                            }
                        }
                        Text(record.status, fontSize = 12.sp, color = BlueSecondary, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
private fun WeightStat(modifier: Modifier, label: String, value: String, unit: String, color: Color) {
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
private fun EmptyWeightState() {
    Column(
        modifier = Modifier.fillMaxWidth().height(100.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Registra al menos dos pesos", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
        Text("La gráfica aparecerá automáticamente.", fontSize = 12.sp, color = TextSecondary)
    }
}

@Composable
private fun WeightLineChart(values: List<Float>, color: Color) {
    val maxV = values.maxOrNull() ?: 1f
    val minV = values.minOrNull() ?: 0f

    Canvas(modifier = Modifier.fillMaxWidth().height(110.dp)) {
        if (values.size < 2) return@Canvas
        val stepX = size.width / (values.size - 1)
        val path = Path()
        values.forEachIndexed { index, value ->
            val x = index * stepX
            val y = size.height - ((value - minV) / (maxV - minV + 1f)) * size.height * 0.78f - size.height * 0.11f
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color = color, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
        values.forEachIndexed { index, value ->
            val x = index * stepX
            val y = size.height - ((value - minV) / (maxV - minV + 1f)) * size.height * 0.78f - size.height * 0.11f
            drawCircle(color = color, radius = 4.dp.toPx(), center = Offset(x, y))
            drawCircle(color = Color.White, radius = 2.dp.toPx(), center = Offset(x, y))
        }
    }
}
