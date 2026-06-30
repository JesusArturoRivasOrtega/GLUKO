package com.citrus.gluko.ai

import android.content.Context
import com.citrus.gluko.BuildConfig
import com.citrus.gluko.data.FootDetectionResult
import com.citrus.gluko.data.GlukoRepository
import com.citrus.gluko.ml.FoodCandidate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class ChatTurn(val role: String, val content: String)

data class DietItem(
    val food: String,
    val portion: String,
    val unit: String
)

data class DietMeal(
    val name: String,
    val time: String,
    val items: List<DietItem>,
    val reason: String
)

data class DietPlan(
    val day: String = "Hoy",
    val title: String,
    val summary: String,
    val calories: String,
    val focus: String,
    val meals: List<DietMeal>,
    val recommendations: List<String>,
    val warnings: List<String>,
    val rawText: String = ""
)

data class WeeklyDietPlan(
    val days: List<DietPlan>,
    val rawText: String = ""
)

data class FoodInsight(
    val description: String,
    val caloriesPer100: Double,
    val carbsPer100: Double,
    val proteinPer100: Double,
    val fatPer100: Double,
    val recommendation: String,
    val defaultUnit: String
)

data class FoodVisionInsight(
    val foodName: String,
    val confidence: Double,
    val description: String,
    val caloriesPer100: Double,
    val carbsPer100: Double,
    val proteinPer100: Double,
    val fatPer100: Double,
    val recommendation: String,
    val defaultUnit: String
)

data class FootVisionInsight(
    val label: String,
    val displayName: String,
    val riskLevel: String,
    val confidence: Double,
    val summary: String,
    val advice: List<String>
)

object GroqClient {
    private const val ENDPOINT = "https://api.groq.com/openai/v1/chat/completions"
    private const val VISION_MODEL = "meta-llama/llama-4-scout-17b-16e-instruct"
    private val weekDays = listOf("Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo")
    private val apiKeyLock = Any()
    private var activeApiKeyIndex = 0
    private val apiKeys: List<String> by lazy {
        parseApiKeys(BuildConfig.GROQ_API_KEYS).ifEmpty { parseApiKeys(BuildConfig.GROQ_API_KEY) }
    }

    suspend fun askAssistant(context: Context, userMessage: String, history: List<ChatTurn>): String =
        withContext(Dispatchers.IO) {
            ensureApiKey()
            val healthContext = GlukoRepository.buildHealthContext(context)
            val messages = JSONArray()
                .put(JSONObject().put("role", "system").put("content", assistantSystemPrompt(healthContext)))

            history.takeLast(8).forEach { turn ->
                messages.put(JSONObject().put("role", turn.role).put("content", turn.content))
            }
            messages.put(JSONObject().put("role", "user").put("content", userMessage))

            val body = JSONObject()
                .put("model", BuildConfig.GROQ_MODEL)
                .put("messages", messages)
                .put("temperature", 0.35)
                .put("max_completion_tokens", 650)

            extractContent(postChat(body))
        }

    suspend fun identifyFootWoundFromImage(
        context: Context,
        imageDataUrl: String,
        localResult: FootDetectionResult
    ): FootVisionInsight =
        withContext(Dispatchers.IO) {
            ensureApiKey()
            val healthContext = GlukoRepository.buildHealthContext(context)
            val content = JSONArray()
                .put(
                    JSONObject()
                        .put("type", "text")
                        .put(
                            "text",
                            footVisionPrompt(localResult, healthContext)
                        )
                )
                .put(
                    JSONObject()
                        .put("type", "image_url")
                        .put("image_url", JSONObject().put("url", imageDataUrl))
                )

            val messages = JSONArray()
                .put(JSONObject().put("role", "user").put("content", content))

            val body = JSONObject()
                .put("model", VISION_MODEL)
                .put("messages", messages)
                .put("temperature", 0.08)
                .put("max_completion_tokens", 950)
                .put("response_format", JSONObject().put("type", "json_object"))

            parseFootVisionInsight(extractContent(postChat(body)), localResult)
        }

