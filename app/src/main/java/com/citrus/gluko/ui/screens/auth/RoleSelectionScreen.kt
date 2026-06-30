package com.citrus.gluko.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.citrus.gluko.navigation.Screen
import com.citrus.gluko.ui.theme.*

private data class RoleItem(val icon: ImageVector, val title: String, val desc: String, val color: Color)

@Composable
fun RoleSelectionScreen(navController: NavController) {
    var selectedRole by remember { mutableStateOf(-1) }

    val roles = listOf(
        RoleItem(Icons.Outlined.Person, "Soy paciente", "Registro mis datos y reviso mis pies.", TealPrimary),
        RoleItem(Icons.Outlined.FamilyRestroom, "Soy familiar/cuidador", "Ayudo a un familiar con su seguimiento.", Color(0xFF8B5CF6)),
        RoleItem(Icons.Outlined.MedicalServices, "Soy médico o personal de salud", "Reviso pacientes, alertas e historial clínico.", BlueSecondary),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(60.dp))

        Text(
            "¿Quién eres?",
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "Selecciona tu perfil para personalizar tu experiencia en GLUKO",
            fontSize = 15.sp,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            lineHeight = 22.sp
        )

        Spacer(modifier = Modifier.height(36.dp))

        roles.forEachIndexed { index, (icon, title, desc, color) ->
            val isSelected = selectedRole == index
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (isSelected) color.copy(alpha = 0.06f) else Color(0xFFF8FBFD))
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) color else Color(0xFFE5E7EB),
                        shape = RoundedCornerShape(18.dp)
                    )
                    .clickable { selectedRole = index }
                    .padding(20.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(color.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, null, tint = color, modifier = Modifier.size(30.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(desc, fontSize = 13.sp, color = TextSecondary, lineHeight = 18.sp)
                    }
                    if (isSelected) {
                        Icon(
                            Icons.Outlined.CheckCircle, null,
                            tint = color,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = {
                when (selectedRole) {
                    2 -> navController.navigate(Screen.Auth.createRoute("login_doctor"))
                    else -> navController.navigate(Screen.Auth.createRoute("register"))
                }
            },
            enabled = selectedRole >= 0,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
        ) {
            Text("Continuar", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }

        Spacer(modifier = Modifier.height(12.dp))

        TextButton(onClick = { navController.navigate(Screen.Auth.createRoute("login")) }) {
            Text("¿Ya tienes cuenta? Iniciar sesión", fontSize = 14.sp, color = TealPrimary)
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}
