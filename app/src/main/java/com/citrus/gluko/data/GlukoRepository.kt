package com.citrus.gluko.data

import android.content.Context
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

data class HealthRecord(
    val type: String,
    val title: String,
    val value: String,
    val detail: String,
    val status: String,
    val timestamp: String
)

data class UserProfile(
    val email: String,
    val name: String,
    val age: String,
    val sex: String,
    val weightKg: String,
    val heightCm: String,
    val diabetesType: String,
    val yearsWithDiabetes: String,
    val usesInsulin: Boolean,
    val hadWounds: Boolean,
    val lossOfSensitivity: Boolean,
    val burningPain: Boolean,
    val circulationProblems: Boolean,
    val emergencyContact: String,
    val doctor: String,
    val shareWithDoctor: Boolean
)

data class MedicationEntry(
    val name: String,
    val dose: String,
    val time: String,
    val taken: Boolean,
    val timestamp: String
)

data class AuthResult(
    val success: Boolean,
    val message: String
)

data class FootDetectionResult(
    val label: String,
    val displayName: String,
    val riskLevel: String,
    val confidence: Float,
    val summary: String,
    val advice: List<String>,
    val timestamp: String
)

data class FoodDetectionResult(
    val label: String,
    val displayName: String,
    val confidence: Float,
    val description: String,
    val caloriesPer100: Double,
    val carbsPer100: Double,
    val proteinPer100: Double,
    val fatPer100: Double,
    val recommendation: String,
    val defaultUnit: String,
    val timestamp: String
)

data class DietHealthSnapshot(
    val todayLabel: String,
    val recordsToday: List<HealthRecord>,
    val latestGlucose: HealthRecord?,
    val latestWeight: HealthRecord?,
    val bmi: Double?,
    val dietNotes: String
)

object GlukoRepository {
    private const val PREFS = "gluko_health_data"
    private const val KEY_SESSION_EMAIL = "session_email"
    private const val KEY_SESSION_UID = "session_uid"
    private const val KEY_FIREBASE_QUEUE = "firebase_pending_queue"
    private const val KEY_RECORDS = "records"
    private const val KEY_PROFILE = "profile"
    private const val KEY_MEDICATIONS = "medications"
    private const val KEY_FOOT_RESULT = "latest_foot_detection"
    private const val KEY_FOOD_RESULT = "latest_food_detection"
    private const val KEY_DIET_NOTES = "diet_notes"
    private const val MAX_RECORDS = 200

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    fun isLoggedIn(context: Context): Boolean = auth.currentUser != null || currentEmail(context).isNotBlank()

    fun currentEmail(context: Context): String = auth.currentUser?.email ?: context.prefs().getString(KEY_SESSION_EMAIL, "").orEmpty()

    fun currentUserId(context: Context): String = auth.currentUser?.uid ?: context.prefs().getString(KEY_SESSION_UID, "").orEmpty().ifBlank { userIdFor(currentEmail(context)) }

    suspend fun registerAccount(context: Context, email: String, password: String): AuthResult {
        val cleanEmail = email.trim().lowercase(Locale.ROOT)
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return AuthResult(false, "Escribe un correo electrónico válido.")
        }
        if (password.length < 6) {
            return AuthResult(false, "La contraseña debe tener al menos 6 caracteres.")
        }

