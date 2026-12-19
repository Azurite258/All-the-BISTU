package com.bistu.allthebistu.ui.theme

import android.graphics.Typeface
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.bistu.allthebistu.data.log.AppLog
import java.io.File

/**
 * 全局字体：探测设备自带的品牌字体（小米 MiSans、OPPO Sans、vivo Sans、
 * 荣耀 Honor Sans、华为 HarmonyOS Sans），有就用系统对应字体，没有就回退系统默认字体。
 *
 * 不再随包内置字体文件：用系统自带品牌字体既能保持各品牌机型的原生观感，
 * 也避免 20MB 可变字体把 APK 撑大近一倍。
 *
 * ── 解析顺序（按可靠性排序）──
 *  1. 读 `/system/fonts` 找品牌字体文件（如 `MiSansVF.ttf`、`OPPOSans-Regular.ttf`、
 *     `VivoSans-Bold.ttf`、`HonorSans-Medium.ttf`）。优先用可变字体（一个文件覆盖
 *     400/500/600/700 四档字重），否则用静态多档文件。
 *  2. 读不到文件时，按品牌字体族名（"MiSans"、"OPPOSans"、"VivoSans" 等）试一次
 *     `Typeface.create`。族名不存在时系统会落回默认 family，实例与 `sans-serif`
 *     相同 —— 这正是「不支持」的判据。
 *  3. 都没有（非品牌设备 / 模拟器）就使用 [FontFamily.Default]，不让首帧崩掉。
 *
 * 兼容性：保留原有 MiSans 纯函数（`isMiSansFileName` / `pickMiSansFonts`）
 * 供已有单测与调用方使用，内部逻辑统一走多品牌规范表。
 */
object AppFont {

    private const val TAG = "AppFont"

    /** 系统字体目录。所有 Android 设备都有，且对 App 世界可读 */
    private const val SYSTEM_FONT_DIR = "/system/fonts"

    /**
     * 需要覆盖的字重，和 [Typography] 里实际用到的四档严格对齐：
     * 正文 Normal / 按钮与标签 Medium / 卡片标题 SemiBold / 页面大标题 Bold。
     *
     * 少一档的后果：Compose 会拿最近的邻档去「假加粗」，
     * 标题会糊成一团，反而不如用系统默认。
     */
    private val NEEDED_WEIGHTS = listOf(
        FontWeight.Normal,
        FontWeight.Medium,
        FontWeight.SemiBold,
        FontWeight.Bold
    )

