package com.bistu.allthebistu.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * 全局统一的黑白单色简笔（线条式 Outlined）图标库。
 *
 * - 统一 24×24 viewport、1.85f 描边线宽、圆角线帽与圆角连接，无彩色填充
 * - 零额外第三方图标库依赖（不引 material-icons-extended）
 * - 颜色默认黑线，供 Compose `Icon(tint = ...)` 随所在文字前景色语义着色（浅色深黑/深色纯白）
 */
object MonoIcons {

    private fun strokeIcon(name: String, vararg paths: String): ImageVector {
        val builder = ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        )
        for (d in paths) {
            builder.addPath(
                pathData = PathParser().parsePathString(d).toNodes(),
                pathFillType = PathFillType.NonZero,
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            )
        }
        return builder.build()
    }

    /** 课表（日历线框） */
    val Calendar: ImageVector = strokeIcon(
        "MonoCalendar",
        "M5,6h14a2,2 0 0,1 2,2v11a2,2 0 0,1 -2,2H5a2,2 0 0,1 -2,-2V8a2,2 0 0,1 2,-2z",
        "M8,3v4",
        "M16,3v4",
        "M3,10.5h18",
        "M8,14.5h2",
        "M14,14.5h2",
        "M8,18h2"
    )

    /** 学习（展开书本线框） */
    val Study: ImageVector = strokeIcon(
        "MonoStudy",
        "M3,6.5C5.2,5.6 8.3,5.6 12,7.2C15.7,5.6 18.8,5.6 21,6.5V18.5C18.8,17.6 15.7,17.6 12,19.2C8.3,17.6 5.2,17.6 3,18.5Z",
        "M12,7.2V19.2"
    )

    /** 课本（带书签单本书线框） */
    val Textbook: ImageVector = strokeIcon(
        "MonoTextbook",
        "M6,4h11a2,2 0 0,1 2,2v14H6a2,2 0 0,1 -2,-2V6a2,2 0 0,1 2,-2z",
        "M6,16h13",
        "M10,4v6l2,-1.4L14,10V4"
    )

    /** 生活（小房子线框） */
    val Life: ImageVector = strokeIcon(
        "MonoLife",
        "M3.5,11L12,4l8.5,7",
        "M6,9.5V19a1.5,1.5 0 0,0 1.5,1.5h9A1.5,1.5 0 0,0 18,19V9.5",
        "M10,20.5v-5.5h4v5.5"
    )

    /** 笔记（页面+笔尖线框） */
    val Notes: ImageVector = strokeIcon(
        "MonoNotes",
        "M5,4.5h9l4,4V19a1.5,1.5 0 0,1 -1.5,1.5h-11A1.5,1.5 0 0,1 4,19V6A1.5,1.5 0 0,1 5,4.5z",
        "M8,10h5",
        "M8,13.5h4",
        "M13.5,17.5l5,-5l1.8,1.8l-5,5l-2.3,0.5z"
    )

    /** AI 提问（对话气泡+简笔星芒） */
    val AiChat: ImageVector = strokeIcon(
        "MonoAiChat",
        "M5,4.5h14a2,2 0 0,1 2,2v9a2,2 0 0,1 -2,2h-7l-4.5,3.5V17.5H5a2,2 0 0,1 -2,-2v-9a2,2 0 0,1 2,-2z",
        "M12,7.8v5.4",
        "M9.3,10.5h5.4",
        "M10.2,8.7l3.6,3.6",
        "M13.8,8.7l-3.6,3.6"
    )

    /** 我的 / 教师 / 人物（圆头+肩线） */
    val Person: ImageVector = strokeIcon(
        "MonoPerson",
        "M12,11.5a3.7,3.7 0 1,0 0,-7.4a3.7,3.7 0 1,0 0,7.4z",
        "M5,19.8c0.8,-3.2 3.5,-5 7,-5s6.2,1.8 7,5"
    )

    /** 信息 / 我的应用 */
    val Info: ImageVector = strokeIcon(
        "MonoInfo",
        "M12,21a9,9 0 1,0 0,-18a9,9 0 1,0 0,18z",
        "M12,11v5.2",
        "M12,7.8h0.01"
    )

    /** 外观与风格（菱星线框） */
    val Appearance: ImageVector = strokeIcon(
        "MonoAppearance",
        "M12,3.5l2.1,5.4l5.4,2.1l-5.4,2.1L12,18.5l-2.1,-5.4L4.5,11l5.4,-2.1z"
    )

    /** 账号与同步（圆框人物） */
    val Account: ImageVector = strokeIcon(
        "MonoAccount",
        "M12,21a9,9 0 1,0 0,-18a9,9 0 1,0 0,18z",
        "M12,12a2.8,2.8 0 1,0 0,-5.6a2.8,2.8 0 1,0 0,5.6z",
        "M7.2,18.2c1,-2.2 2.7,-3.3 4.8,-3.3s3.8,1.1 4.8,3.3"
    )

    /** 提醒铃铛 */
    val Bell: ImageVector = strokeIcon(
        "MonoBell",
        "M6.5,16.5h11l-1.2,-2V10.5a4.3,4.3 0 0,0 -8.6,0v4z",
        "M10,19a2,2 0 0,0 4,0"
    )

    /** AI 与接口（简洁节点/火花） */
    val AiConfig: ImageVector = strokeIcon(
        "MonoAiConfig",
        "M12,4v4",
        "M12,16v4",
        "M4,12h4",
        "M16,12h4",
        "M12,15a3,3 0 1,0 0,-6a3,3 0 1,0 0,6z"
    )

    /** 设置 / 数据与关于（简洁滑块线框） */
    val Settings: ImageVector = strokeIcon(
        "MonoSettings",
        "M4,7h16",
        "M4,12h16",
        "M4,17h16",
        "M9,5v4",
        "M15,10v4",
        "M10,15v4"
    )

    /** 搜索 */
    val Search: ImageVector = strokeIcon(
        "MonoSearch",
        "M11,17.5a6.5,6.5 0 1,0 0,-13a6.5,6.5 0 1,0 0,13z",
        "M16,16l4.2,4.2"
    )

    /** 加号 */
    val Add: ImageVector = strokeIcon(
        "MonoAdd",
        "M12,5v14",
        "M5,12h14"
    )

    /** 关闭叉号 */
    val Close: ImageVector = strokeIcon(
        "MonoClose",
        "M6,6l12,12",
        "M18,6L6,18"
    )

    /** 勾选 */
    val Check: ImageVector = strokeIcon(
        "MonoCheck",
        "M5,12.5l4.5,4.5L19,7.5"
    )

    /** 刷新 */
    val Refresh: ImageVector = strokeIcon(
        "MonoRefresh",
        "M19,12a7,7 0 1,1 -2.1,-5",
        "M19,4.5v3.8h-3.8"
    )

    /** 地点 / 教室 */
    val Location: ImageVector = strokeIcon(
        "MonoLocation",
        "M12,20.5s6,-5.4 6,-10.3a6,6 0 1,0 -12,0c0,4.9 6,10.3 6,10.3z",
        "M12,12.5a2.3,2.3 0 1,0 0,-4.6a2.3,2.3 0 1,0 0,4.6z"
    )

    /** 返回箭头 */
    val ArrowBack: ImageVector = strokeIcon(
        "MonoArrowBack",
        "M19,12H5.5",
        "M11,6.5L5.5,12L11,17.5"
    )

    /** 左箭头 */
    val ChevronLeft: ImageVector = strokeIcon(
        "MonoChevronLeft",
        "M14.5,6.5L9,12l5.5,5.5"
    )

    /** 右箭头 */
    val ChevronRight: ImageVector = strokeIcon(
        "MonoChevronRight",
        "M9.5,6.5L15,12l-5.5,5.5"
    )

    /** 下箭头（一键到底 / 展开） */
    val ChevronDown: ImageVector = strokeIcon(
        "MonoChevronDown",
        "M6.5,9.5L12,15l5.5,-5.5"
    )

    /** 手写笔 */
    val Pen: ImageVector = strokeIcon(
        "MonoPen",
        "M16.5,4.5l3,3L8.5,18.5l-4,1l1,-4L16.5,4.5z",
        "M14,7l3,3"
    )

    /** 橡皮 */
    val Eraser: ImageVector = strokeIcon(
        "MonoEraser",
        "M15.2,5.3l4.5,4.5a1.5,1.5 0 0,1 0,2.1l-6.6,6.6H8.3l-4,-4a1.5,1.5 0 0,1 0,-2.1l8.8,-7.1a1.5,1.5 0 0,1 2.1,0z",
        "M11,18.5h8.5"
    )

    /** 撤销 */
    val Undo: ImageVector = strokeIcon(
        "MonoUndo",
        "M9,7L4.5,11.5L9,16",
        "M5,11.5h9a5,5 0 0,1 0,10h-2"
    )

    /** 重做 */
    val Redo: ImageVector = strokeIcon(
        "MonoRedo",
        "M15,7l4.5,4.5L15,16",
        "M19,11.5h-9a5,5 0 0,0 0,10h2"
    )

    /** 添加页 */
    val AddPage: ImageVector = strokeIcon(
        "MonoAddPage",
        "M6,4h8l4,4v12a1.5,1.5 0 0,1 -1.5,1.5h-10A1.5,1.5 0 0,1 5,20V5.5A1.5,1.5 0 0,1 6,4z",
        "M12,11v6",
        "M9,14h6"
    )

    /** 删除 / 垃圾桶 */
    val Delete: ImageVector = strokeIcon(
        "MonoDelete",
        "M4.5,7h15",
        "M9.5,4.5h5",
        "M7,7l1,12.5a1.5,1.5 0 0,0 1.5,1.4h5a1.5,1.5 0 0,0 1.5,-1.4L17,7",
        "M10.5,11v5.5",
        "M13.5,11v5.5"
    )

    /** 手指触摸书写 */
    val FingerTouch: ImageVector = strokeIcon(
        "MonoFingerTouch",
        "M12,11.5V6a1.5,1.5 0 0,1 3,0v5",
        "M15,10.5a1.4,1.4 0 0,1 2.8,0v3.5c0,3.2 -2.2,5.5 -5.3,5.5h-1.3c-2,0 -3.5,-1.1 -4.4,-2.9L5.4,14a1.3,1.3 0 0,1 2.1,-1.5l1.5,1.5V8.5a1.5,1.5 0 0,1 3,0"
    )

    /** 圈画选区（套索） */
    val Lasso: ImageVector = strokeIcon(
        "MonoLasso",
        "M12,16.5c4.7,0 8.5,-2.5 8.5,-5.5S16.7,5.5 12,5.5S3.5,8 3.5,11s3.8,5.5 8.5,5.5z",
        "M8.5,16c-1.8,1 -2,3 -0.5,3.8s3.2,-0.3 3,-2.3"
    )

    /** 即圈即问（圆角选区四角框 + 中心微星芒，与 1.65f 线框族严格一致） */
    val InstantAsk: ImageVector = strokeIcon(
        "MonoInstantAsk",
        "M4.5,8.5V6.5a2,2 0 0,1 2,-2h2",
        "M15.5,4.5h2a2,2 0 0,1 2,2v2",
        "M19.5,15.5v2a2,2 0 0,1 -2,2h-2",
        "M8.5,19.5h-2a2,2 0 0,1 -2,-2v-2",
        "M12,8.5v7",
        "M8.5,12h7"
    )

    /** 拍照相机 */
    val Camera: ImageVector = strokeIcon(
        "MonoCamera",
        "M4,8.5h3l1.6,-2.5h6.8L17,8.5h3a1.5,1.5 0 0,1 1.5,1.5v8a1.5,1.5 0 0,1 -1.5,1.5H4A1.5,1.5 0 0,1 2.5,18v-8A1.5,1.5 0 0,1 4,8.5z",
        "M12,16.5a3,3 0 1,0 0,-6a3,3 0 1,0 0,6z"
    )

    /** 相册图片 */
    val Gallery: ImageVector = strokeIcon(
        "MonoGallery",
        "M4.5,5.5h15a1.5,1.5 0 0,1 1.5,1.5v10a1.5,1.5 0 0,1 -1.5,1.5h-15A1.5,1.5 0 0,1 3,17V7a1.5,1.5 0 0,1 1.5,-1.5z",
        "M8.5,10.5a1.2,1.2 0 1,0 0,-2.4a1.2,1.2 0 1,0 0,2.4z",
        "M4.5,16.5l4.5,-4.5l3.2,3.2l2.8,-2.8l4.5,4.1"
    )

    /** 发送箭头 */
    val Send: ImageVector = strokeIcon(
        "MonoSend",
        "M12,19V5.5",
        "M6.5,11L12,5.5L17.5,11"
    )

    /** 停止生成（实心圆角方块） */
    val Stop: ImageVector = ImageVector.Builder(
        name = "MonoStop",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        addPath(
            pathData = PathParser().parsePathString(
                "M8.5,6h7a2.5,2.5 0 0,1 2.5,2.5v7a2.5,2.5 0 0,1 -2.5,2.5h-7A2.5,2.5 0 0,1 6,15.5v-7A2.5,2.5 0 0,1 8.5,6z"
            ).toNodes(),
            fill = SolidColor(Color.Black)
        )
    }.build()

    /** 左边缘停靠分屏 */
    val DockLeft: ImageVector = strokeIcon(
        "MonoDockLeft",
        "M4,5.5h16a1.5,1.5 0 0,1 1.5,1.5v10a1.5,1.5 0 0,1 -1.5,1.5H4A1.5,1.5 0 0,1 2.5,17V7A1.5,1.5 0 0,1 4,5.5z",
        "M9.5,5.5v13"
    )

    /** 恢复浮窗 */
    val UndockFloat: ImageVector = strokeIcon(
        "MonoUndockFloat",
        "M4,5.5h16a1.5,1.5 0 0,1 1.5,1.5v10a1.5,1.5 0 0,1 -1.5,1.5H4A1.5,1.5 0 0,1 2.5,17V7A1.5,1.5 0 0,1 4,5.5z",
        "M11.5,10.5h6.5v5h-6.5z"
    )

    /** 最小化 / 收起 */
    val Minimize: ImageVector = strokeIcon(
        "MonoMinimize",
        "M6,12h12"
    )

    /** 展开 */
    val Expand: ImageVector = strokeIcon(
        "MonoExpand",
        "M15,5h4v4",
        "M9,19H5v-4",
        "M19,5l-5.5,5.5",
        "M5,19l5.5,-5.5"
    )

    /** 更多（水平三点，圆点直径 2.6dp 与 1.65f 线框族视觉等重） */
    val MoreHoriz: ImageVector = ImageVector.Builder(
        name = "MonoMoreHoriz",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        listOf(5.5f, 12f, 18.5f).forEach { cx ->
            addPath(
                pathData = PathParser().parsePathString(
                    "M${cx - 1.35f},12a1.35,1.35 0 1,0 2.7,0a1.35,1.35 0 1,0 -2.7,0"
                ).toNodes(),
                fill = SolidColor(Color.Black)
            )
        }
    }.build()

    /** 轻提示 / 警告（圆圈叹号） */
    val Warning: ImageVector = strokeIcon(
        "MonoWarning",
        "M12,20.5a8.5,8.5 0 1,0 0,-17a8.5,8.5 0 1,0 0,17z",
        "M12,8v4.8",
        "M12,16.2h0.01"
    )

    /** 清空 / 橡皮扫除 */
    val ClearAll: ImageVector = strokeIcon(
        "MonoClearAll",
        "M4.5,6.5h15",
        "M7.5,12h9",
        "M10.5,17.5h3"
    )
}
