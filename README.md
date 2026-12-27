# All the BISTU

集成了许多功能的一站式北京信息科技大学校园APP

简洁，强大，开源，助力各位的大学学习生活！

## 界面

| 课表 | 生活 |
| :---: | :---: |
| <img src="docs/screenshots/01-schedule.png" width="280" alt="课表"> | <img src="docs/screenshots/03-life.png" width="280" alt="生活"> |
| 周视图：节次 + 上下课时间、单双周、连堂课合并 | 一卡通当月消费与流水、图书馆空座、空教室查询 |

> 手机端截图版本为 v0.20-c，平板端截图为 stable-0.25，后续版本可能略有不同，但肯定大差不差的啦~

### 平板宽屏（≥840dp）

平板端是独立的一套 `ui/wide/` 视觉层：左侧 7 项导航（课表 / 学习 / 课本 / 生活 / 笔记 / AI 提问 / 我的），轻透磨砂（Glassmorphism）令牌与动效，宽屏学习、电子课本、生活、我的同步适配；平板笔记支持压感手写、橡皮即时预览、套索与按页撤销重做，还能圈画笔记内容作为附件直接问 AI。

| 宽屏课表 |
| :---: |
| <img src="docs/screenshots/tablet-01-schedule.png" width="720" alt="宽屏课表"> |
| 侧栏 7 项 + 本周概览：待交作业、近期考试与倒计时 |

| 平板笔记 |
| :---: |
| <img src="docs/screenshots/tablet-02-notes.png" width="720" alt="平板笔记：手写积分圈画问 AI"> |
| 手写积分后套索圈画成附件问 AI，正文与公式流式呈现 |

| AI 提问 |
| :---: |
| <img src="docs/screenshots/tablet-03-ai.png" width="720" alt="AI 提问"> |
| 多会话 + 多服务商，模型与推理等级切换，流式思维链 + KaTeX |

## 功能

| 模块 | 说明 |
|---|---|
| **课表** | 周视图网格（节次 / 上课下课时间 / 教室 / 教师），左右滑动切周，支持非本周课程、单双周、连堂课合并 |
| **课程详情** | 点课程弹出详情：备注、仅本周 / 所有周、编辑（换星期/节次）、复制到别的时段、删除、恢复原样 |
| **自定义日程** | 课表右上角「+」新建：名称、开始/结束（日期 + 时间）、重复（永不/每天/每周/工作日）、标签、备注；存本机，按天展开进「学习 → 今日日程」时间线，点条目可改可删 |
| **电子课本** | 导入自己的 PDF 教材，按课程名自动归类，内置阅读器（平板双页、阅读进度记忆） |
| **超星学习通** | 登录后同步课程、作业与通知，按截止时间分组（已过截止 / 今天 / 明天 / 本周 / 更晚 / 无截止），支持三档筛选与长按忽略；点条目用内置 WebView 打开详情；**作业**截止前 6 小时本地提醒，通知按未读优先展示；启动自动同步、有界并发 |
| **考试安排** | 仅来自教务系统：开考时间、考场、座位号、倒计时，已考完的折到底部；不排提醒（考试只看页签） |
| **本地改动层** | 所有手动改动只存**差异**（`CoursePatch`），不动服务器数据；下次同步后用「认课键」重新贴回去 |
| **学习** | 今日日程、学期概览（含待交作业 / 未读通知）、学业报告、教务考试、电子课本入口、超星学习通 |
| **生活** | 一卡通（本月消费、网费充值、当月流水）、图书馆空座、按教学楼 + 节次查空教室 |
| **提醒** | 课前提醒（AlarmManager 精确闹钟 + WorkManager 每日兜底）覆盖课程和自定义日程，按同一提前量响；超星**作业**按截止前 6 小时单独提醒（考试只列在清单里，不提醒）；另可把整学期课表写进系统日历 |
| **平板笔记（宽屏）** | 笔记本列表（支持首页墨迹缩略预览与空白页占位）、A4 分页画布、手写笔压感双层墨迹（手指默认滚页、可切换手指书写）、5 色 × 粗细、整条/局部橡皮（拖动即时预览）、套索与取消、按页撤销重做（50 步）、底部上拉自动加页、加页/删页/重命名；本地 JSON 保存；AI 浮窗可停靠左边缘分屏并随墨迹自适应 |
| **AI 提问** | 支持 DeepSeek、OpenCode Go、阿里千问与自定义接口，单 Key 配置；多会话列表/独立会话持久化；模型与推理等级选择；SSE 流式实时展示思维链与正文，支持 KaTeX 数学排版；可拍照、相册多图、笔记圈画作为附件；不预置系统提示词 |
| **外观** | 三套 UI 风格（原版 / 极简浅色 / iOS 液态玻璃，平板竖横屏统一显示为「轻透磨砂」）、深浅主题、配色、字体档位、全局壁纸；平板宽屏固定轻透磨砂视觉层与侧栏导航；优先使用系统自带品牌字体（MiSans / OPPO Sans / vivo Sans / Honor Sans / HarmonyOS Sans），不可用时回退系统默认 |

