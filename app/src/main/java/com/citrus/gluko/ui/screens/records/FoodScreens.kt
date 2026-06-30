package com.citrus.gluko.ui.screens.records

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import com.citrus.gluko.ai.GroqClient
import com.citrus.gluko.data.FoodDetectionResult
import com.citrus.gluko.data.GlukoRepository
import com.citrus.gluko.data.nowLabel
import com.citrus.gluko.ml.FoodClassifier
import com.citrus.gluko.ml.FoodGuide
import com.citrus.gluko.navigation.Screen
import com.citrus.gluko.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.roundToInt

private data class FoodOption(
    val icon: ImageVector,
    val title: String,
    val desc: String,
    val color: Color,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodDetectorScreen(navController: NavController) {
    val context = LocalContext.current
    val latest = remember { GlukoRepository.getLatestFoodDetection(context) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Registrar alimento", fontWeight = FontWeight.SemiBold, color = TextPrimary) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, tint = TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color.White
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(26.dp))

            Box(
                modifier = Modifier
                    .size(148.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFFF3E0)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Restaurant, null, tint = Color(0xFFF97316), modifier = Modifier.size(72.dp))
            }

            Spacer(modifier = Modifier.height(24.dp))
            Text("Detecta tu alimento", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                "Centra el plato dentro del recuadro. GLUKO usará el modelo local y Groq estimará valores nutricionales para tu porción.",
                fontSize = 15.sp,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                lineHeight = 22.sp
            )

            Spacer(modifier = Modifier.height(28.dp))

            val options = listOf(
                FoodOption(
                    Icons.Outlined.CameraAlt,
                    "Tomar foto",
                    "Detectar alimento con food_model.tflite",
                    TealPrimary
                ) { navController.navigate(Screen.FoodCamera.route) },
                FoodOption(
                    Icons.AutoMirrored.Outlined.MenuBook,
                    "Menú semanal",
                    "Crear dieta personalizada con tus registros",
                    BlueSecondary
                ) { navController.navigate(Screen.DietPlan.route) }
            )

            options.forEach { option ->
                FoodOptionCard(option)
                Spacer(modifier = Modifier.height(12.dp))
            }

            latest?.let { result ->
                Spacer(modifier = Modifier.height(4.dp))
                LatestFoodCard(result = result, onOpen = { navController.navigate(Screen.FoodResult.route) })
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

@Composable
private fun FoodOptionCard(option: FoodOption) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = AppBackground),
        elevation = CardDefaults.cardElevation(0.dp),
        onClick = option.onClick
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(option.color.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(option.icon, null, tint = option.color, modifier = Modifier.size(26.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(option.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                Text(option.desc, fontSize = 13.sp, color = TextSecondary, lineHeight = 18.sp)
            }
            Icon(Icons.Outlined.ChevronRight, null, tint = TextSecondary, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun LatestFoodCard(result: FoodDetectionResult, onOpen: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp),
        onClick = onOpen
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MintBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.CheckCircle, null, tint = TealPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Última detección", fontSize = 12.sp, color = TextSecondary)
                Text(result.displayName, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text("${(result.confidence * 100).toInt()}% confianza", fontSize = 12.sp, color = TextSecondary)
            }
            Icon(Icons.Outlined.ChevronRight, null, tint = TextSecondary)
        }
    }
}

@Composable
fun FoodCameraScreen(navController: NavController) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    val classifier = remember { FoodClassifier(context.applicationContext) }
    var hasCameraPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var isAnalyzing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(hasCameraPermission) {
        if (hasCameraPermission) {
            val provider = context.awaitCameraProvider()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }

            provider.unbindAll()
            provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview)
            cameraProvider = provider
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            cameraProvider?.unbindAll()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        if (hasCameraPermission) {
            AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
            FoodGuideOverlay()
            FoodCameraTopBar(onClose = { navController.popBackStack() })
            FoodCameraBottomPanel(
                isAnalyzing = isAnalyzing,
                errorMessage = errorMessage,
                onCapture = {
                    errorMessage = null
                    val previewBitmap = previewView.bitmap
                    if (previewBitmap == null || previewBitmap.width <= 0 || previewBitmap.height <= 0) {
                        errorMessage = "La cámara aún no está lista. Espera un segundo y vuelve a intentar."
                        return@FoodCameraBottomPanel
                    }
                    val frame = previewBitmap.copy(Bitmap.Config.ARGB_8888, false)
                    isAnalyzing = true
                    coroutineScope.launchFoodAnalyze(
                        context = context,
                        classifier = classifier,
                        frame = frame,
                        onFinished = {
                            isAnalyzing = false
                            navController.navigate(Screen.FoodResult.route)
                        },
                        onError = { message ->
                            isAnalyzing = false
                            errorMessage = message
                        }
                    )
                }
            )
        } else {
            FoodPermissionContent(
                onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onBack = { navController.popBackStack() }
            )
        }

        if (isAnalyzing) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.58f)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = TealPrimary)
                        Text("Analizando alimento", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "GLUKO analiza el recuadro y Groq Vision confirma el alimento.",
                            fontSize = 13.sp,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FoodCameraTopBar(onClose: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(Icons.Outlined.Close, "Cancelar", tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Detección de alimento", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text("Centra el alimento dentro del recuadro", color = Color.White.copy(alpha = 0.78f), fontSize = 12.sp)
            }
            Spacer(modifier = Modifier.size(48.dp))
        }
    }
}