    /**
     * 全局字体族。**只求值一次**（lazy 默认就是 SYNCHRONIZED），
     * 因为每次访问都是一次磁盘探测 + 最多几次 Typeface 构建。
     */
    val family: FontFamily by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        runCatching { resolve() }.getOrElse { error ->
            // Typeface 解析失败宁可退回默认字体，也不能让首帧崩掉：
            // 字体是装饰，不是功能
            AppLog.w(
                TAG,
                "品牌字体加载失败，退回系统字体：" +
                    "${error.javaClass.simpleName}: ${error.message}"
            )
            FontFamily.Default
        }
    }

    /** 实际生效的字体来源，写进诊断日志，方便确认「到底有没有用上」 */
    @Volatile
    var source: String = "系统默认"
        private set

    private fun resolve(): FontFamily {
        resolveSystem()?.let { return it }
        AppLog.i(TAG, "未发现系统品牌字体，使用系统默认字体")
        return FontFamily.Default
    }

    private fun resolveSystem(): FontFamily? {
        val dir = File(SYSTEM_FONT_DIR)
        val fileNameList = runCatching { dir.list()?.toList().orEmpty() }
            .getOrDefault(emptyList())
        val picked = pickBrandFont(fileNameList)

        if (picked != null) {
            val label = picked.spec.label
            val files = picked.fileNames.map { File(dir, it) }.filter { it.canRead() }
            if (files.isEmpty()) {
                // 常见于列目录成功但文件权限收紧的定制系统
                AppLog.w(TAG, "找到 $label 文件名但读不到内容：${picked.fileNames}，改试字体族名")
            } else {
                // 先可变字体（一个文件覆盖全部字重）——不行再退回静态字体
                files.firstOrNull { isVariableFontFileName(it.name) }?.let { variable ->
                    familyFromVariableFont(variable)?.let {
                        source = "$label（系统可变字体 ${variable.name}）"
                        AppLog.i(TAG, "已启用系统品牌字体：$source")
                        return it
                    }
                    AppLog.w(TAG, "可变字体的 wght 轴不可用，改试静态字体：${variable.name}")
                }

                val statics = files.filter { !isVariableFontFileName(it.name) }
                familyFromStaticFiles(statics)?.let {
                    source = "$label（系统静态 ${statics.size} 档）"
                    AppLog.i(TAG, "已启用系统品牌字体：$source")
                    return it
                }

                AppLog.w(TAG, "$label 字体文件解析失败：${picked.fileNames}，改试字体族名")
            }
        }

        byBrandFamilyName()?.let { (spec, family) ->
            source = "${spec.label}（系统字体族名）"
            AppLog.i(TAG, "已启用系统品牌字体：$source")
            return family
        }
        return null
    }

    /**
     * 真·预加载校验。
     *
     * 这一步不能省：Compose 的 `Font(file)` 在**构造时**并不读文件
     * （`AndroidFileFont.init` 传的是 null context，加载器直接返回 null），
     * 真正的 `Typeface.Builder().build()` 发生在首次绘制，
     * 而且那里失败会 `throwIllegalStateException("Cannot create Typeface")` —— 直接崩，不是降级。
     *
     * 所以宁可在这里同步试一次：过了才交给 Compose，不过就老老实实用系统字体。
     * 顺带把 Typeface 的 native 缓存热起来，首帧少卡一下。
     */
    private fun canLoad(file: File, variationSettings: String? = null): Boolean =
        runCatching {
            val builder = Typeface.Builder(file)
            if (variationSettings != null) {
                builder.setFontVariationSettings(variationSettings)
            }
            builder.build()
        }.isSuccess

    /**
     * 可变字体：一个文件给出全部字重。
     *
     * `Font(file, weight)` 的 `variationSettings` 默认就是
     * `FontVariation.Settings(weight, style)`，会翻译成 `wght` 轴设置，
     * 所以这里不需要手动碰 Typeface.Builder。
     */
    private fun familyFromVariableFont(file: File): FontFamily? {
        // 用 500 试探：wght 轴存在的话这一档必然成立；
        // 不存在时有的机型会抛 IllegalArgumentException，有的会静默忽略，两种情况都拦得住
        if (!canLoad(file, "'wght' 500")) return null

        val fonts = NEEDED_WEIGHTS.mapNotNull { weight ->
            runCatching { Font(file, weight) }.getOrNull()
        }
        return if (fonts.isEmpty()) null else FontFamily(fonts)
    }

    /**
     * 静态字体：一个文件一档字重，按文件名认字重。
     *
     * 同一字重出现多次时只留第一个（例如同时有 `MiSans-Bold.ttf` 和
     * `MiSansHeavy.ttf` 都解析成 700 的情况），避免 FontFamily 里出现重复档位。
     */
    private fun familyFromStaticFiles(files: List<File>): FontFamily? {
        val usedWeights = mutableSetOf<Int>()
        val fonts = files.mapNotNull { file ->
            val weight = weightOfFontFileName(file.name)
            if (!usedWeights.add(weight.weight)) return@mapNotNull null
            if (!canLoad(file)) {
                AppLog.w(TAG, "字体文件无法加载，跳过：${file.name}")
                return@mapNotNull null
            }
            runCatching { Font(file, weight) }.getOrNull()
        }
        return if (fonts.isEmpty()) null else FontFamily(fonts)
    }

    private fun byBrandFamilyName(): Pair<BrandFontSpec, FontFamily>? {
        val fallback = runCatching { Typeface.create("sans-serif", Typeface.NORMAL) }
            .getOrNull() ?: return null
        for (spec in BRAND_FONT_SPECS) {
            for (familyName in spec.familyNames) {
                val probe = runCatching { Typeface.create(familyName, Typeface.NORMAL) }
                    .getOrNull() ?: continue
                // 族名不存在时系统直接把默认 family 还给你，两次拿到的 native 实例相等。
                // 注意这也覆盖了「系统默认字体本来就是该品牌字体」的情况 —— 那种情况下
                // 继续用 FontFamily.Default，渲染出来照样是该品牌字体，不会变差。
                if (probe == fallback) continue
                val family = runCatching { FontFamily(probe) }.getOrNull() ?: continue
                return spec to family
            }
        }
        return null
    }
}

