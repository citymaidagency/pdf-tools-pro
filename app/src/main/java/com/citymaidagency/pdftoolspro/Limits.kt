package com.citymaidagency.pdftoolspro

import java.io.InputStream
import java.io.OutputStream

const val MAX_INPUT = 256L * 1024 * 1024
const val MAX_PAGES = 10000

fun copyBounded(input: InputStream, output: OutputStream, limit: Long = MAX_INPUT,
                checkpoint: () -> Unit = {}): Long {
    val buffer = ByteArray(65536)
    var size = 0L
    while (true) {
        checkpoint()
        val read = input.read(buffer)
        if (read == -1) break
        require(read > 0 && size <= limit - read)
        output.write(buffer, 0, read)
        size += read
    }
    return size
}

fun parsePages(value: String, count: Int): List<Int> {
    require(count in 1..MAX_PAGES && value.length <= 50000)
    val out = ArrayList<Int>()
    for (part in value.splitToSequence(',')) {
        val range = part.trim().replace('–', '-').split('-', limit = 3)
        require(range.size <= 2)
        val start = range.first().trim().toInt()
        val end = range.last().trim().toInt()
        require(start in 1..count && end in start..count)
        require(end - start + 1 <= MAX_PAGES - out.size)
        for (i in start..end) out.add(i - 1)
    }
    return out
}

fun remaining(pages: List<Int>, count: Int): List<Int> {
    val remove = pages.toSet()
    return (0 until count).filterNot { it in remove }.also { require(it.isNotEmpty()) }
}

fun safeBase(raw: String): String {
    val name = raw.trim().replace(Regex("""[^\p{L}\p{M}\p{N} _()-]"""), "_")
        .take(55).trim()
    require(name.isNotEmpty() && name.any(Char::isLetterOrDigit))
    return name
}

enum class Quality(val jpeg: Int, val maxSide: Int) {
    HIGH(90, 2200), BALANCED(73, 1600), SMALL(48, 1100)
}

fun savedPercent(before: Long, after: Long): Int {
    require(before > 0 && after >= 0)
    return (100.0 * (before - after) / before).toInt().coerceIn(0, 100)
}

fun validateHeader(header: ByteArray): String {
    fun starts(vararg values: Int) = values.indices.all {
        it < header.size && (header[it].toInt() and 255) == values[it]
    }
    return when {
        starts(37, 80, 68, 70, 45) -> "pdf"
        starts(255, 216, 255) -> "jpg"
        starts(137, 80, 78, 71, 13, 10, 26, 10) -> "png"
        else -> throw IllegalArgumentException()
    }
}