        return runCatching {
            val result = auth.createUserWithEmailAndPassword(cleanEmail, password).awaitFirebase()
            val uid = result.user?.uid.orEmpty()
            saveSession(context, cleanEmail, uid)
            val userPayload = JSONObject()
                .put("uid", uid)
                .put("email", cleanEmail)
                .put("createdAt", nowLabel())
            writeUserRoot(uid, userPayload)
            syncPendingFirebase(context)
            AuthResult(true, "Cuenta creada en Firebase.")
        }.getOrElse { error ->
            AuthResult(false, firebaseAuthMessage(error, creating = true))
        }
    }

    suspend fun login(context: Context, email: String, password: String): AuthResult {
        val cleanEmail = email.trim().lowercase(Locale.ROOT)
        if (cleanEmail.isBlank() || password.isBlank()) {
            return AuthResult(false, "Escribe correo y contraseña.")
        }
        return runCatching {
            val result = auth.signInWithEmailAndPassword(cleanEmail, password).awaitFirebase()
            val uid = result.user?.uid.orEmpty()
            saveSession(context, cleanEmail, uid)
            hydrateCurrentUser(context)
            syncPendingFirebase(context)
            AuthResult(true, "Sesión iniciada con Firebase.")
        }.getOrElse { error ->
            AuthResult(false, firebaseAuthMessage(error, creating = false))
        }
    }

    fun logout(context: Context) {
        auth.signOut()
        context.prefs().edit().remove(KEY_SESSION_EMAIL).remove(KEY_SESSION_UID).apply()
    }

    fun saveUserProfile(context: Context, profile: UserProfile) {
        context.prefs().edit()
            .putString(userKey(context, KEY_PROFILE), profile.toJson().toString())
            .apply()
        enqueueFirebase(context, "profiles", profile.toJson())
    }

    fun getUserProfile(context: Context): UserProfile? {
        val raw = context.prefs().getString(userKey(context, KEY_PROFILE), null) ?: return null
        return runCatching { JSONObject(raw).toUserProfile() }.getOrNull()
    }

    fun saveGlucoseRecord(context: Context, value: String, moment: String, note: String) {
        val glucose = value.toIntOrNull()
        val status = when {
            glucose == null -> "Sin clasificar"
            glucose < 70 -> "Baja"
            glucose <= 180 -> "En rango"
            glucose <= 250 -> "Elevada"
            else -> "Muy elevada"
        }
        addRecord(
            context = context,
            record = HealthRecord(
                type = "Glucosa",
                title = "Registro de glucosa",
                value = "$value mg/dL",
                detail = listOf(moment, note).filter { it.isNotBlank() }.joinToString(" - "),
                status = status,
                timestamp = nowLabel()
            )
        )
    }

    fun savePressureRecord(context: Context, systolic: String, diastolic: String, pulse: String, state: String) {
        val sys = systolic.toIntOrNull()
        val dia = diastolic.toIntOrNull()
        val status = when {
            sys == null || dia == null -> "Sin clasificar"
            sys >= 180 || dia >= 120 -> "Crisis"
            sys >= 140 || dia >= 90 -> "Alta"
            sys >= 130 || dia >= 80 -> "Elevada"
            else -> "Normal"
        }
        addRecord(
            context = context,
            record = HealthRecord(
                type = "Presión",
                title = "Presión arterial",
                value = "$systolic/$diastolic mmHg",
                detail = listOf(state, pulse.takeIf { it.isNotBlank() }?.let { "Pulso $it bpm" })
                    .filterNotNull()
                    .filter { it.isNotBlank() }
                    .joinToString(" - "),
                status = status,
                timestamp = nowLabel()
            )
        )
    }

    fun saveWeightRecord(context: Context, weightKg: String, note: String = "") {
        val weight = weightKg.replace(',', '.').toDoubleOrNull()
        val profile = getUserProfile(context)
        val heightM = profile?.heightCm?.replace(',', '.')?.toDoubleOrNull()?.div(100.0)
        val bmi = if (weight != null && heightM != null && heightM > 0.0) weight / (heightM * heightM) else null
        val status = when {
            bmi == null -> "Registrado"
            bmi < 18.5 -> "Bajo"
            bmi < 25.0 -> "Saludable"
            bmi < 30.0 -> "Sobrepeso"
            else -> "Alto"
        }
        val detailParts = buildList {
            bmi?.let { add("IMC %.1f".format(Locale.US, it)) }
            if (note.isNotBlank()) add(note)
        }
        addRecord(
            context = context,
            record = HealthRecord(
                type = "Peso",
                title = "Peso corporal",
                value = "$weightKg kg",
                detail = detailParts.joinToString(" - ").ifBlank { "Registro corporal" },
                status = status,
                timestamp = nowLabel()
            )
        )
    }

    fun saveFoodRecord(
        context: Context,
        foodName: String,
        portion: String,
        kcal: String,
        recommendation: String,
        unit: String = "g"
    ) {
        addRecord(
            context = context,
            record = HealthRecord(
                type = "Comida",
                title = foodName,
                value = "$kcal kcal estimadas",
                detail = "Porción: ${portion.ifBlank { "sin especificar" }} ${unit.ifBlank { "g" }} - $recommendation",
                status = "Registrado",
                timestamp = nowLabel()
            )
        )
    }

    fun saveSymptomsRecord(context: Context, symptoms: Map<String, Int>) {
        val summary = symptoms.entries.joinToString(", ") { (name, intensity) ->
            val level = when (intensity) {
                1 -> "leve"
                2 -> "moderado"
                3 -> "fuerte"
                else -> "sin intensidad"
            }
            "$name ($level)"
        }
        val status = if (symptoms.values.any { it >= 3 }) "Atención" else "Registrado"
        addRecord(
            context = context,
            record = HealthRecord(
                type = "Síntomas",
                title = "Síntomas reportados",
                value = "${symptoms.size} síntoma(s)",
                detail = summary,
                status = status,
                timestamp = nowLabel()
            )
        )
    }

    fun saveDietGenerated(
        context: Context,
        title: String,
        detail: String = "Basado en registros disponibles de GLUKO"
    ) {
        addRecord(
            context = context,
            record = HealthRecord(
                type = "Dieta",
                title = title,
                value = "Plan generado con IA",
                detail = detail,
                status = "Activo",
                timestamp = nowLabel()
            )
        )
    }

    fun saveDietNotes(context: Context, notes: String) {
        val cleanNotes = notes.trim()
        context.prefs().edit()
            .putString(userKey(context, KEY_DIET_NOTES), cleanNotes)
            .apply()
        enqueueFirebase(
            context,
            "dietPreferences",
            JSONObject()
                .put("notes", cleanNotes)
                .put("updatedAt", nowLabel())
        )
    }

    fun getDietNotes(context: Context): String =
        context.prefs().getString(userKey(context, KEY_DIET_NOTES), "").orEmpty()

    fun getDietHealthSnapshot(context: Context): DietHealthSnapshot {
        val todayLabel = todayLabel()
        return DietHealthSnapshot(
            todayLabel = todayLabel,
            recordsToday = getRecords(context).filter { it.timestamp.startsWith(todayLabel) },
            latestGlucose = getLatestRecord(context, "Glucosa"),
            latestWeight = getLatestRecord(context, "Peso"),
            bmi = calculateCurrentBmi(context),
            dietNotes = getDietNotes(context)
        )
    }

    fun calculateCurrentBmi(context: Context): Double? {
        val profile = getUserProfile(context)
        val latestWeight = getLatestRecord(context, "Peso")?.numericValue()?.toDouble()
        val weight = latestWeight ?: profile?.weightKg?.replace(',', '.')?.toDoubleOrNull()
        val heightM = profile?.heightCm?.replace(',', '.')?.toDoubleOrNull()?.div(100.0)
        if (weight == null || heightM == null || heightM <= 0.0) return null
        return weight / (heightM * heightM)
    }

    fun bmiStatus(bmi: Double?): String = when {
        bmi == null -> "Pendiente"
        bmi < 18.5 -> "Bajo peso"
        bmi < 25.0 -> "Saludable"
        bmi < 30.0 -> "Sobrepeso"
        else -> "Alto"
    }

    fun saveFootDetection(context: Context, result: FootDetectionResult) {
        context.prefs().edit()
            .putString(userKey(context, KEY_FOOT_RESULT), result.toJson().toString())
            .apply()
        enqueueFirebase(context, "footDetections", result.toJson())
        addRecord(
            context = context,
            record = HealthRecord(
                type = "Pies",
                title = "Revisión de herida",
                value = result.displayName,
                detail = "Confianza ${(result.confidence * 100).toInt()}% - ${result.summary}",
                status = result.statusForHumans(),
                timestamp = result.timestamp
            )
        )
    }

    fun getLatestFootDetection(context: Context): FootDetectionResult? {
        val raw = context.prefs().getString(userKey(context, KEY_FOOT_RESULT), null) ?: return null
        return runCatching { JSONObject(raw).toFootDetectionResult() }.getOrNull()
    }

    fun saveFoodDetection(context: Context, result: FoodDetectionResult) {
        context.prefs().edit()
            .putString(userKey(context, KEY_FOOD_RESULT), result.toJson().toString())
            .apply()
        enqueueFirebase(context, "foodDetections", result.toJson())
    }

    fun getLatestFoodDetection(context: Context): FoodDetectionResult? {
        val raw = context.prefs().getString(userKey(context, KEY_FOOD_RESULT), null) ?: return null
        return runCatching { JSONObject(raw).toFoodDetectionResult() }.getOrNull()
    }

    fun saveMedication(context: Context, medication: MedicationEntry) {
        val medications = mutableListOf(medication).apply { addAll(getMedications(context)) }
        saveMedications(context, medications)
        enqueueFirebase(context, "medications", medication.toJson())
        addRecord(
            context = context,
            record = HealthRecord(
                type = "Medicamento",
                title = medication.name,
                value = medication.dose,
                detail = "Horario ${medication.time}",
                status = if (medication.taken) "Tomado" else "Pendiente",
                timestamp = medication.timestamp
            )
        )
    }

    fun updateMedicationTaken(context: Context, index: Int, taken: Boolean) {
        val medications = getMedications(context).toMutableList()
        if (index !in medications.indices) return
        val updated = medications[index].copy(taken = taken)
        medications[index] = updated
        saveMedications(context, medications)
        enqueueFirebase(context, "medications", updated.toJson().put("updatedAt", nowLabel()))
    }

    fun getMedications(context: Context): List<MedicationEntry> {
        val raw = context.prefs().getString(userKey(context, KEY_MEDICATIONS), null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { array.optJSONObject(it)?.toMedicationEntry() }
        }.getOrElse { emptyList() }
    }

    fun getRecords(context: Context, type: String? = null): List<HealthRecord> {
        val records = readRecords(context)
        return if (type.isNullOrBlank()) records else records.filter { it.type == type }
    }

    fun getLatestRecord(context: Context, type: String): HealthRecord? = getRecords(context, type).firstOrNull()

    fun pendingFirebaseItems(context: Context): Int {
        val raw = context.prefs().getString(KEY_FIREBASE_QUEUE, "[]") ?: "[]"
        return runCatching { JSONArray(raw).length() }.getOrDefault(0)
    }

    suspend fun hydrateCurrentUser(context: Context) {
        val uid = auth.currentUser?.uid ?: return
        context.prefs().edit()
            .putString(KEY_SESSION_EMAIL, auth.currentUser?.email.orEmpty())
            .putString(KEY_SESSION_UID, uid)
            .apply()

        runCatching {
            val profile = firestore.collection("users").document(uid)
                .collection("profile").document("current")
                .get()
                .awaitFirebase()
            if (profile.exists()) {
                profile.data?.toUserProfileFromMap()?.let {
                    context.prefs().edit().putString(userKey(context, KEY_PROFILE), it.toJson().toString()).apply()
                }
            }
        }

        runCatching {
            val remoteRecords = firestore.collection("users").document(uid)
                .collection("records")
                .get()
                .awaitFirebase()
                .documents
                .mapNotNull { it.data?.toHealthRecordFromMap() }
            if (remoteRecords.isNotEmpty()) {
                val merged = (readRecords(context) + remoteRecords)
                    .distinctBy { "${it.type}|${it.value}|${it.detail}|${it.timestamp}" }
                    .take(MAX_RECORDS)
                saveRecords(context, merged)
            }
        }

        runCatching {
            val remoteMeds = firestore.collection("users").document(uid)
                .collection("medications")
                .get()
                .awaitFirebase()
                .documents
                .mapNotNull { it.data?.toMedicationFromMap() }
            if (remoteMeds.isNotEmpty()) {
                val merged = (getMedications(context) + remoteMeds)
                    .distinctBy { "${it.name}|${it.dose}|${it.time}|${it.timestamp}" }
                saveMedications(context, merged)
            }
        }

        runCatching {
            val foot = firestore.collection("users").document(uid)
                .collection("footDetections")
                .get()
                .awaitFirebase()
                .documents
                .mapNotNull { it.data?.toFootDetectionFromMap() }
                .lastOrNull()
            foot?.let {
                context.prefs().edit().putString(userKey(context, KEY_FOOT_RESULT), it.toJson().toString()).apply()
            }
        }

        runCatching {
            val food = firestore.collection("users").document(uid)
                .collection("foodDetections")
                .get()
                .awaitFirebase()
                .documents
                .mapNotNull { it.data?.toFoodDetectionFromMap() }
                .lastOrNull()
            food?.let {
                context.prefs().edit().putString(userKey(context, KEY_FOOD_RESULT), it.toJson().toString()).apply()
            }
        }

        runCatching {
            val dietPreferences = firestore.collection("users").document(uid)
                .collection("dietPreferences").document("current")
                .get()
                .awaitFirebase()
            dietPreferences.data?.text("notes")?.let { notes ->
                context.prefs().edit().putString(userKey(context, KEY_DIET_NOTES), notes).apply()
            }
        }

        syncPendingFirebase(context)
    }

    fun buildHealthContext(context: Context): String {
        val profile = getUserProfile(context)
        val records = getRecords(context).take(40)
        val snapshot = getDietHealthSnapshot(context)
        val latestFoot = getLatestFootDetection(context)
        val latestFood = getLatestFoodDetection(context)
        val medications = getMedications(context)
        return buildString {
            appendLine("Fecha local: ${nowLabel()}")
            appendLine("Perfil del usuario:")
            if (profile == null) {
                appendLine("- Perfil clínico pendiente.")
            } else {
                appendLine("- Nombre: ${profile.name.ifBlank { "Sin nombre" }}")
                appendLine("- Edad: ${profile.age.ifBlank { "N/D" }}, sexo: ${profile.sex.ifBlank { "N/D" }}")
                appendLine("- Peso: ${profile.weightKg.ifBlank { "N/D" }} kg, estatura: ${profile.heightCm.ifBlank { "N/D" }} cm")
                appendLine("- Diabetes: ${profile.diabetesType.ifBlank { "N/D" }}, años: ${profile.yearsWithDiabetes.ifBlank { "N/D" }}, usa insulina: ${if (profile.usesInsulin) "sí" else "no"}")
                appendLine("- Riesgo de pie: heridas previas ${profile.hadWounds}, sensibilidad baja ${profile.lossOfSensitivity}, ardor/dolor ${profile.burningPain}, circulación ${profile.circulationProblems}")
            }
            appendLine("Estado nutricional y datos del día:")
            appendLine("- Fecha del día: ${snapshot.todayLabel}")
            appendLine("- Glucosa más reciente: ${snapshot.latestGlucose?.value ?: "sin registro"} (${snapshot.latestGlucose?.status ?: "N/D"}).")
            appendLine("- Peso más reciente: ${snapshot.latestWeight?.value ?: profile?.weightKg?.takeIf { it.isNotBlank() }?.let { "$it kg" } ?: "sin registro"}.")
            appendLine("- IMC estimado: ${snapshot.bmi?.let { "%.1f".format(Locale.US, it) } ?: "N/D"} (${bmiStatus(snapshot.bmi)}).")
            if (snapshot.dietNotes.isNotBlank()) {
                appendLine("- Notas y objetivo de dieta escritos por el usuario: ${snapshot.dietNotes}")
            }
            if (snapshot.recordsToday.isEmpty()) {
                appendLine("- Registros capturados hoy: sin registros todavía.")
            } else {
                appendLine("- Registros capturados hoy:")
                snapshot.recordsToday.take(12).forEach { record ->
                    appendLine("  * ${record.type}: ${record.value}; ${record.detail}; estado ${record.status}; hora ${record.timestamp.substringAfter(" - ", record.timestamp)}")
                }
            }
            appendLine("Datos registrados en GLUKO:")
            if (records.isEmpty()) {
                appendLine("- Aún no hay registros capturados por el usuario.")
            } else {
                records.forEach { record ->
                    appendLine("- ${record.timestamp} | ${record.type} | ${record.value} | ${record.detail} | Estado: ${record.status}")
                }
            }
            if (medications.isNotEmpty()) {
                appendLine("Medicamentos registrados:")
                medications.take(10).forEach { med ->
                    appendLine("- ${med.name} ${med.dose} a las ${med.time}; estado: ${if (med.taken) "tomado" else "pendiente"}")
                }
            }
            latestFoot?.let { result ->
                appendLine("Última detección de pie: ${result.displayName}, riesgo ${result.statusForHumans()}, confianza ${(result.confidence * 100).toInt()}%.")
                appendLine("Consejos de pie: ${result.advice.joinToString("; ")}")
            }
            latestFood?.let { result ->
                appendLine("Última detección de alimento: ${result.displayName}, confianza ${(result.confidence * 100).toInt()}%.")
                appendLine("Nutrición por 100 ${result.defaultUnit}: ${result.caloriesPer100.toInt()} kcal, ${result.carbsPer100} g carbohidratos, ${result.proteinPer100} g proteína, ${result.fatPer100} g grasa.")
                appendLine("Descripción del alimento: ${result.description}")
                appendLine("Recomendación alimentaria: ${result.recommendation}")
            }
        }
    }

    private fun addRecord(context: Context, record: HealthRecord) {
        val records = mutableListOf(record).apply { addAll(readRecords(context)) }
        saveRecords(context, records.take(MAX_RECORDS))
        enqueueFirebase(context, "records", record.toJson())
    }

    private fun readRecords(context: Context): List<HealthRecord> {
        val raw = context.prefs().getString(userKey(context, KEY_RECORDS), null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                array.optJSONObject(index)?.toHealthRecord()
            }
        }.getOrElse { emptyList() }
    }

    private fun saveRecords(context: Context, records: List<HealthRecord>) {
        val array = JSONArray()
        records.forEach { array.put(it.toJson()) }
        context.prefs().edit().putString(userKey(context, KEY_RECORDS), array.toString()).apply()
    }

    private fun saveMedications(context: Context, medications: List<MedicationEntry>) {
        val array = JSONArray()
        medications.forEach { array.put(it.toJson()) }
        context.prefs().edit().putString(userKey(context, KEY_MEDICATIONS), array.toString()).apply()
    }

    private fun enqueueFirebase(context: Context, collection: String, payload: JSONObject) {
        val id = firebaseDocumentId(collection, payload)
        val item = JSONObject()
            .put("id", id)
            .put("userId", currentUserId(context).ifBlank { "pending_user" })
            .put("collection", collection)
            .put("payload", payload)
            .put("queuedAt", nowLabel())
        val raw = context.prefs().getString(KEY_FIREBASE_QUEUE, "[]") ?: "[]"
        val queue = runCatching { JSONArray(raw) }.getOrElse { JSONArray() }
        queue.put(item)
        context.prefs().edit().putString(KEY_FIREBASE_QUEUE, queue.toString()).apply()
        writeQueueItemToFirestore(context, item)
    }

    private fun syncPendingFirebase(context: Context) {
        val raw = context.prefs().getString(KEY_FIREBASE_QUEUE, "[]") ?: "[]"
        val queue = runCatching { JSONArray(raw) }.getOrElse { JSONArray() }
        for (index in 0 until queue.length()) {
            queue.optJSONObject(index)?.let { writeQueueItemToFirestore(context, it) }
        }
    }

    private fun writeQueueItemToFirestore(context: Context, item: JSONObject) {
        val uid = auth.currentUser?.uid ?: return
        val collection = item.optString("collection")
        val payload = item.optJSONObject("payload") ?: JSONObject()
        val id = item.optString("id").ifBlank { firebaseDocumentId(collection, payload) }
        val data = payload.toFirebaseMap().toMutableMap().apply {
            put("clientQueuedAt", item.optString("queuedAt"))
            put("syncedAt", FieldValue.serverTimestamp())
        }
        val userDoc = firestore.collection("users").document(uid)
        val task = when (collection) {
            "users" -> userDoc.set(data, SetOptions.merge())
            "profiles" -> userDoc.collection("profile").document("current").set(data, SetOptions.merge())
            "dietPreferences" -> userDoc.collection("dietPreferences").document("current").set(data, SetOptions.merge())
            else -> userDoc.collection(collection).document(id).set(data, SetOptions.merge())
        }
        task.addOnSuccessListener { removeQueueItem(context, item.optString("id")) }
    }

    private fun removeQueueItem(context: Context, id: String) {
        if (id.isBlank()) return
        val raw = context.prefs().getString(KEY_FIREBASE_QUEUE, "[]") ?: "[]"
        val queue = runCatching { JSONArray(raw) }.getOrElse { JSONArray() }
        val updated = JSONArray()
        for (index in 0 until queue.length()) {
            val item = queue.optJSONObject(index)
            if (item == null || item.optString("id") != id) updated.put(item)
        }
        context.prefs().edit().putString(KEY_FIREBASE_QUEUE, updated.toString()).apply()
    }

    private suspend fun writeUserRoot(uid: String, payload: JSONObject) {
        if (uid.isBlank()) return
        firestore.collection("users").document(uid)
            .set(payload.toFirebaseMap() + mapOf("updatedAt" to FieldValue.serverTimestamp()), SetOptions.merge())
            .awaitFirebase()
    }

    private fun saveSession(context: Context, email: String, uid: String) {
        context.prefs().edit()
            .putString(KEY_SESSION_EMAIL, email)
            .putString(KEY_SESSION_UID, uid)
            .apply()
    }

    private fun userKey(context: Context, key: String): String = "${key}_${currentUserId(context)}"

    private fun userIdFor(email: String): String = email.lowercase(Locale.ROOT)
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')

    private fun firebaseDocumentId(collection: String, payload: JSONObject): String {
        val seed = listOf(
            collection,
            payload.optString("timestamp", payload.optString("createdAt", nowLabel())),
            payload.optString("type"),
            payload.optString("title"),
            payload.optString("name"),
            payload.optString("label"),
            payload.optString("displayName"),
            payload.optString("value"),
            payload.optString("detail"),
            payload.optString("email")
        ).joinToString("|")
        return "${collection}_${seed.sha256().take(22)}"
    }

    private fun Context.prefs() = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}

