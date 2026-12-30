package io.github.neoruaa.glasmio.icons

import android.graphics.Typeface
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Resolves semantic system names without requiring a bundled font or a resource ID. */
fun interface GlasmioIconResolver {
    fun resolve(systemName: String): ImageVector?
}

/** Optional host-owned symbol font. The library never ships or loads an Apple font. */
val LocalGlasmioSymbolTypeface = staticCompositionLocalOf<Typeface?> { null }
val LocalGlasmioIconResolver = staticCompositionLocalOf<GlasmioIconResolver> { MaterialGlasmioIconResolver }

/** Evaluated at each icon call site so nested theme and row locals remain visible. */
val LocalGlasmioIconTint = staticCompositionLocalOf<@Composable () -> Color> {
    { LocalContentColor.current }
}

private fun strokeIcon(name: String, vararg paths: String): ImageVector {
    val builder = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    )
    for (d in paths) {
        builder.addPath(
            pathData = PathParser().parsePathString(d).toNodes(),
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
    }
    return builder.build()
}

/**
 * 无字体/无外置图标包环境下的默认矢量回退。
 * 宿主可通过 [GlasmioIconProvider] 换成本项目的图标集（见 app 内 MonoIcons 适配）。
 */
object MaterialGlasmioIconResolver : GlasmioIconResolver {
    private val xmark = strokeIcon("GlasmioXmark", "M6,6l12,12", "M18,6L6,18")
    private val checkmark = strokeIcon("GlasmioCheckmark", "M5,12.5l4.5,4.5L19,7.5")
    private val plus = strokeIcon("GlasmioPlus", "M12,5v14", "M5,12h14")
    private val minus = strokeIcon("GlasmioMinus", "M5,12h14")
    private val chevronLeft = strokeIcon("GlasmioChevronLeft", "M14.5,6.5L9,12l5.5,5.5")
    private val chevronRight = strokeIcon("GlasmioChevronRight", "M9.5,6.5L15,12l-5.5,5.5")
    private val chevronDown = strokeIcon("GlasmioChevronDown", "M6.5,9.5L12,15l5.5,-5.5")
    private val chevronUp = strokeIcon("GlasmioChevronUp", "M6.5,14.5L12,9l5.5,5.5")
    private val arrowBack = strokeIcon("GlasmioArrowBack", "M19,12H5.5", "M11,6.5L5.5,12L11,17.5")
    private val arrowForward = strokeIcon("GlasmioArrowForward", "M5,12h13.5", "M13,6.5L18.5,12L13,17.5")
    private val arrowUp = strokeIcon("GlasmioArrowUp", "M12,19V5.5", "M6.5,11L12,5.5L17.5,11")
    private val arrowDown = strokeIcon("GlasmioArrowDown", "M12,5v13.5", "M6.5,13L12,18.5L17.5,13")
    private val swapVert = strokeIcon("GlasmioSwapVert", "M8,5v14", "M4.5,15.5L8,19l3.5,-3.5", "M16,19V5", "M12.5,8.5L16,5l3.5,3.5")
    private val search = strokeIcon("GlasmioSearch", "M11,17.5a6.5,6.5 0 1,0 0,-13a6.5,6.5 0 1,0 0,13z", "M16,16l4.2,4.2")
    private val home = strokeIcon("GlasmioHome", "M3.5,11L12,4l8.5,7", "M6,9.5V19a1.5,1.5 0 0,0 1.5,1.5h9A1.5,1.5 0 0,0 18,19V9.5", "M10,20.5v-5.5h4v5.5")
    private val gear = strokeIcon("GlasmioGear", "M12,15.5a3.5,3.5 0 1,0 0,-7a3.5,3.5 0 1,0 0,7z", "M12,3.5v2.2", "M12,18.3v2.2", "M3.5,12h2.2", "M18.3,12h2.2", "M6,6l1.6,1.6", "M16.4,16.4L18,18", "M18,6l-1.6,1.6", "M7.6,16.4L6,18")
    private val heart = strokeIcon("GlasmioHeart", "M12,19.5s-7,-4.4 -7,-9.3a3.9,3.9 0 0,1 7,-2.6a3.9,3.9 0 0,1 7,2.6c0,4.9 -7,9.3 -7,9.3z")
    private val star = strokeIcon("GlasmioStar", "M12,4l2.4,5 5.6,0.8l-4,3.9l1,5.5L12,16.6L7,19.2l1,-5.5l-4,-3.9l5.6,-0.8z")
    private val person = strokeIcon("GlasmioPerson", "M12,11.5a3.7,3.7 0 1,0 0,-7.4a3.7,3.7 0 1,0 0,7.4z", "M5,19.8c0.8,-3.2 3.5,-5 7,-5s6.2,1.8 7,5")
    private val play = strokeIcon("GlasmioPlay", "M8,5.5l10.5,6.5L8,18.5z")
    private val pause = strokeIcon("GlasmioPause", "M8.5,5.5v13", "M15.5,5.5v13")
    private val backward = strokeIcon("GlasmioBackward", "M18,5.5L8,12l10,6.5z", "M6,5.5v13")
    private val forward = strokeIcon("GlasmioForward", "M6,5.5L16,12L6,18.5z", "M18,5.5v13")
    private val ellipsis = strokeIcon("GlasmioEllipsis", "M6,12h0.01", "M12,12h0.01", "M18,12h0.01")
    private val circle = strokeIcon("GlasmioCircle", "M12,20a8,8 0 1,0 0,-16a8,8 0 1,0 0,16z")
    private val circleDotted = strokeIcon("GlasmioCircleDotted", "M12,19.5a7.5,7.5 0 1,0 0,-15a7.5,7.5 0 1,0 0,15z")
    private val sidebarLeft = strokeIcon("GlasmioSidebarLeft", "M4,5.5h16a1.5,1.5 0 0,1 1.5,1.5v10a1.5,1.5 0 0,1 -1.5,1.5H4A1.5,1.5 0 0,1 2.5,17V7A1.5,1.5 0 0,1 4,5.5z", "M9.5,5.5v13")
    private val faceSmiling = strokeIcon("GlasmioFaceSmiling", "M12,20.5a8.5,8.5 0 1,0 0,-17a8.5,8.5 0 1,0 0,17z", "M8.5,14c0.9,1.3 2.1,2 3.5,2s2.6,-0.7 3.5,-2", "M9,9.5h0.01", "M15,9.5h0.01")
    private val eyedropper = strokeIcon("GlasmioEyedropper", "M17.5,4.5a2.1,2.1 0 0,1 3,3L18,10l-4,-4z", "M15,7L6.5,15.5L5,20l4.5,-1.5L18,10")
    private val clock = strokeIcon("GlasmioClock", "M12,20.5a8.5,8.5 0 1,0 0,-17a8.5,8.5 0 1,0 0,17z", "M12,7.5V12l3,2")
    private val trash = strokeIcon("GlasmioTrash", "M4.5,7h15", "M9.5,4.5h5", "M7,7l1,12.5a1.5,1.5 0 0,0 1.5,1.4h5a1.5,1.5 0 0,0 1.5,-1.4L17,7", "M10.5,11v5.5", "M13.5,11v5.5")
    private val pencil = strokeIcon("GlasmioPencil", "M16.5,4.5l3,3L8.5,18.5l-4,1l1,-4L16.5,4.5z", "M14,7l3,3")
    private val share = strokeIcon("GlasmioShare", "M12,15V4.5", "M8,8.5L12,4.5l4,4", "M5.5,12v6.5a1.5,1.5 0 0,0 1.5,1.5h10a1.5,1.5 0 0,0 1.5,-1.5V12")
    private val copy = strokeIcon("GlasmioCopy", "M9,9h9.5a1.5,1.5 0 0,1 1.5,1.5V20a1.5,1.5 0 0,1 -1.5,1.5H9A1.5,1.5 0 0,1 7.5,20v-9.5A1.5,1.5 0 0,1 9,9z", "M5.5,15h-1A1.5,1.5 0 0,1 3,13.5v-9.5A1.5,1.5 0 0,1 4.5,2.5H14A1.5,1.5 0 0,1 15.5,4v1")
    private val calendar = strokeIcon("GlasmioCalendar", "M5,6h14a2,2 0 0,1 2,2v11a2,2 0 0,1 -2,2H5a2,2 0 0,1 -2,-2V8a2,2 0 0,1 2,-2z", "M8,3v4", "M16,3v4", "M3,10.5h18")
    private val image = strokeIcon("GlasmioImage", "M4.5,5.5h15a1.5,1.5 0 0,1 1.5,1.5v10a1.5,1.5 0 0,1 -1.5,1.5h-15A1.5,1.5 0 0,1 3,17V7a1.5,1.5 0 0,1 1.5,-1.5z", "M8.5,10.5a1.2,1.2 0 1,0 0,-2.4a1.2,1.2 0 1,0 0,2.4z", "M4.5,16.5l4.5,-4.5l3.2,3.2l2.8,-2.8l4.5,4.1")
    private val camera = strokeIcon("GlasmioCamera", "M4,8.5h3l1.6,-2.5h6.8L17,8.5h3a1.5,1.5 0 0,1 1.5,1.5v8a1.5,1.5 0 0,1 -1.5,1.5H4A1.5,1.5 0 0,1 2.5,18v-8A1.5,1.5 0 0,1 4,8.5z", "M12,16.5a3,3 0 1,0 0,-6a3,3 0 1,0 0,6z")
    private val lock = strokeIcon("GlasmioLock", "M6.5,11h11a1.5,1.5 0 0,1 1.5,1.5v7a1.5,1.5 0 0,1 -1.5,1.5h-11A1.5,1.5 0 0,1 5,19.5v-7A1.5,1.5 0 0,1 6.5,11z", "M8,11V8a4,4 0 0,1 8,0v3")
    private val eye = strokeIcon("GlasmioEye", "M2.5,12s3.6,-6.5 9.5,-6.5S21.5,12 21.5,12s-3.6,6.5 -9.5,6.5S2.5,12 2.5,12z", "M12,15a3,3 0 1,0 0,-6a3,3 0 1,0 0,6z")
    private val bell = strokeIcon("GlasmioBell", "M6.5,16.5h11l-1.2,-2V10.5a4.3,4.3 0 0,0 -8.6,0v4z", "M10,19a2,2 0 0,0 4,0")
    private val info = strokeIcon("GlasmioInfo", "M12,21a9,9 0 1,0 0,-18a9,9 0 1,0 0,18z", "M12,11v5.2", "M12,7.8h0.01")
    private val slider = strokeIcon("GlasmioSlider", "M4,7h16", "M4,12h16", "M4,17h16", "M9,5v4", "M15,10v4", "M10,15v4")
    private val speaker = strokeIcon("GlasmioSpeaker", "M4,9.5h3.5L12,5.5v13l-4.5,-4H4z", "M15.5,9a4.3,4.3 0 0,1 0,6", "M18,6.5a7.8,7.8 0 0,1 0,11")
    private val wifi = strokeIcon("GlasmioWifi", "M3.5,9.5a12,12 0 0,1 17,0", "M6.5,12.5a7.8,7.8 0 0,1 11,0", "M9.5,15.5a3.6,3.6 0 0,1 5,0", "M12,19h0.01")
    private val sun = strokeIcon("GlasmioSun", "M12,16a4,4 0 1,0 0,-8a4,4 0 1,0 0,8z", "M12,2.5v2", "M12,19.5v2", "M2.5,12h2", "M19.5,12h2", "M5.3,5.3l1.4,1.4", "M17.3,17.3l1.4,1.4", "M18.7,5.3l-1.4,1.4", "M6.7,17.3l-1.4,1.4")
    private val moon = strokeIcon("GlasmioMoon", "M19.5,14.5A8,8 0 0,1 9.5,4.5a8,8 0 1,0 10,10z")
    private val layers = strokeIcon("GlasmioLayers", "M12,4l8.5,4.5L12,13L3.5,8.5z", "M3.5,12.5L12,17l8.5,-4.5", "M3.5,16.5L12,21l8.5,-4.5")
    private val text = strokeIcon("GlasmioText", "M5,5h14", "M12,5v14", "M9,19h6")
    private val book = strokeIcon("GlasmioBook", "M6,4h11a2,2 0 0,1 2,2v14H6a2,2 0 0,1 -2,-2V6a2,2 0 0,1 2,-2z", "M6,16h13")
    private val folder = strokeIcon("GlasmioFolder", "M3.5,6.5h6l2,2.5h9v9.5a1.5,1.5 0 0,1 -1.5,1.5h-14A1.5,1.5 0 0,1 3.5,18.5z")
    private val globe = strokeIcon("GlasmioGlobe", "M12,21a9,9 0 1,0 0,-18a9,9 0 1,0 0,18z", "M3,12h18", "M12,3c2.5,2.5 3.7,5.5 3.7,9s-1.2,6.5 -3.7,9c-2.5,-2.5 -3.7,-6.5 -3.7,-9s1.2,-6.5 3.7,-9z")
    private val sparkles = strokeIcon("GlasmioSparkles", "M12,3.5l2.1,5.4l5.4,2.1l-5.4,2.1L12,18.5l-2.1,-5.4L4.5,11l5.4,-2.1z", "M19,16l0.9,2.1L22,19l-2.1,0.9L19,22l-0.9,-2.1L16,19l2.1,-0.9z")
    private val widget = strokeIcon("GlasmioWidget", "M4.5,4.5h6v6h-6z", "M13.5,4.5h6v6h-6z", "M4.5,13.5h6v6h-6z", "M13.5,13.5h6v6h-6z")
    private val refresh = strokeIcon("GlasmioRefresh", "M19,12a7,7 0 1,1 -2.1,-5", "M19,4.5v3.8h-3.8")
    private val exitApp = strokeIcon("GlasmioExit", "M10,4.5H6A1.5,1.5 0 0,0 4.5,6v12A1.5,1.5 0 0,0 6,19.5h4", "M14,8l4,4l-4,4", "M18,12H9.5")
    private val undo = strokeIcon("GlasmioUndo", "M9,7L4.5,11.5L9,16", "M5,11.5h9a5,5 0 0,1 0,10h-2")
    private val radio = strokeIcon("GlasmioRadio", "M12,14.5a2.5,2.5 0 1,0 0,-5a2.5,2.5 0 1,0 0,5z", "M6.7,6.7a7.5,7.5 0 0,0 0,10.6", "M17.3,6.7a7.5,7.5 0 0,1 0,10.6", "M4,4a11.3,11.3 0 0,0 0,16", "M20,4a11.3,11.3 0 0,1 0,16")
    private val mic = strokeIcon("GlasmioMic", "M12,14.5a3,3 0 0,0 3,-3V6a3,3 0 0,0 -6,0v5.5A3,3 0 0,0 12,14.5z", "M6.5,11.5v0.5a5.5,5.5 0 0,0 11,0v-0.5", "M12,17.5V21")
    private val musicNote = strokeIcon("GlasmioMusicNote", "M9,18V6l10,-2v12", "M6.5,18a2.5,2.5 0 1,0 0,-5a2.5,2.5 0 1,0 0,5z", "M16.5,16a2.5,2.5 0 1,0 0,-5a2.5,2.5 0 1,0 0,5z")
    private val chevronBackward = chevronLeft
    private val chevrons = strokeIcon("GlasmioChevrons", "M7,6l6,6l-6,6", "M13,6l6,6l-6,6")

