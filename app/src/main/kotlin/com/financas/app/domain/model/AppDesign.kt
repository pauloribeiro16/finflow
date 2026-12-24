package com.financas.app.domain.model

enum class AppDesign {
    BLOCKS,
    CLASSIC,
    STATEMENT,
    LEVEL;

    companion object {
        val DEFAULT = BLOCKS

        fun fromKey(key: String?): AppDesign = entries.firstOrNull { it.name == key } ?: DEFAULT
    }
}