// ══════════════════════════════════════════════════════════════════════
// 纯函数：只吃文件名列表，不碰 Android API，便于 JVM 单测
// ══════════════════════════════════════════════════════════════════════

/** 能被 Typeface 直接吃下的扩展名 */
private val FONT_EXTENSIONS = setOf("ttf", "otf", "ttc")

/**
 * 一个系统品牌字体的探测规范。
 *
 * @param label 展示/日志名，如 `MiSans`
 * @param familyNames 系统 fonts.xml 可能注册的族名，用于按名探测兜底
 * @param fileTokens 文件名归一化（小写且去掉符号）后包含的标识串
 */
internal data class BrandFontSpec(
    val label: String,
    val familyNames: List<String>,
    val fileTokens: List<String>
)

/** 一次成功挑选结果：命中的品牌规范 + 排序后的候选文件名 */
internal data class BrandFontPick(
    val spec: BrandFontSpec,
    val fileNames: List<String>
)

/**
 * 支持的品牌字体（也是多品牌同时命中时的优先级）：
 * 小米 MiSans、OPPO Sans、vivo Sans、荣耀 Honor Sans、华为 HarmonyOS Sans。
 */
internal val BRAND_FONT_SPECS: List<BrandFontSpec> = listOf(
    BrandFontSpec(
        label = "MiSans",
        familyNames = listOf("MiSans", "MiSans VF", "MiSans Variable"),
        fileTokens = listOf("misans")
    ),
    BrandFontSpec(
        label = "OPPO Sans",
        familyNames = listOf("OPPOSans", "OPPO Sans"),
        fileTokens = listOf("opposans")
    ),
    BrandFontSpec(
        label = "vivo Sans",
        familyNames = listOf("VivoSans", "vivo Sans", "Vivo Sans"),
        fileTokens = listOf("vivosans")
    ),
    BrandFontSpec(
        label = "Honor Sans",
        familyNames = listOf("HonorSans", "Honor Sans", "HONOR Sans"),
        fileTokens = listOf("honorsans")
    ),
    BrandFontSpec(
        label = "HarmonyOS Sans",
        familyNames = listOf("HarmonyOS Sans", "HarmonyOS_Sans", "HarmonyOS Sans SC"),
        fileTokens = listOf("harmonyossans")
    )
)

private fun normalizedFontName(fileName: String): String =
    fileName.lowercase().filter { it.isLetterOrDigit() }

private fun hasFontExtension(fileName: String): Boolean =
    fileName.substringAfterLast('.', "").lowercase() in FONT_EXTENSIONS

private fun matchesSpec(fileName: String, spec: BrandFontSpec): Boolean {
    if (!hasFontExtension(fileName)) return false
    val normalized = normalizedFontName(fileName)
    return spec.fileTokens.any { normalized.contains(it) }
}

/** 文件名是不是任意一个支持品牌的字体（大小写不敏感，必须是字体后缀） */
internal fun isBrandFontFileName(fileName: String): Boolean =
    BRAND_FONT_SPECS.any { matchesSpec(fileName, it) }

