package com.bistu.allthebistu.data.notes

/**
 * 笔记纸张底纹样式。持久化为字符串，缺省/未知值统一回落到空白纸，保证旧笔记本 JSON 兼容。
 */
object NotePaperStyle {
    const val BLANK = "blank"
    const val LINED = "lined"
    const val DOTTED = "dotted"
    const val GRID = "grid"
    const val CUSTOM = "custom"

    /** 内置可选的底纹样式（导入的自定义纸张单独作为 CUSTOM 处理）。 */
    val PRESETS: List<String> = listOf(BLANK, LINED, DOTTED, GRID)

    fun normalize(raw: String?): String = when (raw?.trim()?.lowercase()) {
        LINED -> LINED
        DOTTED -> DOTTED
        GRID -> GRID
        CUSTOM -> CUSTOM
        else -> BLANK
    }

    fun label(style: String): String = when (normalize(style)) {
        LINED -> "横线"
        DOTTED -> "点阵"
        GRID -> "方格"
        CUSTOM -> "自定义"
        else -> "空白"
    }
}

/**
 * 纸张底色主题。颜色同时提供浅色/深色两套值，切换系统主题时不会出现浅色笔迹压在浅色纸上。
 */
object NotePaperTint {
    const val AUTO = "auto"
    const val WARM = "warm"
    const val CREAM = "cream"
    const val MINT = "mint"
    const val SKY = "sky"
    const val BLUSH = "blush"
    const val GRAPHITE = "graphite"

    val PRESETS: List<String> = listOf(AUTO, WARM, CREAM, MINT, SKY, BLUSH, GRAPHITE)

    fun normalize(raw: String?): String = when (raw?.trim()?.lowercase()) {
        WARM -> WARM
        CREAM -> CREAM
        MINT -> MINT
        SKY -> SKY
        BLUSH -> BLUSH
        GRAPHITE -> GRAPHITE
        else -> AUTO
    }

    fun label(tint: String): String = when (normalize(tint)) {
        WARM -> "暖白"
        CREAM -> "奶油"
        MINT -> "护眼"
        SKY -> "淡蓝"
        BLUSH -> "樱粉"
        GRAPHITE -> "雾灰"
        else -> "自动"
    }

    /** 纸张底色 ARGB（不透明）。 */
    fun paperArgb(tint: String, isDark: Boolean): Long = when (normalize(tint)) {
        WARM -> if (isDark) 0xFF221F1B else 0xFFFFFAF0
        CREAM -> if (isDark) 0xFF262218 else 0xFFFFF3D6
        MINT -> if (isDark) 0xFF17231B else 0xFFEAF6EC
        SKY -> if (isDark) 0xFF18212E else 0xFFEAF3FF
        BLUSH -> if (isDark) 0xFF261C21 else 0xFFFDEEF3
        GRAPHITE -> if (isDark) 0xFF222327 else 0xFFF3F4F6
        else -> if (isDark) 0xFF000000 else 0xFFFFFFFF
    }

    /** 纸张底纹线条/点阵颜色 ARGB，和底色保持可读对比但保持轻量。 */
    fun lineArgb(tint: String, isDark: Boolean): Long = when (normalize(tint)) {
        WARM -> if (isDark) 0xFF3D372D else 0xFFE4D9C5
        CREAM -> if (isDark) 0xFF453D2A else 0xFFE5D3A8
        MINT -> if (isDark) 0xFF2B3D31 else 0xFFBDD9C4
        SKY -> if (isDark) 0xFF2B3A50 else 0xFFBBD1EE
        BLUSH -> if (isDark) 0xFF42303A else 0xFFE6C3D0
        GRAPHITE -> if (isDark) 0xFF373A42 else 0xFFCFD4DC
        else -> if (isDark) 0xFF33353A else 0xFFD6DCE6
    }
}
