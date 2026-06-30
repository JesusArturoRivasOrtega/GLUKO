package com.citrus.gluko.ui.screens.records

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.citrus.gluko.ai.DietItem
import com.citrus.gluko.ai.DietMeal
import com.citrus.gluko.ai.DietPlan
import com.citrus.gluko.ai.GroqClient
import com.citrus.gluko.ai.WeeklyDietPlan
import com.citrus.gluko.data.DietHealthSnapshot
import com.citrus.gluko.data.GlukoRepository
import com.citrus.gluko.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DietPlanScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var weeklyPlan by remember { mutableStateOf<WeeklyDietPlan?>(null) }
    var selectedDayIndex by remember { mutableStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var loadingLabel by remember { mutableStateOf("Creando menú semanal") }
    var dietNotes by remember { mutableStateOf(GlukoRepository.getDietNotes(context)) }
    var contextVersion by remember { mutableStateOf(0) }
    val dietSnapshot = remember(contextVersion) { GlukoRepository.getDietHealthSnapshot(context) }

    fun refreshWeek() {
        isLoading = true
        loadingLabel = "Creando menú semanal"
        GlukoRepository.saveDietNotes(context, dietNotes)
        contextVersion += 1
        scope.launch {
            val generated = GroqClient.generateWeeklyDietPlan(context, dietNotes)
            weeklyPlan = generated
            selectedDayIndex = selectedDayIndex.coerceIn(0, generated.days.lastIndex.coerceAtLeast(0))
            isLoading = false
        }
    }

    fun refreshSelectedDay() {
        val current = weeklyPlan?.days?.getOrNull(selectedDayIndex) ?: return
        isLoading = true
        loadingLabel = "Regenerando ${current.day}"
        GlukoRepository.saveDietNotes(context, dietNotes)
        contextVersion += 1
        scope.launch {
            val newDay = GroqClient.regenerateDietDay(context, current.day, dietNotes)
            val currentDays = weeklyPlan?.days.orEmpty().toMutableList()
            if (selectedDayIndex in currentDays.indices) {
                currentDays[selectedDayIndex] = newDay
                weeklyPlan = WeeklyDietPlan(currentDays, weeklyPlan?.rawText.orEmpty())
            }
            isLoading = false
        }
    }

    fun saveSelectedDay() {
        val current = weeklyPlan?.days?.getOrNull(selectedDayIndex) ?: return
        GlukoRepository.saveDietGenerated(
            context = context,
            title = "${current.day} - ${current.title}",
            detail = current.toRecordDetail()
        )
        scope.launch {
            snackbarHostState.showSnackbar("${current.day} guardado en tus registros")
        }
    }

    fun saveNotes() {
        GlukoRepository.saveDietNotes(context, dietNotes)
        contextVersion += 1
        scope.launch {
            snackbarHostState.showSnackbar("Objetivo de dieta guardado para Groq y el chatbot")
        }
    }

    LaunchedEffect(Unit) {
        refreshWeek()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Dieta GLUKO", fontWeight = FontWeight.SemiBold, color = TextPrimary) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, tint = TextPrimary)
                    }
                },
                actions = {
                    IconButton(onClick = { refreshWeek() }, enabled = !isLoading) {
                        Icon(Icons.Outlined.Refresh, "Regenerar semana", tint = TealPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = AppBackground
    ) { padding ->
        val safeWeekly = weeklyPlan ?: GroqClient.fallbackWeeklyDietPlan()
        if (isLoading && weeklyPlan == null) {
            LoadingDiet(label = loadingLabel, modifier = Modifier.fillMaxSize().padding(padding))
        } else {
            val days = safeWeekly.days.ifEmpty { GroqClient.fallbackWeeklyDietPlan().days }
            val currentPlan = days.getOrNull(selectedDayIndex) ?: days.first()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp)
            ) {
                Spacer(modifier = Modifier.height(14.dp))
                DaySelectorBar(
                    days = days,
                    selectedIndex = selectedDayIndex,
                    enabled = !isLoading,
                    onSelected = { selectedDayIndex = it }
                )
                Spacer(modifier = Modifier.height(14.dp))

                DietContextPanel(
                    notes = dietNotes,
                    onNotesChange = { dietNotes = it },
                    snapshot = dietSnapshot,
                    isLoading = isLoading,
                    onSaveNotes = { saveNotes() }
                )
                Spacer(modifier = Modifier.height(14.dp))

                DietHero(plan = currentPlan, isLoading = isLoading, loadingLabel = loadingLabel)
                Spacer(modifier = Modifier.height(14.dp))

                DietActions(
                    isLoading = isLoading,
                    onSave = { saveSelectedDay() },
                    onRegenerateDay = { refreshSelectedDay() },
                    onRegenerateWeek = { refreshWeek() }
                )

                Spacer(modifier = Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricCard(Modifier.weight(1f), "Energía", currentPlan.calories, Icons.Outlined.LocalFireDepartment, RiskOrange)
                    MetricCard(Modifier.weight(1f), "Enfoque", currentPlan.focus, Icons.Outlined.TrackChanges, TealPrimary)
                }

                Spacer(modifier = Modifier.height(18.dp))
                Text("Plan de ${currentPlan.day}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                currentPlan.meals.forEach { meal ->
                    MealCard(meal = meal)
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Spacer(modifier = Modifier.height(8.dp))
                DietListCard(
                    title = "Recomendaciones",
                    icon = Icons.Outlined.CheckCircle,
                    color = RiskGreen,
                    items = currentPlan.recommendations.ifEmpty {
                        listOf("Registra tus glucosas antes y después de comidas nuevas.", "Mantén carbohidratos medidos y acompañados de verduras.")
                    }
                )
                Spacer(modifier = Modifier.height(12.dp))
                DietListCard(
                    title = "Cuidado importante",
                    icon = Icons.Outlined.Warning,
                    color = RiskYellow,
                    items = currentPlan.warnings.ifEmpty {
                        listOf("Este plan no sustituye indicaciones de tu médico.", "Si usas insulina, confirma cambios de dieta con un profesional.")
                    }
                )

                Spacer(modifier = Modifier.height(34.dp))
            }
        }
    }
}

