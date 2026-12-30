package com.bistu.allthebistu.ui.glasmio

import androidx.compose.ui.graphics.vector.ImageVector
import com.bistu.allthebistu.ui.icons.MonoIcons
import io.github.neoruaa.glasmio.icons.GlasmioIconResolver
import io.github.neoruaa.glasmio.icons.MaterialGlasmioIconResolver

/**
 * 把 Glasmio 组件用到的 SF Symbol 语义名映射到项目自带的 [MonoIcons]。
 *
 * 这样 Glasmio 图标包（74.9 MB 的 `glasmio-icons` AAR + SF Pro 字体）不必进包，
 * 玻璃控件里的图标仍是全 App 统一的线条风格。未知名称回退到库内置矢量。
 */
object AppGlasmioIconResolver : GlasmioIconResolver {

    override fun resolve(systemName: String): ImageVector? {
        mapped(systemName)?.let { return it }
        return MaterialGlasmioIconResolver.resolve(systemName)
    }

    private fun mapped(name: String): ImageVector? = when (name) {
        // 底栏 / 侧栏一级入口
        "house", "house.fill", "music.house", "music.house.fill" -> MonoIcons.Calendar
        "square.stack", "square.stack.fill", "square.3.layers.3d" -> MonoIcons.Study
        "safari", "safari.fill" -> MonoIcons.Life
        "person", "person.fill" -> MonoIcons.Person
        "music.note", "music.note.list", "music.note.square.stack.fill" -> MonoIcons.Textbook
        "dot.radiowaves.left.and.right", "radio.fill", "waveform", "mic" -> MonoIcons.Notes
        "sparkles" -> MonoIcons.AiChat
        // 通用控件
        "magnifyingglass" -> MonoIcons.Search
        "gear", "gearshape" -> MonoIcons.Settings
        "ellipsis", "ellipsis.circle" -> MonoIcons.MoreHoriz
        "xmark", "xmark.circle.fill" -> MonoIcons.Close
        "chevron.left", "chevron.backward" -> MonoIcons.ChevronLeft
        "chevron.right", "chevron.forward" -> MonoIcons.ChevronRight
        "chevron.down" -> MonoIcons.ChevronDown
        "plus", "plus.circle.fill" -> MonoIcons.Add
        "checkmark" -> MonoIcons.Check
        "arrow.clockwise", "arrow.triangle.2.circlepath" -> MonoIcons.Refresh
        "arrow.backward" -> MonoIcons.ArrowBack
        "info.circle", "info.circle.fill" -> MonoIcons.Info
        "exclamationmark.triangle", "exclamationmark.triangle.fill" -> MonoIcons.Warning
        "trash", "trash.fill" -> MonoIcons.Delete
        "pencil", "pencil.tip" -> MonoIcons.Pen
        "camera", "camera.fill" -> MonoIcons.Camera
        "photo", "photo.fill", "photo.on.rectangle" -> MonoIcons.Gallery
        "bell", "bell.fill" -> MonoIcons.Bell
        "location", "location.fill" -> MonoIcons.Location
        "arrow.up", "arrow.up.circle.fill" -> MonoIcons.Send
        "stop.fill", "stop.circle.fill" -> MonoIcons.Stop
        "heart", "heart.fill" -> MonoIcons.InstantAsk
        "lock", "lock.fill" -> MonoIcons.Account
        "clock", "clock.fill" -> MonoIcons.Calendar
        "arrow.counterclockwise" -> MonoIcons.Undo
        else -> null
    }
}