    private val progressIndicator by lazy {
        ImageVector.Builder("GlasmioProgress", 24.dp, 24.dp, 24f, 24f).apply {
            val builder = this
            val b = builder
            b.addPath(
                pathData = PathParser().parsePathString(buildString {
                    repeat(8) { spoke ->
                        val angle = spoke * PI / 4.0
                        val dx = cos(angle).toFloat()
                        val dy = sin(angle).toFloat()
                        if (spoke > 0) append(" ")
                        append("M${12f + 5.5f * dx},${12f + 5.5f * dy}")
                        append(" L${12f + 9.25f * dx},${12f + 9.25f * dy}")
                    }
                }).toNodes(),
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.5f,
                strokeLineCap = StrokeCap.Round,
            )
        }.build()
    }

    override fun resolve(systemName: String): ImageVector = when {
        systemName == "xmark" || systemName.startsWith("xmark") -> xmark
        systemName.startsWith("checkmark") -> checkmark
        systemName == "plus" || systemName.startsWith("plus.") -> plus
        systemName == "minus" || systemName.startsWith("minus.") -> minus
        systemName.startsWith("chevron.backward") || systemName.startsWith("chevron.left") -> chevronBackward
        systemName.startsWith("chevron.forward") || systemName.startsWith("chevron.right") -> chevronRight
        systemName.startsWith("chevron.up") -> chevronUp
        systemName.startsWith("chevron.down") -> chevronDown
        systemName.startsWith("arrow.backward") -> arrowBack
        systemName.startsWith("arrow.forward") -> arrowForward
        systemName.startsWith("arrow.left") -> arrowBack
        systemName.startsWith("arrow.right") -> arrowForward
        systemName.startsWith("arrow.up.arrow.down") -> swapVert
        systemName.startsWith("arrow.up") -> arrowUp
        systemName.startsWith("arrow.down") -> arrowDown
        systemName == "progress.indicator" -> progressIndicator
        systemName.startsWith("arrow.clockwise") || systemName.startsWith("arrow.triangle") -> refresh
        systemName.startsWith("arrow.counterclockwise") -> undo
        systemName.startsWith("arrow.uturn.backward") -> undo
        systemName.startsWith("rectangle.portrait.and.arrow") -> exitApp
        systemName.startsWith("magnifyingglass") -> search
        systemName.startsWith("house") -> home
        systemName.startsWith("gear") -> gear
        systemName.startsWith("heart") -> heart
        systemName.startsWith("star") -> star
        systemName.startsWith("person") -> person
        systemName.startsWith("play") -> play
        systemName.startsWith("pause") -> pause
        systemName.startsWith("backward") -> backward
        systemName.startsWith("forward") -> forward
        systemName.startsWith("music.note") -> musicNote
        systemName.startsWith("waveform") -> mic
        systemName.startsWith("mic") -> mic
        systemName.startsWith("radio") || systemName.startsWith("dot.radiowaves") -> radio
        systemName.startsWith("icloud") || systemName.startsWith("cloud") -> globe
        systemName.startsWith("clock") -> clock
        systemName.startsWith("exclamationmark") -> info
        systemName.startsWith("ellipsis") -> ellipsis
        systemName.startsWith("line.3.horizontal") || systemName.startsWith("list.") -> slider
        systemName.startsWith("trash") -> trash
        systemName.startsWith("pencil") -> pencil
        systemName.startsWith("square.and.arrow.up") -> share
        systemName.startsWith("doc.on.doc") -> copy
        systemName.startsWith("calendar") -> calendar
        systemName.startsWith("photo") -> image
        systemName.startsWith("camera") -> camera
        systemName.startsWith("lock") -> lock
        systemName.startsWith("eye") -> eye
        systemName.startsWith("bell") -> bell
        systemName.startsWith("info") -> info
        systemName.startsWith("questionmark") -> info
        systemName.startsWith("slider") -> slider
        systemName.startsWith("speaker") -> speaker
        systemName.startsWith("wifi") -> wifi
        systemName.startsWith("paintpalette") -> widget
        systemName.startsWith("eyedropper") -> eyedropper
        systemName.startsWith("sun") -> sun
        systemName.startsWith("moon") -> moon
        systemName.startsWith("square.stack") || systemName.startsWith("square.3.layers") -> layers
        systemName.startsWith("rectangle.3.group") -> layers
        systemName.startsWith("rectangle.bottomthird") || systemName.startsWith("inset.filled.bottomthird") -> sidebarLeft
        systemName.startsWith("sidebar.left") -> sidebarLeft
        systemName.startsWith("rectangle") || systemName.startsWith("square") -> widget
        systemName.startsWith("circle.dotted") -> circleDotted
        systemName.startsWith("circle") -> circle
        systemName.startsWith("face.smiling") -> faceSmiling
        systemName.startsWith("text") || systemName == "character" -> text
        systemName.startsWith("book") -> book
        systemName.startsWith("folder") -> folder
        systemName.startsWith("globe") || systemName.startsWith("safari") -> globe
        systemName.startsWith("sparkles") -> sparkles
        systemName.startsWith("chevron") -> chevrons
        else -> widget
    }
}