    suspend fun identifyFoodFromImage(
        context: Context,
        imageDataUrl: String,
        localCandidates: List<FoodCandidate>
    ): FoodVisionInsight =
        withContext(Dispatchers.IO) {
            ensureApiKey()
            val healthContext = GlukoRepository.buildHealthContext(context)
            val candidatesText = localCandidates.joinToString("\n") {
                "- ${it.displayName} (${(it.confidence * 100).toInt()}%)"
            }.ifBlank { "- Sin candidatos confiables del modelo local." }

            val content = JSONArray()
                .put(
                    JSONObject()
                        .put("type", "text")
                        .put(
                            "text",
                            visionFoodPrompt(candidatesText, healthContext)
                        )
                )
                .put(
                    JSONObject()
                        .put("type", "image_url")
                        .put("image_url", JSONObject().put("url", imageDataUrl))
                )

            val messages = JSONArray()
                .put(JSONObject().put("role", "user").put("content", content))

            val body = JSONObject()
                .put("model", VISION_MODEL)
                .put("messages", messages)
                .put("temperature", 0.1)
                .put("max_completion_tokens", 900)
                .put("response_format", JSONObject().put("type", "json_object"))

            parseFoodVisionInsight(extractContent(postChat(body)), localCandidates.firstOrNull()?.displayName ?: "Alimento detectado")
        }

    suspend fun describeFood(context: Context, foodName: String, confidence: Float): FoodInsight =
        withContext(Dispatchers.IO) {
            runCatching {
                ensureApiKey()
                val healthContext = GlukoRepository.buildHealthContext(context)
                val messages = JSONArray()
                    .put(JSONObject().put("role", "system").put("content", foodSystemPrompt()))
                    .put(
                        JSONObject()
                            .put("role", "user")
                            .put(
                                "content",
                                "Alimento detectado por modelo local: $foodName\n" +
                                    "Confianza: ${(confidence * 100).toInt()}%\n" +
                                    "Datos de GLUKO:\n$healthContext"
                            )
                    )

                val body = JSONObject()
                    .put("model", BuildConfig.GROQ_MODEL)
                    .put("messages", messages)
                    .put("temperature", 0.18)
                    .put("max_completion_tokens", 750)

                parseFoodInsight(extractContent(postChat(body)), foodName)
            }.getOrElse {
                fallbackFoodInsight(foodName)
            }
        }

    suspend fun generateDietPlan(context: Context, notes: String = GlukoRepository.getDietNotes(context)): DietPlan =
        generateWeeklyDietPlan(context, notes).days.firstOrNull() ?: fallbackDietPlan()

    suspend fun generateWeeklyDietPlan(context: Context, notes: String = GlukoRepository.getDietNotes(context)): WeeklyDietPlan =
        withContext(Dispatchers.IO) {
            runCatching {
                ensureApiKey()
                val healthContext = GlukoRepository.buildHealthContext(context)
                val userNotes = notes.trim()
                val messages = JSONArray()
                    .put(JSONObject().put("role", "system").put("content", weeklyDietSystemPrompt()))
                    .put(
                        JSONObject()
                            .put("role", "user")
                            .put(
                                "content",
                                buildString {
                                    appendLine("Genera un menú semanal personalizado usando estos datos de GLUKO:")
                                    appendLine(healthContext)
                                    if (userNotes.isNotBlank()) {
                                        appendLine()
                                        appendLine("Notas y objetivo que el usuario acaba de escribir para esta dieta:")
                                        appendLine(userNotes)
                                    }
                                }
                            )
                    )

                val body = JSONObject()
                    .put("model", BuildConfig.GROQ_MODEL)
                    .put("messages", messages)
                    .put("temperature", 0.25)
                    .put("max_completion_tokens", 6000)

                parseWeeklyDietPlan(extractContent(postChat(body)))
            }.getOrElse {
                fallbackWeeklyDietPlan()
            }
        }

    suspend fun regenerateDietDay(context: Context, day: String, notes: String = GlukoRepository.getDietNotes(context)): DietPlan =
        withContext(Dispatchers.IO) {
            runCatching {
                ensureApiKey()
                val healthContext = GlukoRepository.buildHealthContext(context)
                val dayName = day.ifBlank { "Hoy" }
                val userNotes = notes.trim()
                val messages = JSONArray()
                    .put(JSONObject().put("role", "system").put("content", dayDietSystemPrompt(dayName)))
                    .put(
                        JSONObject()
                            .put("role", "user")
                            .put(
                                "content",
                                buildString {
                                    appendLine("Regenera solo el menú de $dayName con estos datos de GLUKO:")
                                    appendLine(healthContext)
                                    if (userNotes.isNotBlank()) {
                                        appendLine()
                                        appendLine("Notas y objetivo que el usuario quiere aplicar:")
                                        appendLine(userNotes)
                                    }
                                }
                            )
                    )

                val body = JSONObject()
                    .put("model", BuildConfig.GROQ_MODEL)
                    .put("messages", messages)
                    .put("temperature", 0.28)
                    .put("max_completion_tokens", 1800)

                parseDietPlan(extractJsonObject(extractContent(postChat(body))), dayName)
            }.getOrElse {
                fallbackDietPlan(day.ifBlank { "Hoy" })
            }
        }