fun FootDetectionResult.statusForHumans(): String = when (riskLevel) {
    "low" -> "Estable"
    "medium" -> "Vigilancia"
    "high" -> "Revisión recomendada"
    "critical" -> "Atención prioritaria"
    "invalid" -> "Imagen no válida"
    else -> "Sin clasificar"
}

fun HealthRecord.numericValue(): Float? {
    val match = Regex("""-?\d+(?:[.,]\d+)?""").find(value) ?: return null
    return match.value.replace(',', '.').toFloatOrNull()
}

fun HealthRecord.secondaryNumericValue(): Float? {
    val matches = Regex("""-?\d+(?:[.,]\d+)?""").findAll(value).map { it.value.replace(',', '.').toFloatOrNull() }.toList()
    return matches.getOrNull(1)
}

fun HealthRecord.toJson(): JSONObject = JSONObject()
    .put("type", type)
    .put("title", title)
    .put("value", value)
    .put("detail", detail)
    .put("status", status)
    .put("timestamp", timestamp)

fun JSONObject.toHealthRecord(): HealthRecord = HealthRecord(
    type = optString("type"),
    title = optString("title"),
    value = optString("value"),
    detail = optString("detail"),
    status = optString("status"),
    timestamp = optString("timestamp")
)

fun UserProfile.toJson(): JSONObject = JSONObject()
    .put("email", email)
    .put("name", name)
    .put("age", age)
    .put("sex", sex)
    .put("weightKg", weightKg)
    .put("heightCm", heightCm)
    .put("diabetesType", diabetesType)
    .put("yearsWithDiabetes", yearsWithDiabetes)
    .put("usesInsulin", usesInsulin)
    .put("hadWounds", hadWounds)
    .put("lossOfSensitivity", lossOfSensitivity)
    .put("burningPain", burningPain)
    .put("circulationProblems", circulationProblems)
    .put("emergencyContact", emergencyContact)
    .put("doctor", doctor)
    .put("shareWithDoctor", shareWithDoctor)

