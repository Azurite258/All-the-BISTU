package com.bistu.allthebistu.data.notes

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/** 归一化矩形（0f..1f） */
data class NormalizedRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = (right - left).coerceAtLeast(0f)
    val height: Float get() = (bottom - top).coerceAtLeast(0f)
}

/**
 * 笔记画布与套索相关的纯几何计算，无 Android 依赖，便于单测直接覆盖。
 */
object NoteGeometry {

    /**
     * 判断橡皮触点 `(x, y)` 是否命中某条笔迹（任意一点或任意相邻两点线段距离 <= 阈值）。
     *
     * 所有坐标均为归一化 0..1 空间；`thresholdNorm` 同时叠加半个笔宽，粗笔更容易擦中。
     */
    fun hitTestStroke(
        stroke: NoteStroke,
        x: Float,
        y: Float,
        thresholdNorm: Float = 0.024f
    ): Boolean {
        val pts = stroke.points
        if (pts.isEmpty()) return false
        val limit = thresholdNorm + stroke.widthNorm * 0.5f
        if (pts.size == 1) {
            return hypot((x - pts[0].x).toDouble(), (y - pts[0].y).toDouble()) <= limit
        }
        for (i in 0 until pts.lastIndex) {
            val dist = pointToSegmentDistance(
                px = x,
                py = y,
                ax = pts[i].x,
                ay = pts[i].y,
                bx = pts[i + 1].x,
                by = pts[i + 1].y
            )
            if (dist <= limit) return true
        }
        return false
    }

    /** 返回在 `(x, y)` 处被橡皮命中的所有笔迹 id */
    fun findHitStrokeIds(
        strokes: List<NoteStroke>,
        x: Float,
        y: Float,
        thresholdNorm: Float = 0.024f
    ): Set<String> {
        if (strokes.isEmpty()) return emptySet()
        val hit = LinkedHashSet<String>()
        for (stroke in strokes) {
            if (hitTestStroke(stroke, x, y, thresholdNorm)) {
                hit.add(stroke.id)
            }
        }
        return hit
    }

    /** 点 P 到线段 AB 的最短欧氏距离 */
    fun pointToSegmentDistance(
        px: Float,
        py: Float,
        ax: Float,
        ay: Float,
        bx: Float,
        by: Float
    ): Float {
        val dx = bx - ax
        val dy = by - ay
        val lenSq = dx * dx + dy * dy
        if (lenSq <= 1e-12f) {
            return hypot((px - ax).toDouble(), (py - ay).toDouble()).toFloat()
        }
        val t = (((px - ax) * dx + (py - ay) * dy) / lenSq).coerceIn(0f, 1f)
        val projX = ax + t * dx
        val projY = ay + t * dy
        return hypot((px - projX).toDouble(), (py - projY).toDouble()).toFloat()
    }

    /**
     * 计算手写笔压感调整后的归一化线宽（不改动既有 NoteStroke 协议字段）。
     *
     * @param baseWidthNorm 基础归一化宽度
     * @param pressure 压感值（0..1+；<=0 或 NaN 视为设备不支持压感，保持原宽）
     */
    fun pressureAdjustedWidth(baseWidthNorm: Float, pressure: Float): Float {
        if (pressure.isNaN() || pressure <= 0f) return baseWidthNorm
        val factor = (0.70f + 0.60f * pressure.coerceIn(0.15f, 1.35f)).coerceIn(0.75f, 1.50f)
        return baseWidthNorm * factor
    }

    /**
     * 判断当前指针输入是否允许落墨/擦除：
     * - 手写笔（isStylus = true）始终允许；
     * - 手指/鼠标触摸仅在「手指书写」开启且非多指时允许。
     */
    fun shouldAcceptInkPointer(
        isStylus: Boolean,
        fingerDrawEnabled: Boolean,
        activePointerCount: Int
    ): Boolean {
        if (isStylus) return true
        if (!fingerDrawEnabled) return false
        return activePointerCount <= 1
    }

