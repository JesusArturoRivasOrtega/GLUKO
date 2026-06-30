package com.citrus.gluko.ui.screens.records

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.citrus.gluko.data.GlukoRepository
import com.citrus.gluko.data.MedicationEntry
import com.citrus.gluko.data.nowLabel
import com.citrus.gluko.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicationsScreen(navController: NavController) {
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }
    var medications by remember { mutableStateOf(GlukoRepository.getMedications(context)) }
    val takenCount = medications.count { it.taken }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Medicamentos", fontWeight = FontWeight.SemiBold, color = TextPrimary) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, tint = TextPrimary)
                    }
                },
                actions = {
                    IconButton(onClick = { showAddDialog = true }) {
                        Icon(Icons.Outlined.Add, null, tint = TealPrimary)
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

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = TealPrimary),
                elevation = CardDefaults.cardElevation(0.dp)
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Medicamentos de hoy", fontSize = 13.sp, color = Color.White.copy(0.85f))
                        Text(
                            if (medications.isEmpty()) "Sin medicamentos registrados" else "$takenCount de ${medications.size} tomados",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        val percent = if (medications.isEmpty()) 0 else takenCount * 100 / medications.size.coerceAtLeast(1)
                        Text("$percent%", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            Text("Tratamiento registrado", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            Spacer(modifier = Modifier.height(12.dp))

            if (medications.isEmpty()) {
                EmptyMedicationCard(onAdd = { showAddDialog = true })
            } else {
                medications.forEachIndexed { index, med ->
                    MedCard(
                        med = med,
                        onToggle = {
                            GlukoRepository.updateMedicationTaken(context, index, !med.taken)
                            medications = GlukoRepository.getMedications(context)
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val next = medications.firstOrNull { !it.taken } ?: medications.firstOrNull()
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Próxima toma", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        Icon(Icons.Outlined.Schedule, null, tint = TealPrimary, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (next == null) {
                        Text("Agrega medicamentos para ver recordatorios.", fontSize = 13.sp, color = TextSecondary)
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Medication, null, tint = BlueSecondary, modifier = Modifier.size(22.dp))
                            Column {
                                Text("${next.name} ${next.dose}", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                                Text(next.time, fontSize = 12.sp, color = TextSecondary)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = { showAddDialog = true },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
            ) {
                Icon(Icons.Outlined.Add, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Agregar medicamento", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }

    if (showAddDialog) {
        AddMedDialog(
            onDismiss = { showAddDialog = false },
            onSave = { medication ->
                GlukoRepository.saveMedication(context, medication)
                medications = GlukoRepository.getMedications(context)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun EmptyMedicationCard(onAdd: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Outlined.Medication, null, tint = TealPrimary, modifier = Modifier.size(34.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text("Aún no hay medicamentos", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text("Agrega tu tratamiento para registrar tomas y verlo en el Home.", fontSize = 12.sp, color = TextSecondary)
            Spacer(modifier = Modifier.height(12.dp))
            TextButton(onClick = onAdd) { Text("Agregar ahora", color = TealPrimary, fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun MedCard(med: MedicationEntry, onToggle: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(if (med.taken) RiskGreenBg else Color(0xFFF1F5F9)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.Medication,
                        null,
                        tint = if (med.taken) RiskGreen else TextSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column {
                    Text(med.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Text("${med.dose} · ${med.time}", fontSize = 12.sp, color = TextSecondary)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (med.taken) {
                    Box(modifier = Modifier.background(RiskGreenBg, RoundedCornerShape(20.dp)).padding(horizontal = 8.dp, vertical = 3.dp)) {
                        Text("Tomado", fontSize = 11.sp, color = RiskGreen, fontWeight = FontWeight.Medium)
                    }
                }
                Checkbox(checked = med.taken, onCheckedChange = { onToggle() }, colors = CheckboxDefaults.colors(checkedColor = TealPrimary))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddMedDialog(onDismiss: () -> Unit, onSave: (MedicationEntry) -> Unit) {
    var name by remember { mutableStateOf("") }
    var dose by remember { mutableStateOf("") }
    var time by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Agregar medicamento", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre del medicamento") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = TealPrimary, unfocusedBorderColor = Color(0xFFE5E7EB)))
                OutlinedTextField(value = dose, onValueChange = { dose = it }, label = { Text("Dosis") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = TealPrimary, unfocusedBorderColor = Color(0xFFE5E7EB)))
                OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text("Horario (ej. 8:00 AM)") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = TealPrimary, unfocusedBorderColor = Color(0xFFE5E7EB)))
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(MedicationEntry(name.trim(), dose.trim(), time.trim(), false, nowLabel())) },
                enabled = name.isNotBlank() && dose.isNotBlank() && time.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                shape = RoundedCornerShape(10.dp)
            ) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = TextSecondary) }
        },
        shape = RoundedCornerShape(20.dp)
    )
}