fun JSONObject.toUserProfile(): UserProfile = UserProfile(
    email = optString("email"),
    name = optString("name"),
    age = optString("age"),
    sex = optString("sex"),
    weightKg = optString("weightKg"),
    heightCm = optString("heightCm"),
    diabetesType = optString("diabetesType"),
    yearsWithDiabetes = optString("yearsWithDiabetes"),
    usesInsulin = optBoolean("usesInsulin"),
    hadWounds = optBoolean("hadWounds"),
    lossOfSensitivity = optBoolean("lossOfSensitivity"),
    burningPain = optBoolean("burningPain"),
    circulationProblems = optBoolean("circulationProblems"),
    emergencyContact = optString("emergencyContact"),
    doctor = optString("doctor"),
    shareWithDoctor = optBoolean("shareWithDoctor", true)
)

fun MedicationEntry.toJson(): JSONObject = JSONObject()
    .put("name", name)
    .put("dose", dose)
    .put("time", time)
    .put("taken", taken)
    .put("timestamp", timestamp)

fun JSONObject.toMedicationEntry(): MedicationEntry = MedicationEntry(
    name = optString("name"),
    dose = optString("dose"),
    time = optString("time"),
    taken = optBoolean("taken"),
    timestamp = optString("timestamp")
)

fun FootDetectionResult.toJson(): JSONObject {
    val adviceArray = JSONArray()
    advice.forEach { adviceArray.put(it) }
    return JSONObject()
        .put("label", label)
        .put("displayName", displayName)
        .put("riskLevel", riskLevel)
        .put("confidence", confidence.toDouble())
        .put("summary", summary)
        .put("advice", adviceArray)
        .put("timestamp", timestamp)
}