@Composable
private fun DietContextPanel(
    notes: String,
    onNotesChange: (String) -> Unit,
    snapshot: DietHealthSnapshot,
    isLoading: Boolean,
    onSaveNotes: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MintBackground),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Psychology, null, tint = TealPrimary, modifier = Modifier.size(22.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Objetivo de dieta", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text("Groq y el chatbot usarán estas notas junto con tus registros.", fontSize = 12.sp, color = TextSecondary, lineHeight = 17.sp)
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = onNotesChange,
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                maxLines = 5,
                enabled = !isLoading,
                placeholder = {
                    Text(
                        "Ej. Quiero bajar de peso sanamente según mi IMC, evitar refrescos y preparar comidas económicas.",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TealPrimary,
                    unfocusedBorderColor = Color(0xFFE5E7EB),
                    focusedContainerColor = Color(0xFFF8FFFD),
                    unfocusedContainerColor = Color(0xFFF8FFFD)
                )
            )

            Button(
                onClick = onSaveNotes,
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth().height(46.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
            ) {
                Icon(Icons.Outlined.Save, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Guardar objetivo", fontWeight = FontWeight.SemiBold)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                HealthSignal(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.WaterDrop,
                    label = "Glucosa",
                    value = snapshot.latestGlucose?.value ?: "Sin registro",
                    detail = snapshot.latestGlucose?.status ?: snapshot.todayLabel,
                    color = TealPrimary
                )
                HealthSignal(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.MonitorWeight,
                    label = "Peso",
                    value = snapshot.latestWeight?.value ?: "Pendiente",
                    detail = snapshot.latestWeight?.status ?: "Último dato",
                    color = BlueSecondary
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                HealthSignal(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.Analytics,
                    label = "IMC",
                    value = snapshot.bmi?.let { "%.1f".format(it) } ?: "N/D",
                    detail = GlukoRepository.bmiStatus(snapshot.bmi),
                    color = RiskOrange
                )
                HealthSignal(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.Today,
                    label = "Hoy",
                    value = "${snapshot.recordsToday.size}",
                    detail = "registros del día",
                    color = RiskGreen
                )
            }
        }
    }
}

@Composable
private fun HealthSignal(
    modifier: Modifier,
    icon: ImageVector,
    label: String,
    value: String,
    detail: String,
    color: Color
) {
    Surface(
        modifier = modifier.heightIn(min = 82.dp),
        shape = RoundedCornerShape(16.dp),
        color = color.copy(alpha = 0.09f)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = color, modifier = Modifier.size(16.dp))
                Text(label, fontSize = 11.sp, color = TextSecondary)
            }
            Text(value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary, lineHeight = 18.sp)
            Text(detail, fontSize = 11.sp, color = TextSecondary, lineHeight = 15.sp)
        }
    }
}