@Composable
fun GlasmioIconProvider(
    resolver: GlasmioIconResolver = MaterialGlasmioIconResolver,
    symbolTypeface: Typeface? = null,
    defaultTint: @Composable () -> Color = { LocalContentColor.current },
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalGlasmioIconResolver provides resolver,
        LocalGlasmioSymbolTypeface provides symbolTypeface,
        LocalGlasmioIconTint provides defaultTint,
        content = content,
    )
}

@Composable
internal fun GlasmioResolvedIcon(
    vector: ImageVector,
    contentDescription: String?,
    modifier: Modifier,
    tint: Color,
    size: Dp,
    mirrored: Boolean,
    alignInkToStart: Boolean,
) {
    val ink = if (alignInkToStart) remember(vector) {
        val path = vector.root.singleOrNull() as? VectorPath
        path?.let { PathParser().addPathNodes(it.pathData).toPath().getBounds() }
    } else null
    val inkAlignment = if (ink != null) Modifier.drawWithContent {
        val aspect = vector.defaultWidth.value / vector.defaultHeight.value
        val drawnWidth = minOf(this.size.width, this.size.height * aspect)
        val scale = drawnWidth / vector.viewportWidth
        val inkCenter = center.x + (ink.center.x - vector.viewportWidth / 2f) * scale
        translate(left = symbolInkCenterX(ink.width * scale, alignInkToStart) - inkCenter) {
            this@drawWithContent.drawContent()
        }
    } else Modifier
    Icon(
        vector,
        contentDescription,
        modifier.size(size).then(inkAlignment)
            .then(if (mirrored && !vector.autoMirror) Modifier.scale(-1f, 1f) else Modifier),
        tint,
    )
}

@Composable
fun GlasmioIcon(
    systemName: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalGlasmioIconTint.current(),
    size: Dp = 24.dp,
) = SfIcon(systemName, contentDescription, modifier, tint, size)