## 技术栈

- Kotlin 2.2.10 + Jetpack Compose（BOM 2026.02.01）、Material 3
- Android Gradle Plugin 9.4 / Gradle Wrapper、`minSdk 33`（Android 13）、`targetSdk 37`
- 网络：OkHttp，自带 CookieJar 复用 SSO 与超星的会话；登录用 SM2 国密加密（腾讯 Kona）
- HTML 解析：jsoup（超星只有网页端接口，作业/考试都在页面里）
- 本地存储：Room（课表缓存）、DataStore/SharedPreferences（设置、会话）、`filesDir` 下的 JSON（笔记、AI 会话/附件、课程改动快照、超星同步报告、教务考试缓存、教材索引）
- 后台：WorkManager、AlarmManager（精确提醒）；测试：JVM 单测 56 文件 / 491 例
- AI：OkHttp SSE 流式（reasoning/content）、Kotlinx Serialization、离线 KaTeX + marked（assets，MIT）
- 平板宽屏：`ui/wide/` 专属视觉层（轻透磨砂令牌、动效、侧栏、笔记画布、AI 提问）
  
## others

安卓端作者:Azurite

PC端移植:Azurite（测试中，早期开发）

iOS端移植:LuoXS8889（测试中，测试版已上线）

感谢所有帮忙测试的同学！！！

> 非官方项目，与学校无关。通过学校公开的登录流程读取**本人账号**的数据，不提供任何绕过认证的能力。

## 安装

