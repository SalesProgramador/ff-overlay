package com.fox.gameoverlay

import android.content.Context
import android.graphics.Bitmap
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import kotlin.math.roundToInt

data class Detection(
    val left: Float, val top: Float, val right: Float, val bottom: Float,
    val score: Float
) {
    val cx get() = (left + right) / 2f
    val cy get() = (top + bottom) / 2f
    val headX get() = cx
    val headY get() = top + (bottom - top) * Config.headOffset
}

class TFLiteHelper(context: Context) {
    private val interpreter: Interpreter
    private val inputSize = 300
    private var personIndex = 0
    init {
        interpreter = Interpreter(loadModelFile(context))
        loadLabelIndex(context)
    }
    private fun loadModelFile(context: Context): ByteBuffer {
        val fd = context.assets.openFd("detect.tflite")
        FileInputStream(fd.fileDescriptor).use { input ->
            return input.channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
        }
    }
    private fun loadLabelIndex(context: Context) {
        context.assets.open("labelmap.txt").bufferedReader().useLines { lines ->
            lines.forEachIndexed { index, line ->
                if (line.contains("person")) personIndex = index
            }
        }
    }
    fun detect(bitmap: Bitmap): List<Detection> {
        val resized = Bitmap.createScaledBitmap(bitmap, inputSize, inputSize, true)
        val input = ByteBuffer.allocateDirect(4 * inputSize * inputSize * 3)
        input.order(java.nio.ByteOrder.nativeOrder())
        val pixels = IntArray(inputSize * inputSize)
        resized.getPixels(pixels, 0, inputSize, 0, 0, inputSize, inputSize)
        for (p in pixels) {
            input.putFloat(((p shr 16 and 0xFF) - 127.5f) / 127.5f)
            input.putFloat(((p shr 8 and 0xFF) - 127.5f) / 127.5f)
            input.putFloat(((p and 0xFF) - 127.5f) / 127.5f)
        }
        input.rewind()
        val outputMap = HashMap<Int, Any>()
        val boxes = Array(1) { Array(10) { FloatArray(4) } }
        val classes = Array(1) { FloatArray(10) }
        val scores = Array(1) { FloatArray(10) }
        val count = FloatArray(1)
        outputMap[0] = boxes; outputMap[1] = classes
        outputMap[2] = scores; outputMap[3] = count
        interpreter.runForMultipleInputsOutputs(arrayOf(input), outputMap)
        val n = count[0].roundToInt().coerceIn(0, 10)
        val out = ArrayList<Detection>(n)
        for (i in 0 until n) {
            val score = scores[0][i]
            if (score < 0.45f) continue
            if (classes[0][i].toInt() != personIndex) continue
            val b = boxes[0][i]
            out.add(Detection(b[1] * bitmap.width, b[0] * bitmap.height,
                b[3] * bitmap.width, b[2] * bitmap.height, score))
        }
        return out
    }
}
