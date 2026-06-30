package com.citrus.gluko.ml

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.util.Log
import androidx.exifinterface.media.ExifInterface
import com.citrus.gluko.data.FootDetectionResult
import com.citrus.gluko.data.nowLabel
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import kotlin.math.exp
import kotlin.math.roundToInt

object FootWoundGuide {
    const val WIDTH_FRACTION = 0.78f
    const val ASPECT_RATIO = 1.0f
}

class FootWoundDetector(private val context: Context) {
    private companion object {
        const val TAG = "FootWoundDetector"
    }

    private val labels: List<String> by lazy {
        context.assets.open("labels.txt").bufferedReader().useLines { lines ->
            lines.map { it.trim() }.filter { it.isNotBlank() }.toList()
        }
    }

    private val interpreter: Interpreter by lazy {
        Interpreter(loadModel(), Interpreter.Options().setNumThreads(4))
    }

    fun analyze(bitmap: Bitmap, previewWidth: Int = 0, previewHeight: Int = 0): FootDetectionResult {
        val focused = cropGuideArea(bitmap, previewWidth, previewHeight)
        return analyzeFocused(focused)
    }

    fun cropGuideBitmap(bitmap: Bitmap, previewWidth: Int = 0, previewHeight: Int = 0): Bitmap =
        cropGuideArea(bitmap, previewWidth, previewHeight)

    fun analyzeFocused(bitmap: Bitmap): FootDetectionResult {
        val inputTensor = interpreter.getInputTensor(0)
        val inputShape = inputTensor.shape()
        val isNchw = inputShape.size == 4 && inputShape[1] <= 4 && inputShape[3] > 4
        val height = if (isNchw) inputShape[2] else inputShape.getOrElse(1) { 224 }
        val width = if (isNchw) inputShape[3] else inputShape.getOrElse(2) { 224 }
        val channels = if (isNchw) inputShape[1] else inputShape.getOrElse(3) { 3 }
        val resized = Bitmap.createScaledBitmap(bitmap, width, height, true)
        val inputBuffer = buildInputBuffer(resized, inputTensor.dataType(), channels, isNchw)

        val outputTensor = interpreter.getOutputTensor(0)
        val outputSize = outputTensor.shape().fold(1) { acc, value -> acc * value }
        val outputBuffer = ByteBuffer
            .allocateDirect(outputSize * bytesPerValue(outputTensor.dataType()))
            .order(ByteOrder.nativeOrder())

        interpreter.run(inputBuffer, outputBuffer)
        val scores = normalizeScores(readOutput(outputBuffer, outputTensor.dataType(), outputSize))
        val bestIndex = scores.indices.maxByOrNull { scores[it] } ?: 0
        val confidence = scores.getOrElse(bestIndex) { 0f }
        val label = labels.getOrElse(bestIndex) { "no_valido" }
        Log.d(TAG, labels.zip(scores.toList()).joinToString { (name, score) -> "$name=${"%.3f".format(score)}" })

        return resultFromLabel(label = label, confidence = confidence)
    }

