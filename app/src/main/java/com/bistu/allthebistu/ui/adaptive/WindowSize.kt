package com.bistu.allthebistu.ui.adaptive

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 窗口宽度分档。
 *
 * 只用**宽度**判断，不区分横竖屏：横屏只是「宽度大、高度小」的一种情形，
 * 给它单独写一套分支，最后一定会和竖屏平板那套各改各的、慢慢分叉。
 *
 * 断点取 Material 3 的老规矩（600 / 840），本项目的实际落地尺寸见下表：
 *
 * | 场景 | 像素 | density | 窗口 dp | 档位 |
 * |---|---|---|---|---|
 * | 手机 | 1080×2400 | 420 | 411×914 | Compact |
 * | 竖屏平板 | 1600×2560 | 320 | 800×1280 | Medium |
 * | 平板横屏 | 1920×1080 | 240 | 1280×720 | Expanded |
 * | 3:2 平板 | 2160×1440 | 320 | 1080×720 | Expanded |
 *
 * **不做的事**：不给手机档做任何布局改动。Compact 必须与改动前逐像素一致 ——
 * 平板适配的前提是不能把手机端搞回归。
 */
enum class WindowWidthClass {
    /** < 600dp：手机。底部悬浮栏 + 单列。 */
    Compact,

    /** 600–839dp：小尺寸平板竖屏、折叠屏展开。导航改侧栏，内容仍单列。 */
    Medium,

    /** ≥ 840dp：平板横屏、大平板。侧栏 + 内容限宽，必要时双栏。 */
    Expanded;

    /** 是否把底部悬浮栏换成左侧竖栏。 */
    val usesNavRail: Boolean get() = this != Compact

    /** 内容区是否宽到需要限宽 / 分栏。 */
    val isExpanded: Boolean get() = this == Expanded
}

/** Medium 档的下界（含）。 */
val MediumWidth: Dp = 600.dp

/** Expanded 档的下界（含）。 */
val ExpandedWidth: Dp = 840.dp

/**
 * 底部抽屉（ModalBottomSheet）在宽屏下的宽度上限。
 *
 * 抽屉默认铺满窗口：手机上正好，1280dp 的平板上一个「课程详情」会横跨整屏，
 * 内容全挤在左边、右边一大片空白。640dp 大致是「能放下两列文本」的宽度，
 * 也超过任何手机屏宽，所以 Compact 档完全看不到这个限制。
 *
 * M3 的 ModalBottomSheet 会把这里的 `widthIn` 应用到抽屉 Surface 上，
 * 并按 TopCenter 居中 —— 实测 200dp 时抽屉正好 300px（240dpi），确认生效。
 */
val SheetMaxWidth: Dp = 640.dp

/**
 * 主界面内容区的最大宽度。
 *
 * 横屏 1280dp 时若让卡片铺满，一行的两端会隔着小半个屏幕（「外观 …… 壁纸·字体」），
 * 阅读时眼睛要在两侧来回跳。限到 840dp —— 正好是 Expanded 档的下界 ——
 * 手机和小平板（< 840dp）本来就比这个窄，看不到任何变化。
 *
 * 取 840 还有一个好处：减去两侧 pagePadding（20dp）后正好 800dp，
 * 课表 7 列落在 106dp 左右，紧贴课表网格里 108dp 的封顶，横向不留死白。
 */
val ContentMaxWidth: Dp = 840.dp

/**
 * 课表页在广屏下的内容区上限。
 *
 * 课表页和别的页不一样：它由「798dp 定宽网格 + 356dp 概览栏 + 14dp 间距」拼成，
 * 总宽 1168dp。用 840dp 去限宽会把两栏一起挤扁 —— 网格被压到 438dp，
 * 单日列按屏宽分开算只剩 56dp，课块被拉成窄条，两侧却空着。
 *
 * 1200dp 是反推出来的：1200 - 356(面板) - 14(间距) - 32(两侧 pagePadding)
 * = 798 = 42 + 7×108，正好等于课表网格的封顶宽度，一像素不多。
 *
 * 只给「课表 + Expanded」用。其他页面仍是 840dp，等各自重做时再定。
 */
val WideContentMaxWidth: Dp = 1200.dp

/**
 * 按窗口宽度算出档位。
 *
 * 抽成纯函数是为了能在 JVM 单测里直接断言三个边界，
 * 不必去起一个 Compose 测试环境。
 */
fun windowWidthClassOf(width: Dp): WindowWidthClass = when {
    width < MediumWidth -> WindowWidthClass.Compact
    width < ExpandedWidth -> WindowWidthClass.Medium
    else -> WindowWidthClass.Expanded
}

/**
 * 读当前窗口宽度档位。
 *
 * 用 `LocalConfiguration.screenWidthDp` 而不是 `BoxWithConstraints.maxWidth`：
 * 这里只需要一个粗粒度的档位，用它更便宜；真正的精确测量（课表列宽）
 * 仍然走 `BoxWithConstraints`，两处各用各的，互不干扰。
 *
 * 注意 `screenWidthDp` 在分屏 / 自由窗口下给的是**窗口**宽度而不是屏幕宽度，
 * 所以分屏缩到一半时会自动退回手机布局，这正是想要的行为。
 */
@Composable
@ReadOnlyComposable
fun currentWindowWidthClass(): WindowWidthClass =
    windowWidthClassOf(LocalConfiguration.current.screenWidthDp.dp)