    private fun postChat(body: JSONObject): JSONObject {
        ensureApiKey()
        val keys = apiKeys
        val startIndex = synchronized(apiKeyLock) { activeApiKeyIndex.coerceIn(0, keys.lastIndex) }
        var lastError: Throwable? = null

        for (offset in keys.indices) {
            val keyIndex = (startIndex + offset) % keys.size
            try {
                val response = postChatWithKey(body, keys[keyIndex])
                synchronized(apiKeyLock) { activeApiKeyIndex = keyIndex }
                return response
            } catch (error: GroqHttpException) {
                lastError = error
                if (!error.canTryNextKey || offset == keys.lastIndex) throw error
                markApiKeyUnavailable(keyIndex, keys.size)
            } catch (error: IOException) {
                lastError = error
                if (offset == keys.lastIndex) {
                    throw IllegalStateException("No se pudo conectar con Groq usando las keys configuradas.", error)
                }
                markApiKeyUnavailable(keyIndex, keys.size)
            }
        }

        throw IllegalStateException("No se pudo conectar con Groq usando las keys configuradas.", lastError)
    }

    private fun postChatWithKey(body: JSONObject, apiKey: String): JSONObject {
        val connection = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 25_000
            readTimeout = 60_000
            doOutput = true
            setRequestProperty("Authorization", "Bearer $apiKey")
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }

