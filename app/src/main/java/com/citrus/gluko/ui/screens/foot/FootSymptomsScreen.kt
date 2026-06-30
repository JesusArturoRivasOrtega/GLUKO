package com.citrus.gluko.ui.screens.foot

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.citrus.gluko.navigation.Screen
import com.citrus.gluko.ui.theme.*

private val questions = listOf(
    "¿Tienes dolor en alguno de tus pies?",
    "¿Sientes ardor u hormigueo?",
    "¿Notas entumecimiento o pérdida de sensibilidad?",
    "¿Hay alguna herida abierta?",
    "¿Hay cambio de color en la piel?",
    "¿Hay inflamación?",
    "¿Hay secreción o mal olor?",
    "¿Has tenido fiebre?",
    "¿Tu glucosa ha estado alta recientemente?",
    "¿Usaste calzado que te lastimó?",
)

private val options = listOf("No", "Sí, leve", "Sí, moderado", "Sí, fuerte")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FootSymptomsScreen(navController: NavController) {
    var currentQuestion by remember { mutableStateOf(0) }
    var selectedAnswer by remember { mutableStateOf(-1) }
    val answers = remember { mutableStateListOf(*Array(questions.size) { -1 }) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Síntomas del pie",
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (currentQuestion > 0) {
                            currentQuestion--
                            selectedAnswer = answers[currentQuestion]
                        } else {
                            navController.popBackStack()
                        }
                    }) {
                        Icon(Icons.Outlined.ArrowBack, "Regresar", tint = TextPrimary)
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
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Progress bar
            LinearProgressIndicator(
                progress = { (currentQuestion + 1).toFloat() / questions.size },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = TealPrimary,
                trackColor = Color(0xFFE5E7EB),
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                "Pregunta ${currentQuestion + 1} de ${questions.size}",
                fontSize = 13.sp,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(32.dp))

            Text(
                questions[currentQuestion],
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                textAlign = TextAlign.Center,
                lineHeight = 30.sp,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(40.dp))

            // Answer options
            options.forEachIndexed { index, option ->
                val isSelected = selectedAnswer == index
                Button(
                    onClick = { selectedAnswer = index },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) TealPrimary else Color(0xFFF1F5F9),
                        contentColor = if (isSelected) Color.White else TextPrimary
                    ),
                    elevation = ButtonDefaults.buttonElevation(0.dp)
                ) {
                    Text(
                        option,
                        fontSize = 15.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = {
                    if (selectedAnswer >= 0) {
                        answers[currentQuestion] = selectedAnswer
                        if (currentQuestion < questions.lastIndex) {
                            currentQuestion++
                            selectedAnswer = answers[currentQuestion]
                        } else {
                            navController.navigate(Screen.FootAnalyzing.route)
                        }
                    }
                },
                enabled = selectedAnswer >= 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
            ) {
                Text(
                    if (currentQuestion < questions.lastIndex) "Siguiente" else "Ver análisis",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(Icons.Outlined.ArrowForward, null, modifier = Modifier.size(18.dp))
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