/** 文件名是不是一个 MiSans 字体（大小写不敏感，必须是字体后缀） */
internal fun isMiSansFileName(fileName: String): Boolean =
    hasFontExtension(fileName) && normalizedFontName(fileName).contains("misans")

/**
 * 是不是可变字体（Variable Font）。
 *
 * 小米系统里叫 `MiSansVF.ttf`，少数版本是 `MiSans-VF.ttf` / `MiSansVariable.ttf`，
 * OPPO / vivo / 荣耀 / 华为也可能用 `*-VF.ttf` / `*Variable.ttf`，几种写法都覆盖。
 */
internal fun isVariableFontFileName(fileName: String): Boolean =
    fileName.contains("vf", ignoreCase = true) ||
        fileName.contains("variable", ignoreCase = true)

/**
 * 从一组系统字体文件名里挑出第一个命中的品牌字体，并把候选排好序。
 *
 * 规则：
 *  - 按 [BRAND_FONT_SPECS] 顺序找第一个有文件命中的品牌
 *  - 可变字体排第一（一个文件覆盖全部字重，字重过渡还连续）
 *  - 静态字体按字重从细到粗跟在后面 —— 它们是可变字体失败时的备胎，
 *    **不能因为「发现了 VF」就把它们丢掉**：VF 的 wght 轴在个别定制系统上设不进去，
 *    那种情况下唯一的退路就是静态文件
 *  - 什么都没有 → null
 */
internal fun pickBrandFont(fileNames: List<String>): BrandFontPick? {
    for (spec in BRAND_FONT_SPECS) {
        val candidates = fileNames.filter { matchesSpec(it, spec) }.distinct()
        if (candidates.isNotEmpty()) {
            return BrandFontPick(spec, orderFontCandidates(candidates))
        }
    }
    return null
}

/**
 * 从一组文件名里挑出要用的 MiSans，按「先试谁」排序。
 * 保留旧函数签名，供已有调用方与单测兼容。
 */
internal fun pickMiSansFonts(fileNames: List<String>): List<String> =
    orderFontCandidates(fileNames.filter { isMiSansFileName(it) }.distinct())

private fun orderFontCandidates(candidates: List<String>): List<String> {
    if (candidates.isEmpty()) return emptyList()
    val (variable, statics) = candidates.partition { isVariableFontFileName(it) }
    return variable.sorted() + statics.sortedWith(
        compareBy({ weightOfFontFileName(it).weight }, { it.lowercase() })
    )
}

/**
 * 从文件名猜字重。
 *
 * 判断顺序不能随便改：`SemiBold` 里含 `Bold`、`ExtraLight` 里含 `Light`，
 * 先粗后细地写会让「半粗」被认成「粗」——Title 和 Body 的层次就全塌了。
 */
internal fun weightOfFontFileName(fileName: String): FontWeight {
    val name = fileName.lowercase()
    val stem = name.substringBeforeLast('.')
    return when {
        name.contains("thin") -> FontWeight.Thin
        name.contains("extralight") || name.contains("ultralight") -> FontWeight.ExtraLight
        name.contains("semilight") || name.contains("demilight") -> FontWeight.Light
        name.contains("light") -> FontWeight.Light
        name.contains("semibold") || name.contains("demibold") -> FontWeight.SemiBold
        name.contains("extrabold") || name.contains("ultrabold") -> FontWeight.ExtraBold
        name.contains("heavy") || name.contains("black") -> FontWeight.Black
        name.contains("bold") || stem.endsWith("-b") || stem.endsWith("-bd") -> FontWeight.Bold
        name.contains("medium") || stem.endsWith("-m") || stem.endsWith("-md") -> FontWeight.Medium
        stem.endsWith("-r") || stem.endsWith("-rg") || stem.endsWith("-regular") -> FontWeight.Normal
        else -> FontWeight.Normal
    }
}