        try {
            connection.outputStream.use { stream ->
                stream.write(body.toString().toByteArray(Charsets.UTF_8))
            }

            val responseCode = connection.responseCode
            val responseText = runCatching {
                val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
                stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            }.getOrElse { "" }

            if (responseCode !in 200..299) {
                throw GroqHttpException(responseCode, responseText)
            }
            return JSONObject(responseText)
        } finally {
            connection.disconnect()
        }
    }

    private fun markApiKeyUnavailable(failedIndex: Int, keyCount: Int) {
        synchronized(apiKeyLock) {
            if (activeApiKeyIndex == failedIndex) {
                activeApiKeyIndex = (failedIndex + 1) % keyCount
            }
        }
    }

    private class GroqHttpException(
        statusCode: Int,
        responseText: String
    ) : IllegalStateException("Groq respondio $statusCode: $responseText") {
        val canTryNextKey: Boolean =
            statusCode == HttpURLConnection.HTTP_UNAUTHORIZED ||
                statusCode == HttpURLConnection.HTTP_FORBIDDEN ||
                statusCode == 429 ||
                statusCode in 500..599
    }

    private fun extractContent(response: JSONObject): String =
        response.getJSONArray("choices")
            .getJSONObject(0)
            .getJSONObject("message")
            .getString("content")
            .trim()

    private fun parseFoodInsight(content: String, foodName: String): FoodInsight {
        val obj = extractJsonObject(content)
        val default = fallbackFoodInsight(foodName)
        return FoodInsight(
            description = obj.optString("description", default.description),
            caloriesPer100 = obj.optDouble("calories_per_100", default.caloriesPer100).coerceAtLeast(0.0),
            carbsPer100 = obj.optDouble("carbs_per_100", default.carbsPer100).coerceAtLeast(0.0),
            proteinPer100 = obj.optDouble("protein_per_100", default.proteinPer100).coerceAtLeast(0.0),
            fatPer100 = obj.optDouble("fat_per_100", default.fatPer100).coerceAtLeast(0.0),
            recommendation = obj.optString("recommendation", default.recommendation),
            defaultUnit = obj.optString("default_unit", default.defaultUnit).normalizeUnit()
        )
    }

    private fun parseFoodVisionInsight(content: String, fallbackName: String): FoodVisionInsight {
        val obj = extractJsonObject(content)
        val default = fallbackFoodInsight(fallbackName)
        return FoodVisionInsight(
            foodName = obj.optString("food_name", fallbackName).ifBlank { fallbackName },
            confidence = obj.optDouble("confidence", 0.0).coerceIn(0.0, 1.0),
            description = obj.optString("description", default.description),
            caloriesPer100 = obj.optDouble("calories_per_100", default.caloriesPer100).coerceAtLeast(0.0),
            carbsPer100 = obj.optDouble("carbs_per_100", default.carbsPer100).coerceAtLeast(0.0),
            proteinPer100 = obj.optDouble("protein_per_100", default.proteinPer100).coerceAtLeast(0.0),
            fatPer100 = obj.optDouble("fat_per_100", default.fatPer100).coerceAtLeast(0.0),
            recommendation = obj.optString("recommendation", default.recommendation),
            defaultUnit = obj.optString("default_unit", default.defaultUnit).normalizeUnit()
        )
    }

    private fun parseFootVisionInsight(content: String, localResult: FootDetectionResult): FootVisionInsight {
        val obj = extractJsonObject(content)
        val label = obj.optString("label", localResult.label).normalizeFootLabel()
        return FootVisionInsight(
            label = label,
            displayName = obj.optString("display_name", localResult.displayName).ifBlank { localResult.displayName },
            riskLevel = obj.optString("risk_level", localResult.riskLevel).normalizeRiskLevel(),
            confidence = obj.optDouble("confidence", localResult.confidence.toDouble()).coerceIn(0.0, 1.0),
            summary = obj.optString("summary", localResult.summary).ifBlank { localResult.summary },
            advice = obj.optStringArray("advice").ifEmpty { localResult.advice }
        )
    }

    private fun parseWeeklyDietPlan(content: String): WeeklyDietPlan {
        val obj = extractJsonObject(content)
        val daysArray = obj.optJSONArray("days") ?: JSONArray().put(obj)
        val parsed = (0 until daysArray.length()).mapNotNull { index ->
            val dayObj = daysArray.optJSONObject(index) ?: return@mapNotNull null
            parseDietPlan(dayObj, weekDays.getOrElse(index) { "Dia ${index + 1}" })
        }
        val merged = mergeWeekDays(parsed)
        return WeeklyDietPlan(days = merged, rawText = content)
    }

    private fun mergeWeekDays(parsed: List<DietPlan>): List<DietPlan> =
        weekDays.map { day ->
            parsed.firstOrNull { it.day.equals(day, ignoreCase = true) } ?: fallbackDietPlan(day)
        }

    private fun parseDietPlan(obj: JSONObject, fallbackDay: String): DietPlan {
        val day = obj.optString("day", fallbackDay).ifBlank { fallbackDay }
        val mealsArray = obj.optJSONArray("meals") ?: JSONArray()
        val meals = (0 until mealsArray.length()).mapNotNull { index ->
            val item = mealsArray.optJSONObject(index) ?: return@mapNotNull null
            val foods = item.optJSONArray("items") ?: JSONArray()
            DietMeal(
                name = item.optString("name", "Comida"),
                time = item.optString("time", ""),
                items = (0 until foods.length()).mapNotNull { foodIndex ->
                    val foodObject = foods.optJSONObject(foodIndex)
                    when {
                        foodObject != null -> DietItem(
                            food = foodObject.optString("food", "Alimento"),
                            portion = foodObject.optString("portion", ""),
                            unit = foodObject.optString("unit", "")
                        )
                        foods.optString(foodIndex).isNotBlank() -> DietItem(
                            food = foods.optString(foodIndex),
                            portion = "",
                            unit = ""
                        )
                        else -> null
                    }
                },
                reason = item.optString("reason", "")
            )
        }
        val fallback = fallbackDietPlan(day)
        return DietPlan(
            day = day,
            title = obj.optString("title", fallback.title),
            summary = obj.optString("summary", fallback.summary),
            calories = obj.optString("calories", fallback.calories),
            focus = obj.optString("focus", fallback.focus),
            meals = meals.ifEmpty { fallback.meals },
            recommendations = obj.optStringArray("recommendations").ifEmpty { fallback.recommendations },
            warnings = obj.optStringArray("warnings").ifEmpty { fallback.warnings },
            rawText = obj.toString()
        )
    }

    private fun extractJsonObject(content: String): JSONObject {
        val text = content.replace("```json", "```")
        val fenced = if (text.contains("```")) {
            text.substringAfter("```").substringBeforeLast("```")
        } else {
            text
        }
        val start = fenced.indexOf('{')
        val end = fenced.lastIndexOf('}')
        val jsonText = if (start >= 0 && end > start) fenced.substring(start, end + 1) else fenced
        return JSONObject(jsonText.trim())
    }

    private fun JSONObject.optStringArray(name: String): List<String> {
        val array = optJSONArray(name) ?: return emptyList()
        return (0 until array.length()).mapNotNull { index ->
            array.optString(index).takeIf { it.isNotBlank() }
        }
    }

    private fun String.normalizeUnit(): String =
        if (trim().lowercase().startsWith("ml")) "ml" else "g"

    private fun String.normalizeFootLabel(): String = when (trim().lowercase()) {
        "piel_normal", "normal", "piel normal", "sin alarma", "sin señales", "sin señales" -> "piel_normal"
        "grade_1", "grado_1", "grado 1", "1" -> "grade_1"
        "grade_2", "grado_2", "grado 2", "2" -> "grade_2"
        "grade_3", "grado_3", "grado 3", "3" -> "grade_3"
        "grade_4", "grado_4", "grado 4", "4" -> "grade_4"
        "no_valido", "no valido", "imagen no valida", "imagen no válida", "invalid" -> "no_valido"
        else -> "no_valido"
    }

    private fun String.normalizeRiskLevel(): String = when (trim().lowercase()) {
        "low", "bajo", "estable" -> "low"
        "medium", "medio", "vigilancia" -> "medium"
        "high", "alto", "revisión recomendada", "revisión recomendada" -> "high"
        "critical", "critico", "crítico", "atencion prioritaria", "atención prioritaria" -> "critical"
        "invalid", "no_valido", "no valido" -> "invalid"
        else -> "invalid"
    }

    private fun ensureApiKey() {
        if (apiKeys.isEmpty()) {
            throw IllegalStateException("Falta configurar la API key de Groq.")
        }
    }

    private fun parseApiKeys(rawKeys: String): List<String> =
        rawKeys
            .split(',', ';', '\n', '\r', '\t', ' ')
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()

    private fun assistantSystemPrompt(healthContext: String): String = """
        Eres el asistente de salud de GLUKO para personas con diabetes.
        Usa todos los datos disponibles de la app para dar recomendaciones prácticas y personalizadas.
        Si existen notas de dieta u objetivos personales del usuario, tómalos en cuenta al hablar de alimentación, peso, IMC o hábitos.
        Responde en español claro, cercano y breve. No diagnostiques ni sustituyas al médico.
        Si hay herida en pie, secreción, mal olor, fiebre, dolor intenso, glucosa mayor a 300 mg/dL,
        presión igual o mayor a 180/120, dolor de pecho, confusión o falta de aire, recomienda atención médica urgente.

        Datos del usuario:
        $healthContext
    """.trimIndent()

    private fun foodSystemPrompt(): String = """
        Eres un analista nutricional de GLUKO para personas con diabetes.
        Recibes un alimento detectado por un modelo local y datos del usuario.
        Da valores aproximados por 100 g o 100 ml según corresponda. Si la confianza del modelo es baja, dilo con cautela en la descripción.
        Evita diagnósticos y recomendaciones médicas absolutas.
        Responde solo JSON válido, sin markdown, con este esquema exacto:
        {
          "description":"string breve",
          "calories_per_100":130,
          "carbs_per_100":28,
          "protein_per_100":3,
          "fat_per_100":1,
          "recommendation":"string breve orientado a diabetes",
          "default_unit":"g"
        }
    """.trimIndent()

    private fun visionFoodPrompt(candidatesText: String, healthContext: String): String = """
        Analiza exclusivamente el alimento visible en la imagen recortada.
        El modelo local dio estos candidatos; usalos como pista, pero si la imagen muestra otra cosa, prioriza la imagen:
        $candidatesText

        Datos recientes de GLUKO:
        $healthContext

        Identifica el alimento o platillo principal en español claro. Si no puedes saberlo, usa un nombre prudente como "Platillo no identificado" y baja la confianza.
        Da valores nutricionales aproximados por 100 g o 100 ml según corresponda y una recomendación breve para diabetes.
        Responde solo JSON válido, sin markdown, con este esquema exacto:
        {
          "food_name":"string",
          "confidence":0.0,
          "description":"string breve",
          "calories_per_100":130,
          "carbs_per_100":28,
          "protein_per_100":3,
          "fat_per_100":1,
          "recommendation":"string breve orientado a diabetes",
          "default_unit":"g"
        }
    """.trimIndent()

    private fun footVisionPrompt(localResult: FootDetectionResult, healthContext: String): String = """
        Analiza exclusivamente la imagen recortada de una posible lesión en pie diabético.
        No diagnostiques ni sustituyas a un médico. Da una clasificación visual orientativa y conservadora.

        Resultado del modelo local entrenado:
        - label: ${localResult.label}
        - nombre: ${localResult.displayName}
        - riesgo: ${localResult.riskLevel}
        - confianza: ${(localResult.confidence * 100).toInt()}%
        - resumen: ${localResult.summary}

        Datos recientes de GLUKO:
        $healthContext

        Debes elegir exactamente uno de estos labels:
        - piel_normal: piel sin herida visible ni alarma clara.
        - grade_1: lesión superficial o cambio leve.
        - grade_2: ulcera/herida visible de mayor profundidad superficial.
        - grade_3: lesión profunda, posible compromiso serio.
        - grade_4: señales severas como tejido oscuro/necrosis, infección evidente o alto riesgo.
        - no_valido: imagen borrosa, sin pie/herida clara, mala iluminación o recorte insuficiente.

        Si dudas entre dos grados, elige el de mayor vigilancia. Si hay color negro/morado, secreción, mal olor visible, inflamación marcada o tejido profundo, prioriza high/critical.
        Responde solo JSON válido, sin markdown, con este esquema exacto:
        {
          "label":"grade_2",
          "display_name":"Ulcera compatible con grado 2",
          "risk_level":"high",
          "confidence":0.0,
          "summary":"string breve",
          "advice":["string","string","string"]
        }
    """.trimIndent()

    private fun weeklyDietSystemPrompt(): String = """
        Eres un nutricionista clínico dentro de GLUKO. Genera un menú semanal orientativo para diabetes usando todos los registros disponibles.
        No sustituyes una consulta médica. Evita promesas de curación. Considera glucosa, presión, alimentos detectados, pie diabético y patrones recientes.
        Usa especialmente los datos del día, glucosa más reciente, peso, IMC estimado y notas del usuario.
        Si el usuario quiere bajar de peso, propón un déficit moderado, sostenible y con suficiente proteína/fibra; nunca dietas extremas.
        Debes crear 7 días: Lunes, Martes, Miércoles, Jueves, Viernes, Sábado y Domingo.
        Cada día incluye siempre 5 tiempos: Desayuno, Colación mañana, Comida, Colación tarde y Cena.
        Cada alimento debe traer porción específica y unidad: g, ml, pieza, taza, cucharada o rebanada.
        Ajusta porciones para control glucémico y evita azúcares simples.
        Responde solo JSON válido, sin markdown, con este esquema exacto:
        {
          "days": [
            {
              "day": "Lunes",
              "title": "string",
              "summary": "string",
              "calories": "string",
              "focus": "string",
              "meals": [
                {
                  "name":"Desayuno",
                  "time":"07:30",
                  "items":[
                    {"food":"Avena natural","portion":"40","unit":"g"}
                  ],
                  "reason":"string"
                }
              ],
              "recommendations": ["string"],
              "warnings": ["string"]
            }
          ]
        }
    """.trimIndent()

    private fun dayDietSystemPrompt(day: String): String = """
        Eres un nutricionista clínico dentro de GLUKO. Genera solo el menú de $day para una persona con diabetes.
        Usa todos los registros disponibles, con especial atención a glucosa del día, peso, IMC y notas del usuario.
        Si el objetivo es bajar de peso, hazlo de forma moderada, sostenible y con porciones realistas.
        Incluye 5 tiempos: Desayuno, Colación mañana, Comida, Colación tarde y Cena.
        Cada alimento debe traer porción específica y unidad: g, ml, pieza, taza, cucharada o rebanada.
        Responde solo JSON válido, sin markdown, con este esquema exacto:
        {
          "day": "$day",
          "title": "string",
          "summary": "string",
          "calories": "string",
          "focus": "string",
          "meals": [
            {
              "name":"Desayuno",
              "time":"07:30",
              "items":[{"food":"Avena natural","portion":"40","unit":"g"}],
              "reason":"string"
            }
          ],
          "recommendations": ["string"],
          "warnings": ["string"]
        }
    """.trimIndent()

    fun fallbackAssistantReply(message: String): String =
        "No pude conectar con Groq en este momento, pero puedo orientarte con tus registros locales. " +
            "Para \"$message\": revisa tus últimos valores, mantente hidratado, evita azúcares simples y busca atención médica si hay herida en el pie, fiebre, dolor intenso, glucosa mayor a 300 mg/dL o presión mayor a 180/120."

    fun fallbackFoodInsight(foodName: String): FoodInsight {
        val lower = foodName.lowercase()
        val unit = if (listOf("jugo", "leche", "sopa", "caldo", "bebida", "agua").any { lower.contains(it) }) "ml" else "g"
        val calories = when {
            lower.contains("arroz") -> 130.0
            lower.contains("tortilla") -> 220.0
            lower.contains("manzana") -> 52.0
            lower.contains("pollo") -> 165.0
            lower.contains("huevo") -> 155.0
            lower.contains("leche") -> 60.0
            lower.contains("sopa") -> 45.0
            else -> 120.0
        }
        val carbs = when {
            lower.contains("arroz") -> 28.0
            lower.contains("tortilla") -> 45.0
            lower.contains("manzana") -> 14.0
            lower.contains("pollo") || lower.contains("huevo") -> 1.0
            else -> 15.0
        }
        return FoodInsight(
            description = "$foodName detectado. Los valores son aproximados y dependen de preparación, aceites y acompañamientos.",
            caloriesPer100 = calories,
            carbsPer100 = carbs,
            proteinPer100 = if (lower.contains("pollo") || lower.contains("huevo")) 20.0 else 4.0,
            fatPer100 = if (lower.contains("pollo") || lower.contains("huevo")) 8.0 else 2.0,
            recommendation = "Mide la porción, acompaña con verduras y evita bebidas azucaradas para reducir picos de glucosa.",
            defaultUnit = unit
        )
    }

    fun fallbackWeeklyDietPlan(): WeeklyDietPlan =
        WeeklyDietPlan(days = weekDays.map { fallbackDietPlan(it) })

    fun fallbackDietPlan(day: String = "Hoy"): DietPlan = DietPlan(
        day = day,
        title = "Menú GLUKO para $day",
        summary = "Plan base para mantener glucosa estable mientras se sincroniza la recomendación de IA.",
        calories = "1500-1800 kcal",
        focus = "Bajo índice glucémico",
        meals = listOf(
            DietMeal(
                "Desayuno",
                "07:30",
                listOf(DietItem("Avena natural", "40", "g"), DietItem("Yogur natural sin azúcar", "180", "ml"), DietItem("Frutos rojos", "60", "g")),
                "Fibra y proteína para evitar picos de glucosa."
            ),
            DietMeal(
                "Colación mañana",
                "10:30",
                listOf(DietItem("Jicama o pepino", "150", "g"), DietItem("Almendras", "12", "piezas")),
                "Saciedad sin exceso de carbohidratos."
            ),
            DietMeal(
                "Comida",
                "14:00",
                listOf(DietItem("Pollo o pescado a la plancha", "130", "g"), DietItem("Ensalada mixta", "250", "g"), DietItem("Frijoles o arroz integral", "90", "g")),
                "Balance de proteína, fibra y carbohidrato medido."
            ),
            DietMeal(
                "Colación tarde",
                "17:30",
                listOf(DietItem("Manzana chica", "1", "pieza"), DietItem("Crema de cacahuate natural", "1", "cucharada")),
                "Colación medida para controlar hambre antes de la cena."
            ),
            DietMeal(
                "Cena",
                "19:30",
                listOf(DietItem("Sopa de verduras", "300", "ml"), DietItem("Queso panela o huevo", "80", "g"), DietItem("Aguacate", "40", "g")),
                "Cena ligera para estabilidad nocturna."
            )
        ),
        recommendations = listOf(
            "Mide porciones de carbohidratos y acompáñalos con verduras.",
            "Prefiere agua simple y evita bebidas azucaradas.",
            "Registra glucosa antes y dos horas después de comidas nuevas."
        ),
        warnings = listOf(
            "Consulta a tu médico o nutriólogo antes de cambios grandes si usas insulina.",
            "Si hay herida en el pie, prioriza valoración médica."
        )
    )
}
