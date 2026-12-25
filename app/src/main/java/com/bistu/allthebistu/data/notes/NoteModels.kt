package com.bistu.allthebistu.data.notes

import kotlinx.serialization.Serializable

/**
 * 归一化坐标点（0f..1f 相对当前页面宽高）。
 *
 * 存归一化坐标而不是像素：换平板分辨率、横竖屏切换或停靠分屏缩放时，墨迹不会跑位或被裁切。
 */
@Serializable
data class NotePoint(
    val x: Float,
    val y: Float
)

/**
 * 单条手写笔迹。
 *
 * @property id 唯一标识，用于橡皮整条擦除与 Diff
 * @property colorArgb 0xAARRGGBB 格式的颜色值
 * @property widthNorm 相对页面宽度的笔触粗细
 * @property points 构成笔迹的归一化点列
 */
@Serializable
data class NoteStroke(
    val id: String,
    val colorArgb: Long,
    val widthNorm: Float,
    val points: List<NotePoint>
)

/** 笔记本内的单页（固定 A4 比例区域，在连续全铺画布中以轻分隔衔接） */
@Serializable
data class NotePage(
    val id: String,
    val strokes: List<NoteStroke> = emptyList()
)

/** 完整笔记本实体，对应 `files/notes/<id>.json` */
@Serializable
data class Notebook(
    val id: String,
    val title: String,
    val coverColorArgb: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val pages: List<NotePage>,
    val paperStyle: String = NotePaperStyle.BLANK,
    val paperTint: String = NotePaperTint.AUTO,
    val paperCustomFile: String? = null
)

/** 列表页用的轻量摘要（附带首页笔迹用于缩略预览，不改变本地 JSON 格式） */
data class NotebookSummary(
    val id: String,
    val title: String,
    val coverColorArgb: Long,
    val pageCount: Int,
    val updatedAt: Long,
    val firstPageStrokes: List<NoteStroke> = emptyList()
)

object NoteDefaults {
    /** A4 宽高比（210 / 297 ≈ 0.707） */
    const val A4_ASPECT_RATIO: Float = 210f / 297f

    /** 三档笔触粗细（相对画布宽度归一化）：细 / 中 / 粗 */
    const val STROKE_WIDTH_THIN: Float = 0.0028f
    const val STROKE_WIDTH_MEDIUM: Float = 0.0050f
    const val STROKE_WIDTH_THICK: Float = 0.0085f

    const val INK_BLACK: Long = 0xFF1C1C1E
    const val INK_WHITE: Long = 0xFFF5F5F7

    /** 手写笔 6 色（黑 / 白 / 静谧蓝 / 朱红 / 松绿 / 琥珀黄），低饱和克制色系 */
    val PEN_COLORS: List<Long> = listOf(
        INK_BLACK,  // 墨黑
        INK_WHITE,  // 纯白
        0xFF3A82F6, // 静谧蓝
        0xFFE5534B, // 朱红
        0xFF34A853, // 松绿
        0xFFE5A93B  // 琥珀黄
    )

    /** 默认墨色随主题取对比色：深色画布默认白墨，浅色画布默认黑墨 */
    fun defaultPenColor(isDark: Boolean): Long = if (isDark) INK_WHITE else INK_BLACK

    /** 笔记本封面可选柔和中性/低饱和色块 */
    val COVER_COLORS: List<Long> = listOf(
        0xFF3A3A3C, // 石墨灰
        0xFF0A84FF, // 系统蓝
        0xFF30B0C7, // 冰青
        0xFF34C759, // 翠绿
        0xFFFF9F0A, // 琥珀
        0xFFFF453A  // 珊瑚红
    )
}