fun JSONObject.toFootDetectionResult(): FootDetectionResult {
    val adviceArray = optJSONArray("advice") ?: JSONArray()
    val advice = (0 until adviceArray.length()).mapNotNull { adviceArray.optString(it).takeIf { text -> text.isNotBlank() } }
    return FootDetectionResult(
        label = optString("label"),
        displayName = optString("displayName"),
        riskLevel = optString("riskLevel"),
        confidence = optDouble("confidence", 0.0).toFloat(),
        summary = optString("summary"),
        advice = advice,
        timestamp = optString("timestamp")
    )
}

fun FoodDetectionResult.toJson(): JSONObject = JSONObject()
    .put("label", label)
    .put("displayName", displayName)
    .put("confidence", confidence.toDouble())
    .put("description", description)
    .put("caloriesPer100", caloriesPer100)
    .put("carbsPer100", carbsPer100)
    .put("proteinPer100", proteinPer100)
    .put("fatPer100", fatPer100)
    .put("recommendation", recommendation)
    .put("defaultUnit", defaultUnit)
    .put("timestamp", timestamp)

fun JSONObject.toFoodDetectionResult(): FoodDetectionResult = FoodDetectionResult(
    label = optString("label"),
    displayName = optString("displayName"),
    confidence = optDouble("confidence", 0.0).toFloat(),
    description = optString("description"),
    caloriesPer100 = optDouble("caloriesPer100", 0.0),
    carbsPer100 = optDouble("carbsPer100", 0.0),
    proteinPer100 = optDouble("proteinPer100", 0.0),
    fatPer100 = optDouble("fatPer100", 0.0),
    recommendation = optString("recommendation"),
    defaultUnit = optString("defaultUnit", "g"),
    timestamp = optString("timestamp")
)

