package com.citrus.gluko.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.citrus.gluko.ai.ChatTurn
import com.citrus.gluko.ai.GroqClient
import com.citrus.gluko.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class ChatMessage(
    val text: String,
    val isUser: Boolean,
    val time: String
)

@Composable
fun AssistantScreen(navController: NavController) {
    val context = LocalContext.current
    var inputText by remember { mutableStateOf("") }
    var isTyping by remember { mutableStateOf(false) }
    val messages = remember {
        mutableStateListOf(
            ChatMessage(
                "Hola, puedo orientarte sobre tus registros, cuidado de pies, alimentación y señales de alerta. No sustituyo una consulta médica.",
                isUser = false,
                time = "9:00 AM"
            )
        )
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val quickAccess = listOf(
        "Glucosa alta" to Icons.Outlined.WaterDrop,
        "Dolor en el pie" to Icons.Outlined.Accessibility,
        "Tengo una herida" to Icons.Outlined.MedicalServices,
        "Qué puedo comer" to Icons.Outlined.Restaurant,
        "Presión alta" to Icons.Outlined.Favorite,
        "Cuándo ir al médico" to Icons.Outlined.LocalHospital,
    )

    val autoReplies = mapOf(
        "Glucosa alta" to "Si tu glucosa está alta, mantente hidratado, evita alimentos azucarados y registra el valor ahora. Si supera 300 mg/dL o tienes síntomas severos, busca atención médica.",
        "Dolor en el pie" to "El dolor en el pie puede ser una señal importante. Te recomiendo realizar una revisión de pies y compartir el resultado con tu médico.",
        "Tengo una herida" to "Una herida en el pie en personas con diabetes requiere atención inmediata. Limpia la zona con agua y jabón, cúbrela y acude a tu médico o clínica lo antes posible.",
        "Qué puedo comer" to "Para la diabetes, prioriza verduras, legumbres, proteínas magras y carbohidratos complejos en porciones moderadas. Evita bebidas azucaradas y ultraprocesados.",
        "Presión alta" to "Si tu presión está elevada, reposa unos minutos, evita el esfuerzo y regístrala nuevamente. Si persiste alta o tienes dolor de cabeza intenso, consulta a tu médico.",
        "Cuándo ir al médico" to "Debes ir al médico si tienes: glucosa mayor a 300, herida abierta en el pie, fiebre, presión mayor a 180/110, visión borrosa súbita o dolor en el pecho.",
    )

    fun sendToAssistant(text: String) {
        if (text.isBlank() || isTyping) return
        messages.add(ChatMessage(text, isUser = true, time = "Ahora"))
        scope.launch {
            listState.animateScrollToItem(messages.lastIndex)
            isTyping = true
            val history = messages.dropLast(1).map {
                ChatTurn(role = if (it.isUser) "user" else "assistant", content = it.text)
            }
            val reply = runCatching {
                GroqClient.askAssistant(context, text, history)
            }.getOrElse {
                autoReplies[text] ?: GroqClient.fallbackAssistantReply(text)
            }
            isTyping = false
            messages.add(ChatMessage(reply, isUser = false, time = "Ahora"))
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(AppBackground)) {
        // Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF065F5F), TealDark, TealPrimary))
                )
                .statusBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.SmartToy, null, tint = Color.White, modifier = Modifier.size(28.dp))
                }
                Column {
                    Text(
                        "Asistente GLUKO",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Siempre disponible para ayudarte",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 13.sp
                    )
                }
            }
        }

        // Quick access chips
        Column(modifier = Modifier.background(Color.White).padding(vertical = 12.dp)) {
            Text(
                "Accesos rápidos:",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(quickAccess) { (label, icon) ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(MintBackground)
                            .clickable { sendToAssistant(label) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(icon, null, tint = TealPrimary, modifier = Modifier.size(16.dp))
                        Text(label, fontSize = 13.sp, color = TealDark, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        HorizontalDivider(color = Color(0xFFE5E7EB))

        // Chat messages
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            items(messages) { msg ->
                ChatBubble(msg)
            }
            if (isTyping) {
                item { TypingIndicator() }
            }
        }

        // Input
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shadowElevation = 8.dp,
            color = Color.White
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Escribe tu consulta...", fontSize = 14.sp, color = TextSecondary) },
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TealPrimary,
                        unfocusedBorderColor = Color(0xFFE5E7EB),
                        focusedContainerColor = Color(0xFFF7FAFC),
                        unfocusedContainerColor = Color(0xFFF7FAFC)
                    ),
                    singleLine = true
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (inputText.isNotBlank())
                                Brush.linearGradient(listOf(TealPrimary, TealDark))
                            else
                                Brush.linearGradient(listOf(Color(0xFFE5E7EB), Color(0xFFE5E7EB)))
                        )
                        .clickable(enabled = inputText.isNotBlank()) {
                            val text = inputText.trim()
                            inputText = ""
                            sendToAssistant(text)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.Send, null,
                        tint = if (inputText.isNotBlank()) Color.White else TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

    }
}

@Composable
private fun TypingIndicator() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(MintBackground, Color(0xFFB2EEE6)))),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.SmartToy, null, tint = TealPrimary, modifier = Modifier.size(19.dp))
        }
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .shadow(2.dp, RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 4.dp))
                .background(
                    color = Color.White,
                    shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 4.dp)
                )
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            TypingDots()
        }
    }
}

