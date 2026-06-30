package com.citrus.gluko.ui.screens.foot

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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import com.citrus.gluko.ai.GroqClient
import com.citrus.gluko.data.GlukoRepository
import com.citrus.gluko.ml.FootWoundDetector
import com.citrus.gluko.ml.FootWoundGuide
import com.citrus.gluko.navigation.Screen
import com.citrus.gluko.ui.theme.RiskGreen
import com.citrus.gluko.ui.theme.RiskOrange
import com.citrus.gluko.ui.theme.TealPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.coroutines.resume

@Composable
fun FootCameraScreen(navController: NavController) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    val detector = remember { FootWoundDetector(context.applicationContext) }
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
            WoundGuideOverlay()
            CameraTopBar(
                onClose = { navController.popBackStack() }
            )
            CameraBottomPanel(
                isAnalyzing = isAnalyzing,
                errorMessage = errorMessage,
                onCapture = {
                    errorMessage = null
                    val previewBitmap = previewView.bitmap
                    if (previewBitmap == null || previewBitmap.width <= 0 || previewBitmap.height <= 0) {
                        errorMessage = "La cámara aún no está lista. Espera un segundo y vuelve a intentar."
                        return@CameraBottomPanel
                    }
                    val frame = previewBitmap.copy(Bitmap.Config.ARGB_8888, false)
                    isAnalyzing = true
                    coroutineScope.launchAnalyze(
                        context = context,
                        detector = detector,
                        frame = frame,
                        onFinished = { route ->
                            isAnalyzing = false
                            navController.navigate(route) {
                                popUpTo(Screen.FootReviewIntro.route) { inclusive = true }
                            }
                        },
                        onError = { message ->
                            isAnalyzing = false
                            errorMessage = message
                        }
                    )
                }
            )
        } else {
            PermissionContent(
                onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onBack = { navController.popBackStack() }
            )
        }

        if (isAnalyzing) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)),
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
                        Text("Analizando herida", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "GLUKO analiza el recuadro con tu modelo y Groq Vision confirma el resultado.",
                            fontSize = 13.sp,
                            color = Color(0xFF64748B),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraTopBar(onClose: () -> Unit) {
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
                Text("Detección de herida", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text("1 foto · enfoca solo el área lesionada", color = Color.White.copy(alpha = 0.78f), fontSize = 12.sp)
            }
            Spacer(modifier = Modifier.size(48.dp))
        }
    }
}

@Composable
private fun WoundGuideOverlay() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(FootWoundGuide.WIDTH_FRACTION)
                .aspectRatio(FootWoundGuide.ASPECT_RATIO),
            shape = RoundedCornerShape(22.dp),
            color = Color.White.copy(alpha = 0.06f),
            border = BorderStroke(2.dp, Color.White.copy(alpha = 0.86f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Outlined.CenterFocusStrong, null, tint = Color.White.copy(alpha = 0.78f), modifier = Modifier.size(34.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Centra la herida aquí", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text("Llena el recuadro sin sombras", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun BoxScope.CameraBottomPanel(isAnalyzing: Boolean, errorMessage: String?, onCapture: () -> Unit) {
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
            StatusChip(Icons.Outlined.Bolt, "Buena luz", RiskGreen)
            StatusChip(Icons.Outlined.HealthAndSafety, "Herida centrada", Color.White)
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

        Box(
            modifier = Modifier.size(82.dp),
            contentAlignment = Alignment.Center
        ) {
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
private fun PermissionContent(onRequestPermission: () -> Unit, onBack: () -> Unit) {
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
            modifier = Modifier.size(86.dp).clip(CircleShape).background(TealPrimary.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.CameraAlt, null, tint = TealPrimary, modifier = Modifier.size(44.dp))
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text("Permite usar la cámara", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "GLUKO necesita una sola foto clara para analizar la herida con el modelo local y Groq Vision.",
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

@Composable
private fun StatusChip(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, iconColor: Color) {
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

private fun kotlinx.coroutines.CoroutineScope.launchAnalyze(
    context: Context,
    detector: FootWoundDetector,
    frame: Bitmap,
    onFinished: (String) -> Unit,
    onError: (String) -> Unit
) {
    launch {
        runCatching {
            val focused = withContext(Dispatchers.Default) {
                detector.cropGuideBitmap(frame, frame.width, frame.height)
            }
            val localResult = withContext(Dispatchers.Default) {
                detector.analyzeFocused(focused)
            }
            val result = runCatching {
                val imageDataUrl = withContext(Dispatchers.Default) {
                    focused.toJpegDataUrl()
                }
                val vision = GroqClient.identifyFootWoundFromImage(
                    context = context,
                    imageDataUrl = imageDataUrl,
                    localResult = localResult
                )
                detector.resultFromLabel(
                    label = vision.label,
                    confidence = vision.confidence.toFloat().takeIf { it > 0f } ?: localResult.confidence,
                    displayNameOverride = vision.displayName,
                    riskLevelOverride = vision.riskLevel,
                    summaryOverride = vision.summary,
                    adviceOverride = vision.advice
                )
            }.getOrElse {
                localResult
            }
            GlukoRepository.saveFootDetection(context, result)
            Screen.FootResult.createRoute(result.riskLevel)
        }.onSuccess(onFinished).onFailure {
            onError("No se pudo analizar la imagen. Revisa luz, enfoque y que la herida quede dentro del recuadro.")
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