fun nowLabel(): String = LocalDateTime.now()
    .format(DateTimeFormatter.ofPattern("dd MMM yyyy - HH:mm", Locale.forLanguageTag("es-MX")))

private fun todayLabel(): String = nowLabel().substringBefore(" - ")

private suspend fun <T> Task<T>.awaitFirebase(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { result ->
        if (continuation.isActive) continuation.resume(result)
    }
    addOnFailureListener { error ->
        if (continuation.isActive) continuation.resumeWithException(error)
    }
    addOnCanceledListener {
        continuation.cancel()
    }
}

private fun firebaseAuthMessage(error: Throwable, creating: Boolean): String {
    val raw = error.message.orEmpty()
    return when {
        raw.contains("email address is already", ignoreCase = true) -> "Esta cuenta ya existe en Firebase. Inicia sesión."
        raw.contains("password is invalid", ignoreCase = true) -> "La contraseña no coincide."
        raw.contains("no user record", ignoreCase = true) -> "No encontramos esa cuenta en Firebase."
        raw.contains("network", ignoreCase = true) -> "No se pudo conectar con Firebase. Revisa internet e inténtalo de nuevo."
        raw.contains("CONFIGURATION_NOT_FOUND", ignoreCase = true) -> "Activa Email/Password en Firebase Authentication."
        creating -> "No se pudo crear la cuenta en Firebase: ${raw.ifBlank { "error desconocido" }}"
        else -> "No se pudo iniciar sesión con Firebase: ${raw.ifBlank { "error desconocido" }}"
    }
}

