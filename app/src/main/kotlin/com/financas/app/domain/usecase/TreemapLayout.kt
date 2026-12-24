package com.financas.app.domain.usecase

data class TreemapItem<T>(val key: T?, val valueCents: Long)

data class TreemapRect<T>(
    val key: T?,
    val valueCents: Long,
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float
)

object TreemapLayout {

    fun <T> group(items: List<TreemapItem<T>>, maxItems: Int, minShare: Double = 0.0): List<TreemapItem<T>> {
        val sorted = items.filter { it.valueCents > 0L }.sortedByDescending { it.valueCents }
        val total = sorted.sumOf { it.valueCents }
        val limit = maxItems.coerceAtLeast(2)
        val large = sorted.filterIndexed { index, item ->
            index == 0 || item.valueCents.toDouble() / total >= minShare
        }
        val fitsAll = large.size == sorted.size && sorted.size <= limit
        val kept = if (fitsAll) sorted else large.take(limit - 1)
        val rest = sorted.drop(kept.size)
        return when (rest.size) {
            0 -> kept
            1 -> kept + rest
            else -> kept + TreemapItem(null, rest.sumOf { it.valueCents })
        }
    }

    fun <T> layout(items: List<TreemapItem<T>>, width: Float, height: Float): List<TreemapRect<T>> {
        val positive = items.filter { it.valueCents > 0L }
        if (positive.isEmpty() || width <= 0f || height <= 0f) return emptyList()
        val total = positive.sumOf { it.valueCents }.toDouble()
        val scale = width.toDouble() * height.toDouble() / total
        val result = mutableListOf<TreemapRect<T>>()
        var left = 0.0
        var top = 0.0
        var freeWidth = width.toDouble()
        var freeHeight = height.toDouble()
        var index = 0
        while (index < positive.size) {
            val vertical = freeWidth >= freeHeight * 0.9
            val side = if (vertical) freeHeight else freeWidth
            val row = mutableListOf(positive[index])
            while (index + row.size < positive.size) {
                val candidate = row + positive[index + row.size]
                if (worstRatio(candidate, side, scale) > worstRatio(row, side, scale)) break
                row += positive[index + row.size]
            }
            val rowArea = row.sumOf { it.valueCents } * scale
            val thickness = rowArea / side
            var offset = 0.0
            row.forEach { item ->
                val length = item.valueCents * scale / thickness
                result += if (vertical) {
                    TreemapRect(item.key, item.valueCents, left.toFloat(), (top + offset).toFloat(), thickness.toFloat(), length.toFloat())
                } else {
                    TreemapRect(item.key, item.valueCents, (left + offset).toFloat(), top.toFloat(), length.toFloat(), thickness.toFloat())
                }
                offset += length
            }
            if (vertical) {
                left += thickness
                freeWidth -= thickness
            } else {
                top += thickness
                freeHeight -= thickness
            }
            index += row.size
        }
        return result
    }

    private fun <T> worstRatio(row: List<TreemapItem<T>>, side: Double, scale: Double): Double {
        val thickness = row.sumOf { it.valueCents } * scale / side
        return row.maxOf { item ->
            val length = item.valueCents * scale / thickness
            maxOf(length / thickness, thickness / length)
        }
    }
}