    /**
     * 主题自适应墨色映射（仅用于画布渲染显示，不改原始存储数据）：
     * - 深色画布下，纯黑/极暗墨迹自动反转为柔和纯白，避免深色下看不见；
     * - 浅色画布下，纯白/极亮墨迹自动反转为深墨黑，避免白纸上看不见；
     * - 彩色墨迹（蓝/红/绿/黄）保持原色。
     */
    fun displayStrokeColorArgb(storedArgb: Long, isDarkCanvas: Boolean): Long {
        val r = ((storedArgb shr 16) and 0xFF).toInt()
        val g = ((storedArgb shr 8) and 0xFF).toInt()
        val b = (storedArgb and 0xFF).toInt()
        val maxC = maxOf(r, g, b)
        val minC = minOf(r, g, b)
        // 放宽中性色容差到 45，涵盖早期 Slate-800（#1E293B 等深蓝黑默认墨迹）
        val isNeutralOrNearBlack = (maxC - minC) <= 45
        if (!isNeutralOrNearBlack) return storedArgb
        val luma = (0.299f * r + 0.587f * g + 0.114f * b)
        return when {
            isDarkCanvas && luma < 84f -> NoteDefaults.INK_WHITE
            !isDarkCanvas && luma > 215f -> NoteDefaults.INK_BLACK
            else -> storedArgb
        }
    }

    /**
     * 计算套索轨迹的外接矩形（归一化 0..1），附带少量边距。
     *
     * 点数不足或区域过小（疑似误触）时返回 null。
     */
    fun computeLassoBoundingBox(
        points: List<NotePoint>,
        paddingNorm: Float = 0.01f,
        minSizeNorm: Float = 0.025f
    ): NormalizedRect? {
        if (points.size < 2) return null
        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        for (p in points) {
            minX = min(minX, p.x)
            minY = min(minY, p.y)
            maxX = max(maxX, p.x)
            maxY = max(maxY, p.y)
        }
        if ((maxX - minX) < minSizeNorm && (maxY - minY) < minSizeNorm) {
            return null
        }
        val left = (minX - paddingNorm).coerceIn(0f, 1f)
        val top = (minY - paddingNorm).coerceIn(0f, 1f)
        val right = (maxX + paddingNorm).coerceIn(0f, 1f)
        val bottom = (maxY + paddingNorm).coerceIn(0f, 1f)
        if (right - left < minSizeNorm || bottom - top < minSizeNorm) {
            return null
        }
        return NormalizedRect(left = left, top = top, right = right, bottom = bottom)
    }

    /**
     * 计算缩放后的目标像素尺寸，保证长边不超过 [maxLongEdge]，等比缩放且至少 1×1。
     */
    fun scaledDimensions(width: Int, height: Int, maxLongEdge: Int = 1024): Pair<Int, Int> {
        if (width <= 0 || height <= 0) return 1 to 1
        val longEdge = max(width, height)
        if (longEdge <= maxLongEdge) return width to height
        val scale = maxLongEdge.toFloat() / longEdge.toFloat()
        val outW = (width * scale).toInt().coerceAtLeast(1)
        val outH = (height * scale).toInt().coerceAtLeast(1)
        return outW to outH
    }

    /** 判断首页是否包含可绘制的墨迹 */
    fun hasPreviewInk(strokes: List<NoteStroke>): Boolean =
        strokes.any { it.points.isNotEmpty() }

    /**
     * 对单条笔迹做均匀抽稀，保留首尾点，供笔记列表缩略图轻量化绘制使用。
     */
    fun thumbnailStrokePoints(
        points: List<NotePoint>,
        maxPointsPerStroke: Int = 48
    ): List<NotePoint> {
        val cap = maxPointsPerStroke.coerceAtLeast(2)
        if (points.size <= cap) return points
        val lastIdx = points.lastIndex
        val result = ArrayList<NotePoint>(cap)
        for (i in 0 until cap) {
            val srcIdx = ((i.toLong() * lastIdx) / (cap - 1)).toInt().coerceIn(0, lastIdx)
            result.add(points[srcIdx])
        }
        return result
    }