private fun JSONObject.toFirebaseMap(): Map<String, Any?> {
    val map = mutableMapOf<String, Any?>()
    val iterator = keys()
    while (iterator.hasNext()) {
        val key = iterator.next()
        map[key] = opt(key).toFirebaseValue()
    }
    return map
}

private fun JSONArray.toFirebaseList(): List<Any?> {
    val values = mutableListOf<Any?>()
    for (index in 0 until length()) {
        values += opt(index).toFirebaseValue()
    }
    return values
}

private fun Any?.toFirebaseValue(): Any? = when (this) {
    null, JSONObject.NULL -> null
    is JSONObject -> toFirebaseMap()
    is JSONArray -> toFirebaseList()
    is Number, is String, is Boolean -> this
    else -> toString()
}

private fun Map<String, Any?>.text(key: String): String = this[key]?.toString().orEmpty()

private fun Map<String, Any?>.bool(key: String): Boolean = when (val value = this[key]) {
    is Boolean -> value
    is String -> value.equals("true", ignoreCase = true) || value.equals("sí", ignoreCase = true)
    is Number -> value.toInt() != 0
    else -> false
}

private fun Map<String, Any?>.doubleValue(key: String): Double = when (val value = this[key]) {
    is Number -> value.toDouble()
    is String -> value.replace(',', '.').toDoubleOrNull() ?: 0.0
    else -> 0.0
}