@Composable
private fun FoodGuideOverlay() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(FoodGuide.WIDTH_FRACTION)
                .aspectRatio(FoodGuide.ASPECT_RATIO),
            shape = RoundedCornerShape(24.dp),
            color = Color.White.copy(alpha = 0.06f),
            border = BorderStroke(2.dp, Color.White.copy(alpha = 0.88f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Outlined.CenterFocusStrong, null, tint = Color.White.copy(alpha = 0.82f), modifier = Modifier.size(36.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Alimento aquí", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text("Evita manos, sombras y mesa extra", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun BoxScope.FoodCameraBottomPanel(
    isAnalyzing: Boolean,
    errorMessage: String?,
    onCapture: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .align(Alignment.BottomCenter)
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FoodStatusChip(Icons.Outlined.Bolt, "Buena luz", RiskGreen)
            FoodStatusChip(Icons.Outlined.CenterFocusStrong, "Recuadro lleno", Color.White)
        }

        errorMessage?.let {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(RiskOrange.copy(alpha = 0.18f))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.ErrorOutline, null, tint = RiskOrange, modifier = Modifier.size(18.dp))
                Text(it, color = Color.White, fontSize = 12.sp, lineHeight = 16.sp)
            }
        }

        Box(modifier = Modifier.size(82.dp), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(82.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.24f))
            )
            FloatingActionButton(
                onClick = { if (!isAnalyzing) onCapture() },
                modifier = Modifier.size(68.dp),
                containerColor = Color.White,
                contentColor = TealPrimary,
                shape = CircleShape
            ) {
                Icon(
                    if (isAnalyzing) Icons.Outlined.HourglassEmpty else Icons.Outlined.CameraAlt,
                    null,
                    modifier = Modifier.size(31.dp)
                )
            }
        }
    }
}