    /**
     * 将归一化点（0..1）映射到目标矩形像素坐标，自动裁剪到合法范围并支持内边距。
     */
    fun mapNormalizedPointToRect(
        point: NotePoint,
        widthPx: Float,
        heightPx: Float,
        padPx: Float = 0f
    ): Pair<Float, Float> {
        val safeW = (widthPx - padPx * 2f).coerceAtLeast(0f)
        val safeH = (heightPx - padPx * 2f).coerceAtLeast(0f)
        val x = padPx + point.x.coerceIn(0f, 1f) * safeW
        val y = padPx + point.y.coerceIn(0f, 1f) * safeH
        return x to y
    }
}

/**
 * 单页撤销/重做栈（按页隔离）。
 *
 * 存的是整页笔迹快照列表：单页笔迹列表为不可变 List，引用共享未改动笔迹，
 * 内存极小且逻辑零歧义。
 */
class PageUndoRedoStack(private val maxDepth: Int = 50) {
    private val undoStack = ArrayDeque<List<NoteStroke>>()
    private val redoStack = ArrayDeque<List<NoteStroke>>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    /** 在提交一次修改前，压入修改前的笔迹列表；新操作会清空重做栈 */
    fun recordBeforeChange(previousStrokes: List<NoteStroke>) {
        undoStack.addLast(previousStrokes)
        while (undoStack.size > maxDepth) {
            undoStack.removeFirst()
        }
        redoStack.clear()
    }

    /** 撤销：返回上一版笔迹；无法撤销返回 null */
    fun undo(currentStrokes: List<NoteStroke>): List<NoteStroke>? {
        val previous = undoStack.removeLastOrNull() ?: return null
        redoStack.addLast(currentStrokes)
        return previous
    }

    /** 重做：返回下一版笔迹；无法重做返回 null */
    fun redo(currentStrokes: List<NoteStroke>): List<NoteStroke>? {
        val next = redoStack.removeLastOrNull() ?: return null
        undoStack.addLast(currentStrokes)
        return next
    }
}

/**
 * 笔记画布底部自动追加空白页的纯状态机（与 Compose 解耦，便于单测）。
 *
 * 规则：
 * - 仅当用户已位于最后一页底部（[isAtLastPageBottom] == true）且继续向上拉动产生未消费越界量（[unconsumedPullUpPx] > 0）时累计；
 * - 累计越界量达到 [thresholdPx] 时触发一次追加，并在本次手势结束（[onGestureEnd]）及冷却期（[cooldownMs]）内不再重复触发；
 * - 处于中间页、或用户向下拉回时自动清零累计量，防止浏览已有页面时误追加。
 */
class NoteBottomAutoAppendTracker(
    private val thresholdPx: Float = 84f,
    private val cooldownMs: Long = 700L
) {
    private var accumulatedPx: Float = 0f
    private var triggeredInGesture: Boolean = false
    private var lastAppendAtMs: Long = Long.MIN_VALUE

    fun onOverscroll(
        unconsumedPullUpPx: Float,
        isAtLastPageBottom: Boolean,
        nowMs: Long
    ): Boolean {
        if (!isAtLastPageBottom || unconsumedPullUpPx <= 0f) {
            accumulatedPx = 0f
            return false
        }
        if (triggeredInGesture) return false
        if (lastAppendAtMs != Long.MIN_VALUE && (nowMs - lastAppendAtMs) < cooldownMs) {
            return false
        }
        accumulatedPx += unconsumedPullUpPx
        if (accumulatedPx >= thresholdPx) {
            accumulatedPx = 0f
            triggeredInGesture = true
            lastAppendAtMs = nowMs
            return true
        }
        return false
    }

    fun onGestureEnd() {
        accumulatedPx = 0f
        triggeredInGesture = false
    }
}