private fun Map<String, Any?>.floatValue(key: String): Float = doubleValue(key).toFloat()

private fun Map<String, Any?>.stringList(key: String): List<String> = when (val value = this[key]) {
    is List<*> -> value.mapNotNull { it?.toString() }
    is String -> value.split(";").map { it.trim() }.filter { it.isNotBlank() }
    else -> emptyList()
}

private fun Map<String, Any?>.toHealthRecordFromMap(): HealthRecord? {
    val type = text("type")
    if (type.isBlank()) return null
    return HealthRecord(
        type = type,
        title = text("title"),
        value = text("value"),
        detail = text("detail"),
        status = text("status"),
        timestamp = text("timestamp")
    )
}

private fun Map<String, Any?>.toUserProfileFromMap(): UserProfile? {
    val email = text("email")
    return UserProfile(
        email = email,
        name = text("name"),
        age = text("age"),
        sex = text("sex"),
        weightKg = text("weightKg"),
        heightCm = text("heightCm"),
        diabetesType = text("diabetesType"),
        yearsWithDiabetes = text("yearsWithDiabetes"),
        usesInsulin = bool("usesInsulin"),
        hadWounds = bool("hadWounds"),
        lossOfSensitivity = bool("lossOfSensitivity"),
        burningPain = bool("burningPain"),
        circulationProblems = bool("circulationProblems"),
        emergencyContact = text("emergencyContact"),
        doctor = text("doctor"),
        shareWithDoctor = bool("shareWithDoctor")
    )
}

private fun Map<String, Any?>.toMedicationFromMap(): MedicationEntry? {
    val name = text("name")
    if (name.isBlank()) return null
    return MedicationEntry(
        name = name,
        dose = text("dose"),
        time = text("time"),
        taken = bool("taken"),
        timestamp = text("timestamp")
    )
}

private fun Map<String, Any?>.toFootDetectionFromMap(): FootDetectionResult? {
    val label = text("label")
    if (label.isBlank()) return null
    return FootDetectionResult(
        label = label,
        displayName = text("displayName"),
        riskLevel = text("riskLevel"),
        confidence = floatValue("confidence"),
        summary = text("summary"),
        advice = stringList("advice"),
        timestamp = text("timestamp")
    )
}

private fun Map<String, Any?>.toFoodDetectionFromMap(): FoodDetectionResult? {
    val label = text("label")
    if (label.isBlank()) return null
    return FoodDetectionResult(
        label = label,
        displayName = text("displayName"),
        confidence = floatValue("confidence"),
        description = text("description"),
        caloriesPer100 = doubleValue("caloriesPer100"),
        carbsPer100 = doubleValue("carbsPer100"),
        proteinPer100 = doubleValue("proteinPer100"),
        fatPer100 = doubleValue("fatPer100"),
        recommendation = text("recommendation"),
        defaultUnit = text("defaultUnit").ifBlank { "g" },
        timestamp = text("timestamp")
    )
}

private fun String.sha256(): String {
    val bytes = MessageDigest.getInstance("SHA-256").digest(toByteArray())
    return bytes.joinToString("") { "%02x".format(it) }
}
