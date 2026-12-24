package com.financas.app.domain

import com.financas.app.domain.usecase.HomeTargetResolver
import com.financas.app.domain.usecase.TreemapItem
import com.financas.app.domain.usecase.TreemapLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TreemapLayoutTest {

    private val month = listOf(
        TreemapItem("a", 61200L), TreemapItem("b", 31840L), TreemapItem("c", 14800L),
        TreemapItem("d", 14200L), TreemapItem("e", 9600L), TreemapItem("f", 7000L)
    )

    @Test
    fun `area e proporcional ao valor`() {
        val rects = TreemapLayout.layout(month, 358f, 318f)
        val total = month.sumOf { it.valueCents }
        assertEquals(month.size, rects.size)
        rects.forEach {
            assertEquals(it.valueCents.toDouble() / total, (it.width * it.height) / (358.0 * 318.0), 0.001)
        }
    }

    @Test
    fun `blocos ficam dentro da area e nao se sobrepoem`() {
        val rects = TreemapLayout.layout(month, 358f, 318f)
        rects.forEach {
            assertTrue(it.left >= -0.01f && it.top >= -0.01f)
            assertTrue(it.left + it.width <= 358.01f && it.top + it.height <= 318.01f)
        }
        rects.forEachIndexed { i, a ->
            rects.drop(i + 1).forEach { b ->
                val overlapX = minOf(a.left + a.width, b.left + b.width) - maxOf(a.left, b.left)
                val overlapY = minOf(a.top + a.height, b.top + b.height) - maxOf(a.top, b.top)
                assertTrue(overlapX <= 0.01f || overlapY <= 0.01f)
            }
        }
    }

    @Test
    fun `sem valores positivos ou sem area nao ha blocos`() {
        assertTrue(TreemapLayout.layout(listOf(TreemapItem("a", 0L), TreemapItem("b", -5L)), 100f, 100f).isEmpty())
        assertTrue(TreemapLayout.layout(month, 0f, 100f).isEmpty())
        assertTrue(TreemapLayout.layout(month, 100f, 0f).isEmpty())
    }

    @Test
    fun `um so valor ocupa tudo`() {
        val rect = TreemapLayout.layout(listOf(TreemapItem("a", 10L)), 100f, 300f).single()
        assertEquals(100f, rect.width, 0.01f)
        assertEquals(300f, rect.height, 0.01f)
    }

    @Test
    fun `agrupar junta o excesso e conserva o total`() {
        val grouped = TreemapLayout.group(month, 4)
        assertEquals(listOf("a", "b", "c", null), grouped.map { it.key })
        assertEquals(month.sumOf { it.valueCents }, grouped.sumOf { it.valueCents })
    }

    @Test
    fun `agrupar junta os muito pequenos mas nunca um sozinho`() {
        val items = listOf(TreemapItem("a", 1000L), TreemapItem("b", 10L), TreemapItem("c", 5L))
        assertEquals(listOf("a", null), TreemapLayout.group(items, 6, 0.04).map { it.key })
        assertEquals(listOf("a", "b"), TreemapLayout.group(items.take(2), 6, 0.04).map { it.key })
        assertEquals(month, TreemapLayout.group(month, 6))
        assertTrue(TreemapLayout.group(emptyList<TreemapItem<String>>(), 6).isEmpty())
    }

    @Test
    fun `meta do inicio nunca e inventada`() {
        assertEquals(180000L, HomeTargetResolver.targetCents(180000L, 245000L))
        assertEquals(245000L, HomeTargetResolver.targetCents(0L, 245000L))
        assertNull(HomeTargetResolver.targetCents(0L, 0L))
    }
}