@Composable
private fun TypingDots() {
    val infiniteTransition = rememberInfiniteTransition(label = "typing")
    val dot1Scale by infiniteTransition.animateFloat(
        initialValue = 0.6f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(400, easing = EaseInOut), RepeatMode.Reverse),
        label = "d1"
    )
    val dot2Scale by infiniteTransition.animateFloat(
        initialValue = 0.6f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(400, delayMillis = 150, easing = EaseInOut), RepeatMode.Reverse),
        label = "d2"
    )
    val dot3Scale by infiniteTransition.animateFloat(
        initialValue = 0.6f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(400, delayMillis = 300, easing = EaseInOut), RepeatMode.Reverse),
        label = "d3"
    )

    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        listOf(dot1Scale, dot2Scale, dot3Scale).forEach { s ->
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .scale(s)
                    .clip(CircleShape)
                    .background(TealPrimary.copy(alpha = 0.6f))
            )
        }
    }
}

@Composable
private fun ChatBubble(msg: ChatMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        if (!msg.isUser) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(MintBackground, Color(0xFFB2EEE6)))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.SmartToy, null, tint = TealPrimary, modifier = Modifier.size(19.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(
            horizontalAlignment = if (msg.isUser) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 272.dp)
        ) {
            Box(
                modifier = Modifier
                    .shadow(
                        elevation = if (msg.isUser) 0.dp else 2.dp,
                        shape = RoundedCornerShape(
                            topStart = 18.dp, topEnd = 18.dp,
                            bottomStart = if (msg.isUser) 18.dp else 4.dp,
                            bottomEnd = if (msg.isUser) 4.dp else 18.dp
                        )
                    )
                    .background(
                        brush = if (msg.isUser)
                            Brush.linearGradient(listOf(TealPrimary, TealDark))
                        else
                            Brush.linearGradient(listOf(Color.White, Color.White)),
                        shape = RoundedCornerShape(
                            topStart = 18.dp, topEnd = 18.dp,
                            bottomStart = if (msg.isUser) 18.dp else 4.dp,
                            bottomEnd = if (msg.isUser) 4.dp else 18.dp
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 11.dp)
            ) {
                Text(
                    msg.text,
                    fontSize = 14.sp,
                    color = if (msg.isUser) Color.White else TextPrimary,
                    lineHeight = 20.sp
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(msg.time, fontSize = 10.sp, color = TextSecondary)
        }

        if (msg.isUser) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(TealPrimary.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Person, null, tint = TealPrimary, modifier = Modifier.size(16.dp))
            }
        }
    }
}
