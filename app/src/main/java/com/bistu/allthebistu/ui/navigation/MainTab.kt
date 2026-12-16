package com.bistu.allthebistu.ui.navigation

import androidx.compose.ui.graphics.vector.ImageVector
import com.bistu.allthebistu.ui.icons.MonoIcons

/**
 * 底部导航 / 平板侧栏的板块。
 *
 * **枚举顺序 = 显示顺序**（FloatingBottomBar / SideNavRail 直接遍历 entries），
 * 调整位置改这里即可，不要去改 UI。
 */
enum class MainTab(
    val label: String,
    val icon: ImageVector,
    /**
     * 是否出现在**手机**的底部悬浮栏里。
     *
     * 手机屏幕只有 4 格宽度，课本页一直是从「学习」页进来的二级页；
     * 平板的左侧栏有 7 格高度，「课本」「笔记」「AI 提问」仅对平板侧栏开放。
     */
    val showInBottomBar: Boolean = true
) {
    /** 课表：默认首页，最高频 */
    SCHEDULE("课表", MonoIcons.Calendar),

    /** 学习：学业场景 */
    STUDY("学习", MonoIcons.Study),

    /** 课本：只有平板侧栏有这一格，手机上仍从「学习」页进入 */
    TEXTBOOK("课本", MonoIcons.Textbook, showInBottomBar = false),

    /** 生活：校园生活服务 */
    LIFE("生活", MonoIcons.Life),

    /** 笔记：仅平板宽屏（≥840dp）侧栏一级入口，手机底栏隐藏 */
    NOTES("笔记", MonoIcons.Notes, showInBottomBar = false),

    /** AI 提问：仅平板宽屏（≥840dp）侧栏一级入口，手机底栏隐藏 */
    AI_CHAT("AI 提问", MonoIcons.AiChat, showInBottomBar = false),

    /** 我的：账号、设置、关于 */
    PROFILE("我的", MonoIcons.Person)
}
