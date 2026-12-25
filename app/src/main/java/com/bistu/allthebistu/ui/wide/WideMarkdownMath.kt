package com.bistu.allthebistu.ui.wide

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONObject

/**
 * 用本地 KaTeX + marked 把 AI 回复里的 Markdown 和 LaTeX 公式真正排版出来。
 * 资源在 assets/katex（MIT 许可，离线可用）。
 *
 * 关键细节：
 * - `root.scrollHeight` 在 `width=device-width` 视口下是 CSS px（等价于 Android `dp`），
 *   因此直接以 `.dp` 作为 Compose 高度，避免按屏幕 density 缩小导致内容被截断。
 * - 先保护代码围栏/行内代码，再保护 `$$` / `\[...\]` / `\(...\)` / `$...$` 公式，
 *   最后交给 marked 解析 Markdown 并用 KaTeX 渲染公式，确保 `$` 在代码块中不被误解析、
 *   且行内 `$...$` 不会吞掉前导字符。
 * - 禁用焦点抢占，并在 `onRelease` 中销毁 WebView，防止 LazyColumn 滚动卡顿与内存泄漏。
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun AiMathMarkdown(
    markdown: String,
    color: androidx.compose.ui.graphics.Color,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    // 估算一个合理的初始高度（dp），避免 WebView 首次测量为 1dp 时触发多次跳动
    val estimatedDp = remember(markdown, compact) {
        val lines = markdown.lines().size.coerceAtLeast(1)
        val perLine = if (compact) 22 else 24
        (lines * perLine).coerceIn(24, 320)
    }
    var heightDp by remember(markdown, compact) { mutableIntStateOf(estimatedDp) }
    val colorHex = String.format("#%06X", 0xFFFFFF and color.toArgb())
    val fontSize = if (compact) 14f else 15f
    val lineHeight = if (compact) 21.5f else 23f
    val html = remember(markdown, colorHex, compact) {
        buildHtml(markdown, colorHex, fontSize, lineHeight)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp.coerceAtLeast(20).dp)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val web = object : WebView(ctx) {
                    // 仅用于自适应高度渲染 Markdown；不能让 WebView 吞掉纵向滑动手势，
                    // 否则 LazyColumn 无法在 AI 回复区域拖动滚动。
                    override fun dispatchTouchEvent(ev: android.view.MotionEvent?): Boolean = false
                    override fun onTouchEvent(event: android.view.MotionEvent?): Boolean = false
                }
                web.apply {
                    setBackgroundColor(AndroidColor.TRANSPARENT)
                    isVerticalScrollBarEnabled = false
                    isHorizontalScrollBarEnabled = false
                    isFocusable = false
                    isFocusableInTouchMode = false
                    isClickable = false
                    isLongClickable = false
                    overScrollMode = WebView.OVER_SCROLL_NEVER
                    settings.javaScriptEnabled = true
                    settings.allowFileAccess = true
                    settings.domStorageEnabled = false
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            view?.evaluateJavascript("window.__reportHeight && window.__reportHeight()", null)
                        }
                    }
                    addJavascriptInterface(object {
                        @JavascriptInterface
                        fun onHeight(cssHeight: Int) {
                            post {
                                if (cssHeight > 0 && cssHeight != heightDp) {
                                    heightDp = cssHeight
                                }
                            }
                        }
                    }, "AndroidHeight")
                }
            },
            update = { web ->
                if (web.tag != html) {
                    web.tag = html
                    web.loadDataWithBaseURL(
                        "file:///android_asset/katex/",
                        html,
                        "text/html",
                        "utf-8",
                        null
                    )
                }
            },
            onRelease = { web ->
                runCatching {
                    web.stopLoading()
                    web.removeJavascriptInterface("AndroidHeight")
                    web.destroy()
                }
            }
        )
        // 覆盖一层不消费事件的 Compose 命中层：触摸由父 LazyColumn 接管滚动，
        // 避免 AndroidView 互操作在部分机型/ROM 上仍然截走上下滑手势。
        Box(
            modifier = Modifier
                .matchParentSize()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent(PointerEventPass.Initial)
                        }
                    }
                }
        )
    }
}

internal fun buildAiMarkdownHtml(
    markdown: String,
    colorHex: String,
    fontSize: Float,
    lineHeight: Float
): String = buildHtml(markdown, colorHex, fontSize, lineHeight)

private fun buildHtml(markdown: String, colorHex: String, fontSize: Float, lineHeight: Float): String {
    val quoted = JSONObject.quote(markdown)
    return """
<!DOCTYPE html>
<html><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
<link rel="stylesheet" href="katex.min.css">
<style>
html,body{margin:0;padding:0;background:transparent;color:$colorHex;
 font-family:-apple-system,'Noto Sans SC','MiSans',sans-serif;font-size:${fontSize}px;line-height:${lineHeight}px;
 word-wrap:break-word;overflow-wrap:anywhere;-webkit-text-size-adjust:100%;}
#content > :first-child{margin-top:0}
#content > :last-child{margin-bottom:0}
p{margin:0 0 8px 0}
ul,ol{margin:4px 0 8px 0;padding-left:20px}
li{margin:2px 0}
h1,h2,h3,h4{margin:10px 0 6px 0;line-height:1.35;font-weight:600}
h1{font-size:1.25em}h2{font-size:1.15em}h3,h4{font-size:1.05em}
code{font-family:monospace;background:rgba(128,128,128,.16);padding:1px 4px;border-radius:4px;font-size:0.92em}
pre{background:rgba(128,128,128,.16);padding:10px;border-radius:8px;overflow-x:auto;margin:6px 0}
pre code{background:transparent;padding:0}
blockquote{margin:4px 0 8px 0;padding-left:10px;border-left:2px solid rgba(128,128,128,.4);opacity:.88}
table{display:block;overflow-x:auto;border-collapse:collapse;margin:8px 0;max-width:100%}
th,td{border:1px solid rgba(128,128,128,.3);padding:5px 9px;white-space:nowrap}
hr{border:none;border-top:1px solid rgba(128,128,128,.3);margin:10px 0}
.katex{font-size:1.05em}
.katex-display{margin:8px 0;overflow-x:auto;overflow-y:hidden;padding:2px 0}
</style></head>
<body><div id="content"></div>
<script src="katex.min.js"></script>
<script src="auto-render.min.js"></script>
<script src="marked.min.js"></script>
<script>
(function(){
  var root = document.getElementById('content');
  var src = $quoted;
  var codeStore = [];
  var mathStore = [];
  // 1) 先保护代码块与行内代码，避免代码里的 $ 符号被当成公式
  src = src.replace(/```[\s\S]*?```/g, function(m) {
    codeStore.push(m);
    return '\u0002CODE' + (codeStore.length - 1) + '\u0002';
  });
  src = src.replace(/`[^`\n]+`/g, function(m) {
    codeStore.push(m);
    return '\u0002CODE' + (codeStore.length - 1) + '\u0002';
  });
  // 2) 保护公式段（块级优先，行内 $...$ 正确保留前导字符）
  function protectSingle(re, display) {
    src = src.replace(re, function(m, inner) {
      mathStore.push({ tex: inner, display: display });
      return '\u0001KATEX' + (mathStore.length - 1) + '\u0001';
    });
  }
  protectSingle(/\$\$([\s\S]+?)\$\$/g, true);
  protectSingle(/\\\[([\s\S]+?)\\\]/g, true);
  protectSingle(/\\\(([\s\S]+?)\\\)/g, false);
  src = src.replace(/(^|[^\\$])\$([^$\n]+?)\$/g, function(m, prefix, inner) {
    mathStore.push({ tex: inner, display: false });
    return prefix + '\u0001KATEX' + (mathStore.length - 1) + '\u0001';
  });
  // 3) 还原代码段交给 marked 正常渲染 Markdown
  src = src.replace(/\u0002CODE(\d+)\u0002/g, function(m, idx) {
    return codeStore[+idx] || '';
  });
  try {
    var parsed = marked.parse(src);
    // 防御性去除可能混入的 <script> 标签
    parsed = parsed.replace(/<script[\s\S]*?<\/script>/gi, '');
    root.innerHTML = parsed;
  } catch(e) {
    root.innerHTML = '';
    root.textContent = $quoted;
  }
  // 4) 用 KaTeX 渲染占位公式
  try {
    var html = root.innerHTML;
    root.innerHTML = html.replace(/\u0001KATEX(\d+)\u0001/g, function(m, idx) {
      var item = mathStore[+idx];
      if (!item) return '';
      try {
        return katex.renderToString(item.tex, { displayMode: item.display, throwOnError: false });
      } catch (e) {
        return item.tex;
      }
    });
  } catch(e) {
    try {
      root.textContent = $quoted;
      renderMathInElement(root, {
        delimiters: [
          {left: "$$", right: "$$", display: true},
          {left: "\\[", right: "\\]", display: true},
          {left: "\\(", right: "\\)", display: false},
          {left: "$", right: "$", display: false}
        ],
        throwOnError: false
      });
    } catch (e2) {}
  }
  var lastReported = 0;
  window.__reportHeight = function(){
    var rect = root.getBoundingClientRect();
    var h = Math.ceil(Math.max(rect.height, root.scrollHeight, document.body.scrollHeight)) + 6;
    if (h > 0 && h !== lastReported) {
      lastReported = h;
      AndroidHeight.onHeight(h);
    }
  };
  window.__reportHeight();
  requestAnimationFrame(window.__reportHeight);
  if (document.fonts && document.fonts.ready) {
    document.fonts.ready.then(function(){
      requestAnimationFrame(window.__reportHeight);
    });
  }
  if (window.ResizeObserver) {
    try {
      new ResizeObserver(function(){ window.__reportHeight(); }).observe(root);
    } catch (e) {}
  }
  setTimeout(window.__reportHeight, 120);
  setTimeout(window.__reportHeight, 450);
  window.onload = window.__reportHeight;
})();
</script></body></html>
""".trimIndent()
}