@Composable
private fun LoadingDiet(label: String, modifier: Modifier = Modifier) {
    val pulse = rememberInfiniteTransition(label = "dietLoadingPulse")
    val pulseScale by pulse.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(animation = tween(850), repeatMode = RepeatMode.Reverse),
        label = "pulseScale"
    )
    Column(
        modifier = modifier.background(AppBackground).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(94.dp)
                .scale(pulseScale)
                .clip(CircleShape)
                .background(MintBackground),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = TealPrimary)
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(label, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextPrimary, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(8.dp))
        Text("Groq está revisando tus registros de GLUKO.", fontSize = 14.sp, color = TextSecondary, textAlign = TextAlign.Center)
    }
}

@Composable
private fun DaySelectorBar(
    days: List<DietPlan>,
    selectedIndex: Int,
    enabled: Boolean,
    onSelected: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        days.forEachIndexed { index, day ->
            val selected = index == selectedIndex
            val container = if (selected) TealPrimary else Color.White
            val content = if (selected) Color.White else TextPrimary
            Button(
                onClick = { onSelected(index) },
                enabled = enabled,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = container,
                    contentColor = content,
                    disabledContainerColor = container.copy(alpha = 0.55f),
                    disabledContentColor = content.copy(alpha = 0.75f)
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(day.day, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun DietHero(plan: DietPlan, isLoading: Boolean, loadingLabel: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Box(
            modifier = Modifier
                .background(Brush.linearGradient(listOf(TealPrimary, TealDark)))
                .padding(22.dp)
        ) {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                    Text(
                        if (isLoading) loadingLabel else "Menú semanal con Groq",
                        color = Color.White.copy(alpha = 0.86f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(plan.title, color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold, lineHeight = 29.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Text(plan.summary, color = Color.White.copy(alpha = 0.88f), fontSize = 14.sp, lineHeight = 21.sp)
            }
        }
    }
}

@Composable
private fun DietActions(
    isLoading: Boolean,
    onSave: () -> Unit,
    onRegenerateDay: () -> Unit,
    onRegenerateWeek: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onSave,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                enabled = !isLoading
            ) {
                Icon(Icons.Outlined.BookmarkAdd, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Guardar día", fontWeight = FontWeight.SemiBold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onRegenerateDay,
                    modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    enabled = !isLoading,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TealPrimary)
                ) {
                    Icon(Icons.Outlined.Today, null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Solo día", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onRegenerateWeek,
                    modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    enabled = !isLoading,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TealPrimary)
                ) {
                    Icon(Icons.Outlined.CalendarMonth, null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Semana", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun MetricCard(modifier: Modifier, label: String, value: String, icon: ImageVector, color: Color) {
    Card(
        modifier = modifier.heightIn(min = 96.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, null, tint = color, modifier = Modifier.size(22.dp))
            Text(label, fontSize = 11.sp, color = TextSecondary)
            Text(value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary, lineHeight = 19.sp)
        }
    }
}

@Composable
private fun MealCard(meal: DietMeal) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MintBackground),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Restaurant, null, tint = TealPrimary, modifier = Modifier.size(20.dp))
                    }
                    Column {
                        Text(meal.name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text(meal.time, fontSize = 12.sp, color = TextSecondary)
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            meal.items.forEach { item ->
                MealItemRow(item = item)
            }
            if (meal.reason.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(meal.reason, fontSize = 12.sp, color = TextSecondary, lineHeight = 18.sp)
            }
        }
    }
}

@Composable
private fun MealItemRow(item: DietItem) {
    val portion = listOf(item.portion, item.unit).filter { it.isNotBlank() }.joinToString(" ")
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(TealPrimary))
        Text(item.food, fontSize = 13.sp, color = TextPrimary, lineHeight = 18.sp, modifier = Modifier.weight(1f))
        if (portion.isNotBlank()) {
            Box(
                modifier = Modifier
                    .background(MintBackground, RoundedCornerShape(20.dp))
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(portion, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TealDark)
            }
        }
    }
}

private fun DietPlan.toRecordDetail(): String =
    meals.joinToString(" | ") { meal ->
        val foods = meal.items.joinToString(", ") { item ->
            listOf(item.food, item.portion, item.unit)
                .filter { it.isNotBlank() }
                .joinToString(" ")
        }
        "${meal.name}: $foods"
    }.ifBlank { summary }

@Composable
private fun DietListCard(title: String, icon: ImageVector, color: Color, items: List<String>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = color, modifier = Modifier.size(19.dp))
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            }
            items.forEach { item ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                    Box(modifier = Modifier.size(7.dp).padding(top = 6.dp).clip(CircleShape).background(color))
                    Text(item, fontSize = 13.sp, color = TextSecondary, lineHeight = 19.sp, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
