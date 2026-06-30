package com.citrus.gluko.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.citrus.gluko.data.AuthResult
import com.citrus.gluko.data.GlukoRepository
import com.citrus.gluko.navigation.Screen
import com.citrus.gluko.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(navController: NavController, mode: String) {
    val context = LocalContext.current
    var isLoginMode by remember(mode) { mutableStateOf(mode != "register") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .background(Brush.verticalGradient(listOf(Color(0xFF065F5F), TealPrimary, TealLight))),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                GlukoLogoMark(size = 74)
                Spacer(modifier = Modifier.height(14.dp))
                Text("GLUKO", fontSize = 33.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, letterSpacing = 2.sp)
                Text(
                    if (isLoginMode) "Inicia sesión para cuidar tus registros" else "Crea tu cuenta de salud",
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.86f),
                    textAlign = TextAlign.Center
                )
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(28.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF1F5F9), RoundedCornerShape(12.dp))
                    .padding(4.dp)
            ) {
                listOf("Iniciar sesión" to true, "Crear cuenta" to false).forEach { (label, login) ->
                    Button(
                        onClick = {
                            isLoginMode = login
                            message = null
                        },
                        modifier = Modifier.weight(1f).height(40.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isLoginMode == login) Color.White else Color.Transparent,
                            contentColor = if (isLoginMode == login) TealPrimary else TextSecondary
                        ),
                        elevation = ButtonDefaults.buttonElevation(if (isLoginMode == login) 2.dp else 0.dp)
                    ) {
                        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            GlukoTextField(
                value = email,
                onValueChange = { email = it },
                label = "Correo electrónico",
                leadingIcon = Icons.Outlined.Email,
                keyboardType = KeyboardType.Email
            )

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Contraseña") },
                leadingIcon = { Icon(Icons.Outlined.Lock, null, tint = TextSecondary, modifier = Modifier.size(20.dp)) },
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            null,
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TealPrimary,
                    unfocusedBorderColor = Color(0xFFE5E7EB)
                ),
                singleLine = true
            )

            if (!isLoginMode) {
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text("Confirmar contraseña") },
                    leadingIcon = { Icon(Icons.Outlined.Lock, null, tint = TextSecondary, modifier = Modifier.size(20.dp)) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TealPrimary,
                        unfocusedBorderColor = Color(0xFFE5E7EB)
                    ),
                    singleLine = true
                )
            }

            message?.let {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    it,
                    fontSize = 12.sp,
                    color = if (isError) RiskRed else RiskGreen,
                    textAlign = TextAlign.Center,
                    lineHeight = 17.sp
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Button(
                onClick = {
                    if (isLoading) return@Button
                    isLoading = true
                    message = null
                    scope.launch {
                        val result = if (isLoginMode) {
                            GlukoRepository.login(context, email, password)
                        } else {
                            if (password != confirmPassword) {
                                AuthResult(false, "Las contraseñas no coinciden.")
                            } else {
                                GlukoRepository.registerAccount(context, email, password)
                            }
                        }

                        isLoading = false
                        isError = !result.success
                        message = result.message

                        if (result.success) {
                            val target = if (isLoginMode && GlukoRepository.getUserProfile(context) != null) {
                                Screen.Home.route
                            } else {
                                Screen.PatientSetup.route
                            }
                            navController.navigate(target) {
                                popUpTo(Screen.Splash.route) { inclusive = true }
                            }
                        }
                    }
                },
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Conectando con Firebase", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                } else {
                    Text(if (isLoginMode) "Iniciar sesión" else "Crear cuenta", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                "Tus registros se guardan por usuario, se respaldan localmente y se sincronizan con Firebase.",
                fontSize = 11.sp,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                lineHeight = 16.sp
            )

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun GlukoLogoMark(size: Int, dark: Boolean = false) {
    val bg = if (dark) Color.White else Color.White.copy(alpha = 0.20f)
    val drop = if (dark) TealPrimary else Color.White
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(RoundedCornerShape((size * 0.28f).dp))
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width((size * 0.38f).dp)
                .height((size * 0.52f).dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(drop)
        )
        Box(
            modifier = Modifier
                .size((size * 0.22f).dp)
                .offset(y = (size * 0.12f).dp)
                .clip(CircleShape)
                .background(if (dark) Color.White else TealPrimary)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlukoTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    leadingIcon: ImageVector,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        leadingIcon = { Icon(leadingIcon, null, tint = TextSecondary, modifier = Modifier.size(20.dp)) },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = TealPrimary,
            unfocusedBorderColor = Color(0xFFE5E7EB)
        ),
        singleLine = true
    )
}