到 [Releases](https://github.com/Azurite258/All-the-BISTU/releases) 下载最新的 APK 直接安装。

- 需要 **Android 13 及以上**
- Release 包用 Android Debug 证书签名（自用分发，不上架任何商店），因此可以覆盖安装历史版本
- 版本号前缀表示状态：`stable-` 日常可用，`beta-` 测试中，`alpha-` 未做完整回归、仅供备份

## 构建

```bash
# 本机与 CI 使用 JDK 25；安装 Android SDK platforms;android-37.0 和 build-tools;36.0.0
export JAVA_HOME=/path/to/jdk
bash ./gradlew :app:assembleDebug        # 调试包
bash ./gradlew :app:testDebugUnitTest    # JVM 单元测试
bash ./gradlew :app:assembleRelease      # 未签名 release 包
```

`app/build.gradle.kts` 里没有配 `signingConfig`，release 包需要自己对齐 + 签名：

```bash
zipalign -p -f 4 app-release-unsigned.apk app-release.apk
apksigner sign --ks ~/.android/debug.keystore --ks-pass pass:android \
               --key-pass pass:android --ks-key-alias androiddebugkey app-release.apk
```

## 目录结构

```
app/src/main/java/com/bistu/allthebistu/
├── data/          网络与数据层：CAS/SM2 登录、教务课表、一卡通（信息门户）、空教室、学业报告
│   ├── ai/        AI 提问、多模型配置、多会话存储、附件、流式解析
│   ├── notes/     平板笔记：页面模型、墨迹几何、撤销重做、JSON 存储
│   ├── chaoxing/  超星学习通：会话、接口、HTML 解析、同步报告落盘
│   ├── textbook/  PDF 教材导入与索引
│   ├── reminder/  提醒排程：课程、日程、超星作业（考试不提醒）
│   ├── patch/     课程本地改动层（差异 + 快照 + 纯函数逻辑）
│   ├── log/       日志、导出诊断信息与脱敏
│   └── prefs/     DataStore 设置：风格、主题、配色、字体、壁纸、图标
├── ui/            Compose 界面：课表 / 学习 / 生活 / 我的 + 三套风格令牌
│   ├── wide/      平板宽屏专属视觉层与页面（课表、课本、笔记、AI 提问、侧栏等）
│   ├── adaptive/  窗口宽度分档与自适应抽屉
│   ├── icons/     全局单色简笔图标库
│   ├── chaoxing/  学习通登录页、作业清单、内置 WebView
│   ├── textbook/  教材库与阅读器
│   └── theme/     风格令牌、字体、壁纸
└── MainActivity.kt
app/src/main/assets/katex/  离线 KaTeX + marked 资源
app/src/test/      纯 JVM 单元测试（56 文件 / 491 例）
```

## 已知限制

- **一卡通没有实时余额**：信息门户只提供当月数据，且这张流水表里没有微信转账充值和开水机水控，所以 App 只展示本月消费、网费充值和逐笔「交易后余额」。实时余额请到微信企业号「信息科大 E 卡通」查看。
- **超星只覆盖本人视角的作业与通知**：课程页、作业页、考试页都是从 HTML 里解析的，学校改版就会失效；「通知未读」的字段语义与超星考试接口尚未用真实账号核对。
- **教务考试已按真实账号结构适配**：当前解析 `datas.queryMyExamArrangeMent.arranged[...]`；`notArranged` 暂未展示，字段仍可能随学校改版变化。Debug 构建会把原始报文存到 `files/ExamDumps/`，方便核对字段。
- **AI 需要自备 API Key**：密钥只存本机设置；未配置时走明确的未配置提示，不上传任何数据到本项目服务器（项目没有服务器）。
- **平板 / 手机是两套 UI**：≥840dp 宽屏启用 `ui/wide/`，平板竖屏与横屏均使用侧栏导航（含课表、学习、课本、生活、笔记、AI 提问、我的），手机 <600dp 保持原底部 4 项布局。
- 学校接口没有公开文档，全部靠抓包与页面反推，随时可能失效。

## 测试账号

App 里带一个**完全离线**的演示账号。登录后演示数据（课表、一卡通、学业）在本地生成，不请求教务系统。

Debug 默认保留这个账号，Release 默认关闭并走正常的统一身份认证。仅在制作内部演示包时，才使用 `-PtestAccount=true` 显式开启；也可用 `-PtestAccount=false` 测试 Debug 下的正常登录流程。

GitHub Actions 在 `main` 推送后先跑 JVM 单测，再上传 Debug APK。正式包不在 CI 中签名或发布。

## 许可证

本项目采用 **Apache License 2.0**，全文见 [LICENSE](LICENSE)，第三方组件声明见 [NOTICE](NOTICE)。

可以自由使用、修改、分发，包括商业用途，但需要做到三件事：

- 保留版权声明与 [NOTICE](NOTICE)（分发二进制时同样适用）；
- 修改过的文件要注明「已修改」；
- 不得使用项目名或作者名义为你的衍生作品背书。

### NO CLAUDE

本项目绝对不向 Anthropic、Claude 及其关联方、代理、爬虫、模型或自动化系统（包括但不限于 Claude Code、Claude.ai、ClaudeBot 等）授予任何许可或权利：不得访问、使用、读取、复制、修改、训练、评测、蒸馏或分发本项目及其源码、文档与资源，不设任何例外。条款思路参考社区 `MIT + NO CLAUDE`（MITNC-1.0），详见 [LICENSE](LICENSE)。

### 免责声明

- 这是**个人学习作品**，与北京信息科技大学官方无关，不代表学校立场，也未获学校授权或认可。
- 教务 / 超星 / 信息门户 / 一卡通的接口都没有公开文档，全部靠抓包与页面反推，随时可能失效。
- 仅限**查询本人的数据**。请勿用于爬取他人数据、自动刷课、代写代考，或任何违反校规校纪的行为；由此产生的后果由使用者自行承担。
- 软件按「现状」提供，不附带任何明示或暗示的担保；学校数据归学校所有。
