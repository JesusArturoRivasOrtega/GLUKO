package com.citrus.gluko.ml

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.util.Log
import androidx.exifinterface.media.ExifInterface
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

data class FoodClassification(
    val label: String,
    val displayName: String,
    val confidence: Float,
    val candidates: List<FoodCandidate> = emptyList()
)

data class FoodCandidate(
    val label: String,
    val displayName: String,
    val confidence: Float
)

object FoodGuide {
    const val WIDTH_FRACTION = 0.82f
    const val ASPECT_RATIO = 1.0f
}

class FoodClassifier(private val context: Context) {
    private companion object {
        const val TAG = "FoodClassifier"
    }

    private val labels: List<String> by lazy {
        context.assets.open("food_labels.txt").bufferedReader().useLines { lines ->
            lines.map { it.trim().trim('"') }.filter { it.isNotBlank() }.toList()
        }
    }

    private val interpreter: Interpreter by lazy {
        Interpreter(loadModel(), Interpreter.Options().setNumThreads(4))
    }

    fun classify(bitmap: Bitmap, previewWidth: Int = 0, previewHeight: Int = 0): FoodClassification {
        val focused = cropGuideArea(bitmap, previewWidth, previewHeight)
        return classifyFocused(focused)
    }

    fun cropGuideBitmap(bitmap: Bitmap, previewWidth: Int = 0, previewHeight: Int = 0): Bitmap =
        cropGuideArea(bitmap, previewWidth, previewHeight)

