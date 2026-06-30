package com.citrus.gluko.navigation

sealed class Screen(val route: String) {
    // Auth flow
    object Splash : Screen("splash")
    object Onboarding1 : Screen("onboarding1")
    object Onboarding2 : Screen("onboarding2")
    object Onboarding3 : Screen("onboarding3")
    object RoleSelection : Screen("role_selection")
    object Auth : Screen("auth/{mode}") {
        fun createRoute(mode: String) = "auth/$mode"
    }
    object PatientSetup : Screen("patient_setup")

    // Main patient tabs
    object Home : Screen("home")
    object Records : Screen("records")
    object Assistant : Screen("assistant")
    object Profile : Screen("profile")

    // Foot review flow
    object FootReviewIntro : Screen("foot_review_intro")
    object FootCamera : Screen("foot_camera")
    object PhotoConfirmation : Screen("photo_confirmation")
    object FootSymptoms : Screen("foot_symptoms")
    object FootAnalyzing : Screen("foot_analyzing")
    object FootResult : Screen("foot_result/{riskLevel}") {
        fun createRoute(riskLevel: String) = "foot_result/$riskLevel"
    }
    object FootReport : Screen("foot_report")
    object FootHistoryDetail : Screen("foot_history_detail")

    // Register screens
    object GlucoseRegister : Screen("glucose_register")
    object GlucoseDetail : Screen("glucose_detail")
    object PressureRegister : Screen("pressure_register")
    object PressureDetail : Screen("pressure_detail")
    object WeightRegister : Screen("weight_register")
    object WeightDetail : Screen("weight_detail")
    object FoodDetector : Screen("food_detector")
    object FoodCamera : Screen("food_camera")
    object FoodResult : Screen("food_result")
    object DietPlan : Screen("diet_plan")
    object Medications : Screen("medications")
    object SymptomsRegister : Screen("symptoms_register")

    // History & misc
    object History : Screen("history")
    object Notifications : Screen("notifications")
    object PrivacySettings : Screen("privacy_settings")
    object CaregiverHome : Screen("caregiver_home")

    // Doctor panel
    object DoctorDashboard : Screen("doctor_dashboard")
    object DoctorPatientList : Screen("doctor_patient_list")
    object DoctorAlerts : Screen("doctor_alerts")
    object DoctorPatientFile : Screen("doctor_patient_file/{patientId}") {
        fun createRoute(patientId: String) = "doctor_patient_file/$patientId"
    }
    object DoctorMessage : Screen("doctor_message/{patientId}") {
        fun createRoute(patientId: String) = "doctor_message/$patientId"
    }
    object DoctorReports : Screen("doctor_reports")
}
