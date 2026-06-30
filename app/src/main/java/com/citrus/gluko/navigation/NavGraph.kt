package com.citrus.gluko.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.citrus.gluko.ui.screens.*
import com.citrus.gluko.ui.screens.auth.*
import com.citrus.gluko.ui.screens.foot.*
import com.citrus.gluko.ui.screens.records.*

@Composable
fun NavGraph(navController: NavHostController, modifier: Modifier = Modifier) {
    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route,
        modifier = modifier
    ) {
        composable(Screen.Splash.route) {
            SplashScreen(navController = navController)
        }
        composable(
            route = Screen.Auth.route,
            arguments = listOf(navArgument("mode") { type = NavType.StringType })
        ) { backStackEntry ->
            AuthScreen(
                navController = navController,
                mode = backStackEntry.arguments?.getString("mode") ?: "login"
            )
        }
        composable(Screen.PatientSetup.route) {
            PatientSetupScreen(navController = navController)
        }

        // ── Main tabs ──────────────────────────────────────────────
        composable(Screen.Home.route) {
            HomeScreen(navController = navController)
        }
        composable(Screen.Records.route) {
            RecordsScreen(navController = navController)
        }
        composable(Screen.Assistant.route) {
            AssistantScreen(navController = navController)
        }
        composable(Screen.Profile.route) {
            ProfileScreen(navController = navController)
        }

        // ── Foot review flow ──────────────────────────────────────
        composable(Screen.FootReviewIntro.route) {
            FootReviewIntroScreen(navController = navController)
        }
        composable(Screen.FootCamera.route) {
            FootCameraScreen(navController = navController)
        }
        composable(Screen.PhotoConfirmation.route) {
            PhotoConfirmationScreen(navController = navController)
        }
        composable(Screen.FootSymptoms.route) {
            FootSymptomsScreen(navController = navController)
        }
        composable(Screen.FootAnalyzing.route) {
            FootAnalyzingScreen(navController = navController)
        }
        composable(
            route = Screen.FootResult.route,
            arguments = listOf(navArgument("riskLevel") { type = NavType.StringType })
        ) { backStackEntry ->
            val riskLevel = backStackEntry.arguments?.getString("riskLevel") ?: "low"
            FootResultScreen(navController = navController, riskLevel = riskLevel)
        }
        composable(Screen.FootReport.route) {
            FootReportScreen(navController = navController)
        }
        composable(Screen.FootHistoryDetail.route) {
            FootHistoryDetailScreen(navController = navController)
        }

        // ── Health records ────────────────────────────────────────
        composable(Screen.GlucoseRegister.route) {
            GlucoseRegisterScreen(navController = navController)
        }
        composable(Screen.GlucoseDetail.route) {
            GlucoseDetailScreen(navController = navController)
        }
        composable(Screen.PressureRegister.route) {
            PressureRegisterScreen(navController = navController)
        }
        composable(Screen.PressureDetail.route) {
            PressureDetailScreen(navController = navController)
        }
        composable(Screen.WeightRegister.route) {
            WeightRegisterScreen(navController = navController)
        }
        composable(Screen.WeightDetail.route) {
            WeightDetailScreen(navController = navController)
        }
        composable(Screen.FoodDetector.route) {
            FoodDetectorScreen(navController = navController)
        }
        composable(Screen.FoodCamera.route) {
            FoodCameraScreen(navController = navController)
        }
        composable(Screen.FoodResult.route) {
            FoodResultScreen(navController = navController)
        }
        composable(Screen.DietPlan.route) {
            DietPlanScreen(navController = navController)
        }
        composable(Screen.Medications.route) {
            MedicationsScreen(navController = navController)
        }
        composable(Screen.SymptomsRegister.route) {
            SymptomsRegisterScreen(navController = navController)
        }

        // ── History & settings ────────────────────────────────────
        composable(Screen.History.route) {
            HistoryScreen(navController = navController)
        }
        composable(Screen.Notifications.route) {
            NotificationsScreen(navController = navController)
        }
        composable(Screen.PrivacySettings.route) {
            PrivacySettingsScreen(navController = navController)
        }
    }
}
