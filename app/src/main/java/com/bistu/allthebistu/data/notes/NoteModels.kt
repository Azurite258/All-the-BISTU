package com.bistu.allthebistu.data.notes

import kotlinx.serialization.Serializable

/**
 * 归一化坐标点（0f..1f 相对当前页面宽高）。
 *
 * 存归一化坐标而不是像素：换平板分辨率或横竖屏切换时，墨迹不会跑位或被裁切。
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
 * @property widthNorm 相对页面宽度的笔触粗细（例如 0.0032f / 0.0075f）
 * @property points 构成笔迹的归一化点列
 */
@Serializable
data class NoteStroke(
    val id: String,
    val colorArgb: Long,
    val widthNorm: Float,
    val points: List<NotePoint>
)

/** 笔记本内的单页（固定 A4 比例白纸） */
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
    val pages: List<NotePage>
)

/** 列表页用的轻量摘要 */
data class NotebookSummary(
    val id: String,
    val title: String,
    val coverColorArgb: Long,
    val pageCount: Int,
    val updatedAt: Long
)

object NoteDefaults {
    /** A4 宽高比（210 / 297 ≈ 0.707） */
    const val A4_ASPECT_RATIO: Float = 210f / 297f

    /** 两档笔触粗细（相对纸张宽度归一化） */
    const val STROKE_WIDTH_THIN: Float = 0.0032f
    const val STROKE_WIDTH_THICK: Float = 0.0075f

    /** 手写笔可选颜色（至少 4 色，这里提供 5 色：墨黑 / 海蓝 / 朱红 / 松绿 / 琥珀） */
    val PEN_COLORS: List<Long> = listOf(
        0xFF1E293B, // 墨黑
        0xFF2563EB, // 海蓝
        0xFFDC2626, // 朱红
        0xFF16A34A, // 松绿
        0xFFD97706  // 琥珀
    )

    /** 笔记本封面可选色块 */
    val COVER_COLORS: List<Long> = listOf(
        0xFF3B82F6, // 蓝
        0xFF14B8A6, // 青
        0xFFF59E0B, // 琥珀
        0xFF8B5CF6, // 紫
        0xFFF43F5E, // 玫红
        0xFF6366F1  // 靛蓝
    )
}