    fun decodePhoto(path: String): Bitmap {
        val bitmap = BitmapFactory.decodeFile(path) ?: error("Imagen no válida")
        val orientation = runCatching { ExifInterface(path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL) }
            .getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        val rotation = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (rotation == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(rotation) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun buildInputBuffer(bitmap: Bitmap, type: DataType, channels: Int, isNchw: Boolean): ByteBuffer {
        val bytes = bitmap.width * bitmap.height * channels * bytesPerValue(type)
        val buffer = ByteBuffer.allocateDirect(bytes).order(ByteOrder.nativeOrder())
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)

        if (isNchw) {
            repeat(channels) { channel ->
                pixels.forEach { pixel -> putChannel(buffer, type, pixel, channel) }
            }
        } else {
            pixels.forEach { pixel ->
                repeat(channels) { channel -> putChannel(buffer, type, pixel, channel) }
            }
        }
        buffer.rewind()
        return buffer
    }

    private fun putChannel(buffer: ByteBuffer, type: DataType, pixel: Int, channel: Int) {
        val raw = when (channel) {
            0 -> (pixel shr 16) and 0xFF
            1 -> (pixel shr 8) and 0xFF
            2 -> pixel and 0xFF
            else -> {
                val r = (pixel shr 16) and 0xFF
                val g = (pixel shr 8) and 0xFF
                val b = pixel and 0xFF
                ((r + g + b) / 3f).roundToInt()
            }
        }
        when (type) {
            DataType.FLOAT32 -> buffer.putFloat(raw.toFloat())
            DataType.UINT8 -> buffer.put(raw.coerceIn(0, 255).toByte())
            DataType.INT8 -> buffer.put((raw - 128).coerceIn(-128, 127).toByte())
            else -> buffer.putFloat(raw.toFloat())
        }
    }

    private fun readOutput(buffer: ByteBuffer, type: DataType, size: Int): FloatArray {
        buffer.rewind()
        return FloatArray(size) {
            when (type) {
                DataType.FLOAT32 -> buffer.float
                DataType.UINT8 -> (buffer.get().toInt() and 0xFF) / 255f
                DataType.INT8 -> (buffer.get().toInt() + 128) / 255f
                else -> buffer.float
            }
        }
    }

    private fun normalizeScores(raw: FloatArray): FloatArray {
        if (raw.isEmpty()) return raw
        val sum = raw.sum()
        val alreadyProbability = raw.all { it in 0f..1f } && sum in 0.8f..1.2f
        if (alreadyProbability) return raw

        val max = raw.maxOrNull() ?: 0f
        val expValues = raw.map { exp((it - max).toDouble()) }
        val expSum = expValues.sum().takeIf { it > 0.0 } ?: 1.0
        return expValues.map { (it / expSum).toFloat() }.toFloatArray()
    }

    private fun cropGuideArea(bitmap: Bitmap, previewWidth: Int, previewHeight: Int): Bitmap {
        val hasPreviewSize = previewWidth > 0 && previewHeight > 0
        val (left, top, cropWidth, cropHeight) = if (hasPreviewSize) {
            val scale = maxOf(previewWidth / bitmap.width.toFloat(), previewHeight / bitmap.height.toFloat())
            val displayedWidth = bitmap.width * scale
            val displayedHeight = bitmap.height * scale
            val horizontalCrop = (displayedWidth - previewWidth) / 2f
            val verticalCrop = (displayedHeight - previewHeight) / 2f
            val guideWidth = previewWidth * FootWoundGuide.WIDTH_FRACTION
            val guideHeight = guideWidth / FootWoundGuide.ASPECT_RATIO
            val guideLeft = (previewWidth - guideWidth) / 2f
            val guideTop = (previewHeight - guideHeight) / 2f

            val bitmapLeft = ((guideLeft + horizontalCrop) / scale).roundToInt()
            val bitmapTop = ((guideTop + verticalCrop) / scale).roundToInt()
            val bitmapWidth = (guideWidth / scale).roundToInt()
            val bitmapHeight = (guideHeight / scale).roundToInt()

            listOf(bitmapLeft, bitmapTop, bitmapWidth, bitmapHeight)
        } else {
            val fallbackWidth = (bitmap.width * FootWoundGuide.WIDTH_FRACTION).roundToInt()
            val fallbackHeight = (fallbackWidth / FootWoundGuide.ASPECT_RATIO).roundToInt()
            listOf((bitmap.width - fallbackWidth) / 2, (bitmap.height - fallbackHeight) / 2, fallbackWidth, fallbackHeight)
        }

        val safeLeft = left.coerceIn(0, bitmap.width - 1)
        val safeTop = top.coerceIn(0, bitmap.height - 1)
        val safeWidth = cropWidth.coerceAtLeast(1).coerceAtMost(bitmap.width - safeLeft)
        val safeHeight = cropHeight.coerceAtLeast(1).coerceAtMost(bitmap.height - safeTop)
        Log.d(TAG, "crop left=$safeLeft top=$safeTop width=$safeWidth height=$safeHeight bitmap=${bitmap.width}x${bitmap.height} preview=${previewWidth}x${previewHeight}")
        return Bitmap.createBitmap(bitmap, safeLeft, safeTop, safeWidth, safeHeight)
    }

    fun resultFromLabel(
        label: String,
        confidence: Float,
        displayNameOverride: String? = null,
        riskLevelOverride: String? = null,
        summaryOverride: String? = null,
        adviceOverride: List<String>? = null
    ): FootDetectionResult {
        val safeLabel = if (label == "no_valido") "no_valido" else label
        val (displayName, riskLevel, summary, advice) = when (safeLabel) {
            "piel_normal" -> Quad(
                "Piel sin señales visibles de alarma",
                "low",
                "No se observan rasgos visuales relevantes en el área enfocada.",
                listOf("Mantén revisión diaria del pie.", "Usa calzado amplio y seco.", "Repite la revisión si aparece dolor, cambio de color o herida.")
            )
            "grade_1" -> Quad(
                "Lesion superficial compatible con grado 1",
                "medium",
                "La imagen sugiere una lesión superficial que requiere vigilancia cercana.",
                listOf("Limpia suavemente con agua y jabon neutro.", "Cubre la zona con gasa limpia.", "Revisa de nuevo en 24-48 horas o consulta si aumenta el dolor.")
            )
            "grade_2" -> Quad(
                "Ulcera compatible con grado 2",
                "high",
                "Se detectan señales que pueden requerir valoración médica.",
                listOf("Evita apoyar peso sobre la zona.", "No apliques remedios caseros.", "Agenda valoración médica lo antes posible.")
            )
            "grade_3" -> Quad(
                "Lesion profunda compatible con grado 3",
                "high",
                "La imagen muestra rasgos de mayor riesgo y necesita seguimiento profesional.",
                listOf("Busca valoración médica prioritaria.", "Mantén la herida cubierta y limpia.", "Acude antes si hay secreción, mal olor, fiebre o dolor intenso.")
            )
            "grade_4" -> Quad(
                "Señales severas compatibles con grado 4",
                "critical",
                "El modelo detectó señales visuales de riesgo alto.",
                listOf("Busca atención médica hoy.", "No camines descalzo ni presiones la herida.", "Si hay fiebre, mal olor o color negro/morado, acude a urgencias.")
            )
            else -> Quad(
                "Imagen no válida para análisis",
                "invalid",
                "La herida no se aprecia con suficiente claridad dentro del recuadro.",
                listOf("Toma otra foto con mas luz.", "Centra solo la herida dentro del recuadro.", "Evita sombras, movimiento y acercamientos borrosos.")
            )
        }

        return FootDetectionResult(
            label = safeLabel,
            displayName = displayNameOverride?.takeIf { it.isNotBlank() } ?: displayName,
            riskLevel = riskLevelOverride?.takeIf { it.isNotBlank() } ?: riskLevel,
            confidence = confidence,
            summary = summaryOverride?.takeIf { it.isNotBlank() } ?: summary,
            advice = adviceOverride?.takeIf { it.isNotEmpty() } ?: advice,
            timestamp = nowLabel()
        )
    }

    private fun loadModel(): MappedByteBuffer {
        val modelName = runCatching {
            context.assets.openFd("modelo_pie_diabetico_float16.tflite").close()
            "modelo_pie_diabetico_float16.tflite"
        }.getOrElse { "modelo_pie_diabetico.tflite" }

        context.assets.openFd(modelName).use { descriptor ->
            FileInputStream(descriptor.fileDescriptor).use { input ->
                return input.channel.map(FileChannel.MapMode.READ_ONLY, descriptor.startOffset, descriptor.declaredLength)
            }
        }
    }

    private fun bytesPerValue(type: DataType): Int = when (type) {
        DataType.FLOAT32 -> 4
        DataType.UINT8, DataType.INT8 -> 1
        else -> 4
    }

    private data class Quad(
        val displayName: String,
        val riskLevel: String,
        val summary: String,
        val advice: List<String>
    )
}
