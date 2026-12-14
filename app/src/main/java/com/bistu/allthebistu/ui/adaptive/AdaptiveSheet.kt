package com.bistu.allthebistu.ui.adaptive

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * 扁平贴右侧的宽度：设计稿给 400dp。
 *
 * 比手机屏宽（最宽 411dp）只少一点点也没关系 —— 这个宽度只在宽屏档生效，
 * 手机永远走底部抽屉。
 */
val SideSheetWidth = 400.dp

/**
 * 「平板贴右侧、手机从底部弹」的统一容器。
 *
 * 为什么不是直接换掉 ModalBottomSheet：
 *  - M3 没有 side sheet 组件，只能自己搭窗口；但**不能**用普通 Box 叠在调用处，
 *    因为各调用点的父布局不一样（有的在 Scaffold 里、有的在二级页里），
 *    普通 Box 会被父布局重新摆放，出来的位置五花八门；
 *  - 用 Dialog（`usePlatformDefaultWidth = false`）拿到一个独立的全屏窗口，
 *    位置就与调用点无关了，和 ModalBottomSheet 一样「从哪儿调都在最上层」。
 *
 * 平板下横向 1280dp 的屏幕，抽屉从底部弹会把整块课表推上去，右侧贴边更适合
 * 「边看课表边改一门课」，所以宽屏一律走右侧。
 *
 * 参数与 [ModalBottomSheet] 对齐，调用点只需要把函数名换成 [AdaptiveSheet]。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdaptiveSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(),
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    shape: Shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    dragHandle: @Composable (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!currentWindowWidthClass().usesNavRail) {
        // 手机：原样用底部抽屉。连参数都不变，行为逐像素与改动前一致。
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            sheetState = sheetState,
            containerColor = containerColor,
            contentColor = contentColor,
            shape = shape,
            dragHandle = dragHandle,
            content = content,
        )
        return
    }

    // 平板：右侧悬浮面板。遮罩 + 面板，点遮罩关闭，返回键由 Dialog 处理。
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
        )
    ) {
        val scrim = remember { MutableInteractionSource() }
        Box(modifier = Modifier.fillMaxSize().imePadding()) {
            // 遮罩：点击关闭。不用 ripple，遮罩上出现水波很怪。
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.30f))
                    .clickable(
                        interactionSource = scrim,
                        indication = null,
                        onClick = onDismissRequest
                    )
            )
            androidx.compose.material3.Surface(
                modifier = modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .padding(12.dp)
                    .widthIn(max = SideSheetWidth)
                    .width(SideSheetWidth),
                shape = RoundedCornerShape(22.dp),
                color = containerColor,
                contentColor = contentColor,
                shadowElevation = 18.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                ) {
                    content()
                }
            }
        }
    }
}
