package com.citrus.gluko.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.citrus.gluko.data.GlukoRepository
import com.citrus.gluko.data.UserProfile
import com.citrus.gluko.navigation.Screen
import com.citrus.gluko.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientSetupScreen(navController: NavController) {
    val context = LocalContext.current
    var step by remember { mutableStateOf(0) }
    val totalSteps = 4

    val stepTitles = listOf(
        "Datos básicos",
        "Información de diabetes",
        "Riesgo del pie",
        "Contacto y médico"
    )

    // Step 1 state
    var name by remember { mutableStateOf("") }
    var age by remember { mutableStateOf("") }
    var sex by remember { mutableStateOf("") }
    var weight by remember { mutableStateOf("") }
    var height by remember { mutableStateOf("") }

    // Step 2 state
    var diabetesType by remember { mutableStateOf("") }
    var yearsWithDiabetes by remember { mutableStateOf("") }
    var usesInsulin by remember { mutableStateOf(false) }

    // Step 3 state
    var hadWounds by remember { mutableStateOf(false) }
    var lossOfSensitivity by remember { mutableStateOf(false) }
    var burningPain by remember { mutableStateOf(false) }
    var circulationProblems by remember { mutableStateOf(false) }

    // Step 4 state
    var emergencyContact by remember { mutableStateOf("") }
    var doctor by remember { mutableStateOf("") }
    var shareWithDoctor by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // Progress header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(top = 52.dp, start = 20.dp, end = 20.dp, bottom = 16.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Configuración",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        "Paso ${step + 1} de $totalSteps",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { (step + 1).toFloat() / totalSteps },
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                    color = TealPrimary,
                    trackColor = Color(0xFFE5E7EB)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    stepTitles[step],
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = TealPrimary
                )
            }
        }

        HorizontalDivider(color = Color(0xFFF1F5F9))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(20.dp))

            when (step) {
                0 -> Step1BasicData(name, { name = it }, age, { age = it }, sex, { sex = it }, weight, { weight = it }, height, { height = it })
                1 -> Step2DiabetesInfo(diabetesType, { diabetesType = it }, yearsWithDiabetes, { yearsWithDiabetes = it }, usesInsulin, { usesInsulin = it })
                2 -> Step3FootRisk(hadWounds, { hadWounds = it }, lossOfSensitivity, { lossOfSensitivity = it }, burningPain, { burningPain = it }, circulationProblems, { circulationProblems = it })
                3 -> Step4Contact(emergencyContact, { emergencyContact = it }, doctor, { doctor = it }, shareWithDoctor, { shareWithDoctor = it })
            }

            Spacer(modifier = Modifier.height(20.dp))
        }

        // Bottom navigation
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (step > 0) {
                OutlinedButton(
                    onClick = { step-- },
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TealPrimary)
                ) {
                    Text("Anterior", fontSize = 15.sp)
                }
            }
            Button(
                onClick = {
                    if (step < totalSteps - 1) step++
                    else {
                        val profile = UserProfile(
                            email = GlukoRepository.currentEmail(context),
                            name = name,
                            age = age,
                            sex = sex,
                            weightKg = weight,
                            heightCm = height,
                            diabetesType = diabetesType,
                            yearsWithDiabetes = yearsWithDiabetes,
                            usesInsulin = usesInsulin,
                            hadWounds = hadWounds,
                            lossOfSensitivity = lossOfSensitivity,
                            burningPain = burningPain,
                            circulationProblems = circulationProblems,
                            emergencyContact = emergencyContact,
                            doctor = doctor,
                            shareWithDoctor = shareWithDoctor
                        )
                        GlukoRepository.saveUserProfile(context, profile)
                        if (weight.isNotBlank()) {
                            GlukoRepository.saveWeightRecord(context, weight, "Peso inicial del perfil")
                        }
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    }
                },
                modifier = Modifier.weight(if (step > 0) 1f else Float.MAX_VALUE).height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
            ) {
                Text(
                    if (step < totalSteps - 1) "Siguiente" else "Finalizar",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun Step1BasicData(
    name: String, onName: (String) -> Unit,
    age: String, onAge: (String) -> Unit,
    sex: String, onSex: (String) -> Unit,
    weight: String, onWeight: (String) -> Unit,
    height: String, onHeight: (String) -> Unit
) {
    SetupTextField("Nombre completo", name, onName, Icons.Outlined.Person)
    Spacer(Modifier.height(12.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            SetupTextField("Edad", age, onAge, Icons.Outlined.Cake, KeyboardType.Number)
        }
        Column(Modifier.weight(1f)) {
            SetupTextField("Sexo", sex, onSex, Icons.Outlined.Person)
        }
    }
    Spacer(Modifier.height(12.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            SetupTextField("Peso (kg)", weight, onWeight, Icons.Outlined.FitnessCenter, KeyboardType.Number)
        }
        Column(Modifier.weight(1f)) {
            SetupTextField("Estatura (cm)", height, onHeight, Icons.Outlined.Height, KeyboardType.Number)
        }
    }
}

@Composable
private fun Step2DiabetesInfo(
    diabetesType: String, onType: (String) -> Unit,
    years: String, onYears: (String) -> Unit,
    usesInsulin: Boolean, onInsulin: (Boolean) -> Unit
) {
    Text("Tipo de diabetes", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
    Spacer(Modifier.height(10.dp))
    listOf("Tipo 1", "Tipo 2", "Gestacional", "No estoy seguro").forEach { type ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .border(
                    1.dp,
                    if (diabetesType == type) TealPrimary else Color(0xFFE5E7EB),
                    RoundedCornerShape(10.dp)
                )
                .clickable { onType(type) }
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RadioButton(
                selected = diabetesType == type,
                onClick = { onType(type) },
                colors = RadioButtonDefaults.colors(selectedColor = TealPrimary)
            )
            Text(type, fontSize = 14.sp, color = TextPrimary)
        }
        Spacer(Modifier.height(8.dp))
    }
    Spacer(Modifier.height(8.dp))
    SetupTextField("Años con diabetes", years, onYears, Icons.Outlined.Schedule, KeyboardType.Number)
    Spacer(Modifier.height(14.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("¿Usa insulina?", fontSize = 14.sp, color = TextPrimary)
        Switch(checked = usesInsulin, onCheckedChange = onInsulin, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = TealPrimary))
    }
}

@Composable
private fun Step3FootRisk(
    hadWounds: Boolean, onWounds: (Boolean) -> Unit,
    lossOfSensitivity: Boolean, onSensitivity: (Boolean) -> Unit,
    burningPain: Boolean, onBurning: (Boolean) -> Unit,
    circulation: Boolean, onCirculation: (Boolean) -> Unit
) {
    val items = listOf(
        "¿Ha tenido heridas previas en los pies?" to hadWounds to onWounds,
        "¿Ha sentido pérdida de sensibilidad?" to lossOfSensitivity to onSensitivity,
        "¿Ha tenido ardor o dolor?" to burningPain to onBurning,
        "¿Tiene problemas de circulación?" to circulation to onCirculation,
    )
    items.forEach { (qAndA, action) ->
        val (question, answer) = qAndA
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(question, fontSize = 14.sp, color = TextPrimary, modifier = Modifier.weight(1f), lineHeight = 20.sp)
            Switch(
                checked = answer,
                onCheckedChange = action,
                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = TealPrimary)
            )
        }
        HorizontalDivider(color = Color(0xFFF1F5F9), modifier = Modifier.padding(vertical = 6.dp))
    }
}

@Composable
private fun Step4Contact(
    emergency: String, onEmergency: (String) -> Unit,
    doctor: String, onDoctor: (String) -> Unit,
    share: Boolean, onShare: (Boolean) -> Unit
) {
    SetupTextField("Contacto de emergencia", emergency, onEmergency, Icons.Outlined.Phone)
    Spacer(Modifier.height(12.dp))
    SetupTextField("Médico o centro de salud (opcional)", doctor, onDoctor, Icons.Outlined.LocalHospital)
    Spacer(Modifier.height(20.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("Compartir alertas con médico", fontSize = 14.sp, color = TextPrimary)
            Text("El médico recibirá tus alertas de riesgo", fontSize = 12.sp, color = TextSecondary)
        }
        Switch(checked = share, onCheckedChange = onShare, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = TealPrimary))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SetupTextField(
    label: String,
    value: String,
    onValue: (String) -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValue,
        label = { Text(label, fontSize = 13.sp) },
        leadingIcon = { Icon(icon, null, tint = TextSecondary, modifier = Modifier.size(20.dp)) },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = keyboardType),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = TealPrimary,
            unfocusedBorderColor = Color(0xFFE5E7EB)
        )
    )
}