@Composable
private fun FoodStatusChip(icon: ImageVector, label: String, iconColor: Color) {
    Row(
        modifier = Modifier
            .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
            .padding(horizontal = 12.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = iconColor, modifier = Modifier.size(16.dp))
        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun FoodPermissionContent(onRequestPermission: () -> Unit, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF071414))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(86.dp)
                .clip(CircleShape)
                .background(TealPrimary.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.CameraAlt, null, tint = TealPrimary, modifier = Modifier.size(44.dp))
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text("Permite usar la cámara", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "GLUKO necesita una foto clara para detectar el alimento dentro del recuadro.",
            color = Color.White.copy(alpha = 0.74f),
            textAlign = TextAlign.Center,
            lineHeight = 20.sp
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onRequestPermission,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
        ) {
            Icon(Icons.Outlined.CameraAlt, null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Activar cámara", fontWeight = FontWeight.SemiBold)
        }
        TextButton(onClick = onBack) {
            Text("Volver", color = Color.White.copy(alpha = 0.82f))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodResultScreen(navController: NavController) {
    val context = LocalContext.current
    val latest = remember { GlukoRepository.getLatestFoodDetection(context) }
    val result = latest ?: fallbackFoodResult()
    var amount by remember { mutableStateOf("100") }
    var unit by remember { mutableStateOf(result.defaultUnit.normalizeFoodUnit()) }
    val amountValue = amount.replace(',', '.').toDoubleOrNull() ?: 0.0
    val totalCalories = amountValue * result.caloriesPer100 / 100.0
    val totalCarbs = amountValue * result.carbsPer100 / 100.0
    val totalProtein = amountValue * result.proteinPer100 / 100.0
    val totalFat = amountValue * result.fatPer100 / 100.0

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Alimento detectado", fontWeight = FontWeight.SemiBold, color = TextPrimary) },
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

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .background(Color(0xFFFFF3E0)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Restaurant, null, tint = Color(0xFFF97316), modifier = Modifier.size(70.dp))
                    }
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(result.displayName, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextPrimary, lineHeight = 25.sp)
                                Text(result.timestamp, fontSize = 12.sp, color = TextSecondary)
                            }
                            Box(
                                modifier = Modifier
                                    .background(RiskGreenBg, RoundedCornerShape(20.dp))
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text("${(result.confidence * 100).toInt()}%", fontSize = 12.sp, color = RiskGreen, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(result.description, fontSize = 13.sp, color = TextSecondary, lineHeight = 19.sp)

                        Spacer(modifier = Modifier.height(16.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NutritionMetric(Modifier.weight(1f), "Kcal", result.caloriesPer100.formatAmount(), "/100 $unit")
                            NutritionMetric(Modifier.weight(1f), "Carbs", "${result.carbsPer100.formatAmount()} g", "/100 $unit")
                            NutritionMetric(Modifier.weight(1f), "Prot.", "${result.proteinPer100.formatAmount()} g", "/100 $unit")
                        }

                        Spacer(modifier = Modifier.height(18.dp))
                        Text("Porción total", fontSize = 13.sp, color = TextSecondary)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = amount,
                                onValueChange = { value -> amount = value.filter { it.isDigit() || it == '.' || it == ',' }.take(6) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = TealPrimary,
                                    unfocusedBorderColor = Color(0xFFE5E7EB)
                                ),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true
                            )
                            UnitButton("g", selected = unit == "g") { unit = "g" }
                            UnitButton("ml", selected = unit == "ml") { unit = "ml" }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Calculate, null, tint = TealPrimary, modifier = Modifier.size(20.dp))
                        Text("Cálculo para tu porción", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TotalMetric(Modifier.weight(1f), "Calorias", "${totalCalories.roundToInt()}", "kcal")
                        TotalMetric(Modifier.weight(1f), "Carbs", totalCarbs.formatAmount(), "g")
                        TotalMetric(Modifier.weight(1f), "Grasa", totalFat.formatAmount(), "g")
                    }
                    Text("Proteína estimada: ${totalProtein.formatAmount()} g", fontSize = 12.sp, color = TextSecondary)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1)),
                elevation = CardDefaults.cardElevation(0.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Outlined.Info, null, tint = RiskYellow, modifier = Modifier.size(20.dp))
                    Text(result.recommendation, fontSize = 13.sp, color = Color(0xFF7B6000), lineHeight = 19.sp)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = {
                    GlukoRepository.saveFoodRecord(
                        context = context,
                        foodName = result.displayName,
                        portion = amount,
                        kcal = totalCalories.roundToInt().toString(),
                        recommendation = result.recommendation,
                        unit = unit
                    )
                    navController.popBackStack(Screen.FoodDetector.route, inclusive = false)
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
            ) {
                Icon(Icons.Outlined.Check, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Guardar alimento", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = { navController.navigate(Screen.FoodCamera.route) },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TealPrimary)
            ) {
                Icon(Icons.Outlined.CameraAlt, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Tomar otra foto", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(36.dp))
        }
    }
}

@Composable
private fun NutritionMetric(modifier: Modifier, label: String, value: String, unit: String) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = AppBackground),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, fontSize = 10.sp, color = TextSecondary)
            Text(value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary, textAlign = TextAlign.Center)
            Text(unit, fontSize = 9.sp, color = TextSecondary, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun TotalMetric(modifier: Modifier, label: String, value: String, unit: String) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MintBackground)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, fontSize = 11.sp, color = TextSecondary)
        Text(value, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = TealDark)
        Text(unit, fontSize = 10.sp, color = TextSecondary)
    }
}