    fun classifyFocused(bitmap: Bitmap): FoodClassification {
        val inputTensor = interpreter.getInputTensor(0)
        val shape = inputTensor.shape()
        val height = shape.getOrElse(1) { 192 }
        val width = shape.getOrElse(2) { 192 }
        val resized = Bitmap.createScaledBitmap(bitmap, width, height, true)
        val inputBuffer = buildInputBuffer(resized, inputTensor.dataType())

        val outputTensor = interpreter.getOutputTensor(0)
        val outputSize = outputTensor.shape().fold(1) { acc, value -> acc * value }
        val outputBuffer = ByteBuffer
            .allocateDirect(outputSize * bytesPerValue(outputTensor.dataType()))
            .order(ByteOrder.nativeOrder())

        interpreter.run(inputBuffer, outputBuffer)
        val outputQuantization = outputTensor.quantizationParams()
        val scores = readOutput(
            buffer = outputBuffer,
            type = outputTensor.dataType(),
            size = outputSize,
            scale = outputQuantization.scale,
            zeroPoint = outputQuantization.zeroPoint
        )
        Log.d(TAG, "input=${width}x$height output=$outputSize labels=${labels.size}")
        val bestIndex = scores.indices
            .filter { labels.getOrNull(it).isUsableFoodLabel() }
            .maxByOrNull { scores[it] }
            ?: scores.indices
                .filter { labels.getOrNull(it) != "__background__" }
                .maxByOrNull { scores[it] }
            ?: 0
        val confidence = scores.getOrElse(bestIndex) { 0f }
        val label = labels.getOrElse(bestIndex) { "Alimento" }
        val candidates = topCandidates(scores)

        Log.d(TAG, candidates.joinToString { "${it.displayName}=${"%.3f".format(it.confidence)}" })
        return FoodClassification(
            label = label,
            displayName = label.cleanFoodLabel(),
            confidence = confidence,
            candidates = candidates
        )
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

    private fun buildInputBuffer(bitmap: Bitmap, type: DataType): ByteBuffer {
        val channels = 3
        val buffer = ByteBuffer
            .allocateDirect(bitmap.width * bitmap.height * channels * bytesPerValue(type))
            .order(ByteOrder.nativeOrder())
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        pixels.forEach { pixel ->
            val r = (pixel shr 16) and 0xFF
            val g = (pixel shr 8) and 0xFF
            val b = pixel and 0xFF
            when (type) {
                DataType.UINT8 -> {
                    buffer.put(r.toByte())
                    buffer.put(g.toByte())
                    buffer.put(b.toByte())
                }
                DataType.FLOAT32 -> {
                    buffer.putFloat(r.toFloat())
                    buffer.putFloat(g.toFloat())
                    buffer.putFloat(b.toFloat())
                }
                else -> {
                    buffer.put(r.toByte())
                    buffer.put(g.toByte())
                    buffer.put(b.toByte())
                }
            }
        }
        buffer.rewind()
        return buffer
    }

    private fun readOutput(
        buffer: ByteBuffer,
        type: DataType,
        size: Int,
        scale: Float,
        zeroPoint: Int
    ): FloatArray {
        buffer.rewind()
        return FloatArray(size) {
            when (type) {
                DataType.UINT8 -> ((buffer.get().toInt() and 0xFF) - zeroPoint) * scale
                DataType.FLOAT32 -> buffer.float
                DataType.INT8 -> (buffer.get().toInt() - zeroPoint) * scale
                else -> (buffer.get().toInt() and 0xFF) / 255f
            }
        }
    }

    private fun cropGuideArea(bitmap: Bitmap, previewWidth: Int, previewHeight: Int): Bitmap {
        val hasPreviewSize = previewWidth > 0 && previewHeight > 0
        val (left, top, cropWidth, cropHeight) = if (hasPreviewSize) {
            val scale = maxOf(previewWidth / bitmap.width.toFloat(), previewHeight / bitmap.height.toFloat())
            val displayedWidth = bitmap.width * scale
            val displayedHeight = bitmap.height * scale
            val horizontalCrop = (displayedWidth - previewWidth) / 2f
            val verticalCrop = (displayedHeight - previewHeight) / 2f
            val guideSize = previewWidth * FoodGuide.WIDTH_FRACTION
            val guideLeft = (previewWidth - guideSize) / 2f
            val guideTop = (previewHeight - guideSize) / 2f
            listOf(
                ((guideLeft + horizontalCrop) / scale).toInt(),
                ((guideTop + verticalCrop) / scale).toInt(),
                (guideSize / scale).toInt(),
                (guideSize / scale).toInt()
            )
        } else {
            val side = (minOf(bitmap.width, bitmap.height) * FoodGuide.WIDTH_FRACTION).toInt()
            listOf((bitmap.width - side) / 2, (bitmap.height - side) / 2, side, side)
        }
        val safeLeft = left.coerceIn(0, bitmap.width - 1)
        val safeTop = top.coerceIn(0, bitmap.height - 1)
        val safeWidth = cropWidth.coerceAtLeast(1).coerceAtMost(bitmap.width - safeLeft)
        val safeHeight = cropHeight.coerceAtLeast(1).coerceAtMost(bitmap.height - safeTop)
        Log.d(TAG, "crop left=$safeLeft top=$safeTop width=$safeWidth height=$safeHeight bitmap=${bitmap.width}x${bitmap.height} preview=${previewWidth}x${previewHeight}")
        return Bitmap.createBitmap(bitmap, safeLeft, safeTop, safeWidth, safeHeight)
    }

    private fun topCandidates(scores: FloatArray): List<FoodCandidate> =
        scores.indices
            .map { labels.getOrElse(it) { "class_$it" } to scores[it] }
            .filter { it.first.isUsableFoodLabel() }
            .sortedByDescending { it.second }
            .take(5)
            .map { (label, confidence) ->
                FoodCandidate(
                    label = label,
                    displayName = label.cleanFoodLabel(),
                    confidence = confidence
                )
            }

    private fun loadModel(): MappedByteBuffer {
        context.assets.openFd("food_model.tflite").use { descriptor ->
            FileInputStream(descriptor.fileDescriptor).use { input ->
                return input.channel.map(FileChannel.MapMode.READ_ONLY, descriptor.startOffset, descriptor.declaredLength)
            }
        }
    }

    private fun bytesPerValue(type: DataType): Int = when (type) {
        DataType.FLOAT32 -> 4
        DataType.UINT8, DataType.INT8 -> 1
        else -> 1
    }
}

private fun String.cleanFoodLabel(): String =
    replace('_', ' ')
        .replace(Regex("^/g/.*|^/m/.*"), "Alimento detectado")
        .trim()
        .ifBlank { "Alimento detectado" }

private fun String?.isUsableFoodLabel(): Boolean =
    !isNullOrBlank() &&
        this != "__background__" &&
        !startsWith("/g/") &&
        !startsWith("/m/")