@Composable
private fun UnitButton(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = if (selected) {
        ButtonDefaults.buttonColors(containerColor = TealPrimary, contentColor = Color.White)
    } else {
        ButtonDefaults.buttonColors(containerColor = Color(0xFFEFF6F5), contentColor = TealDark)
    }
    Button(
        onClick = onClick,
        modifier = Modifier.height(54.dp).width(58.dp),
        shape = RoundedCornerShape(12.dp),
        colors = colors,
        contentPadding = PaddingValues(0.dp)
    ) {
        Text(label, fontWeight = FontWeight.Bold)
    }
}

private fun kotlinx.coroutines.CoroutineScope.launchFoodAnalyze(
    context: Context,
    classifier: FoodClassifier,
    frame: Bitmap,
    onFinished: () -> Unit,
    onError: (String) -> Unit
) {
    launch {
        runCatching {
            val focused = withContext(Dispatchers.Default) {
                classifier.cropGuideBitmap(frame, frame.width, frame.height)
            }
            val classification = withContext(Dispatchers.Default) {
                classifier.classifyFocused(focused)
            }
            val visionInsight = runCatching {
                val imageDataUrl = withContext(Dispatchers.Default) {
                    focused.toJpegDataUrl()
                }
                GroqClient.identifyFoodFromImage(
                    context = context,
                    imageDataUrl = imageDataUrl,
                    localCandidates = classification.candidates
                )
            }.getOrElse {
                val insight = GroqClient.describeFood(context, classification.displayName, classification.confidence)
                com.citrus.gluko.ai.FoodVisionInsight(
                    foodName = classification.displayName,
                    confidence = classification.confidence.toDouble(),
                    description = insight.description,
                    caloriesPer100 = insight.caloriesPer100,
                    carbsPer100 = insight.carbsPer100,
                    proteinPer100 = insight.proteinPer100,
                    fatPer100 = insight.fatPer100,
                    recommendation = insight.recommendation,
                    defaultUnit = insight.defaultUnit
                )
            }
            GlukoRepository.saveFoodDetection(
                context = context,
                result = FoodDetectionResult(
                    label = classification.label,
                    displayName = visionInsight.foodName,
                    confidence = visionInsight.confidence.toFloat().takeIf { it > 0f } ?: classification.confidence,
                    description = visionInsight.description,
                    caloriesPer100 = visionInsight.caloriesPer100,
                    carbsPer100 = visionInsight.carbsPer100,
                    proteinPer100 = visionInsight.proteinPer100,
                    fatPer100 = visionInsight.fatPer100,
                    recommendation = visionInsight.recommendation,
                    defaultUnit = visionInsight.defaultUnit,
                    timestamp = nowLabel()
                )
            )
        }.onSuccess {
            onFinished()
        }.onFailure {
            onError("No se pudo analizar el alimento. Revisa luz, enfoque y que el plato quede dentro del recuadro.")
        }
    }
}

private fun Bitmap.toJpegDataUrl(): String {
    val output = ByteArrayOutputStream()
    compress(Bitmap.CompressFormat.JPEG, 88, output)
    val base64 = Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
    return "data:image/jpeg;base64,$base64"
}

private suspend fun Context.awaitCameraProvider(): ProcessCameraProvider =
    suspendCancellableCoroutine { continuation ->
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener(
            {
                continuation.resume(future.get())
            },
            ContextCompat.getMainExecutor(this)
        )
    }

private fun fallbackFoodResult(): FoodDetectionResult {
    val insight = GroqClient.fallbackFoodInsight("Alimento detectado")
    return FoodDetectionResult(
        label = "fallback",
        displayName = "Alimento detectado",
        confidence = 0f,
        description = insight.description,
        caloriesPer100 = insight.caloriesPer100,
        carbsPer100 = insight.carbsPer100,
        proteinPer100 = insight.proteinPer100,
        fatPer100 = insight.fatPer100,
        recommendation = insight.recommendation,
        defaultUnit = insight.defaultUnit,
        timestamp = nowLabel()
    )
}

private fun Double.formatAmount(): String =
    if (this % 1.0 == 0.0) roundToInt().toString() else String.format(Locale.US, "%.1f", this)

private fun String.normalizeFoodUnit(): String =
    if (trim().lowercase().startsWith("ml")) "ml" else "g"
