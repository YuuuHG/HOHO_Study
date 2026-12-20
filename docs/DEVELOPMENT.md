# HOHO 的设计与构建

[项目首页](../README.md) · [操作手册](USER_GUIDE.md) · [题目文件规范](QUESTION_FORMAT.md)

HOHO 有两个独立客户端。手机使用原生触屏界面，Windows 使用侧栏、较宽的阅读区和键盘快捷键。两端共用题目格式、完整备份结构和一份动效配置，不依赖服务器或在线数据库。应用版本号独立，仓库标签 `v0.3.1` 对应 Android 0.1.18 与 Windows 0.3.1。

## 从文件到答题记录

1. **解析**：Android 的 `QuestionParser.kt` 与 Windows 的 `questions.mjs` 将 JSON、TXT 或 Markdown 规范化为题干、题型、选项、答案、分类和解析。追加导入以当前选中的题库为目标，并分配本地 ID。
2. **作答**：练习保存本轮题目顺序、当前位置与选择。复习按题目 ID 组成队列，答对后改变掌握状态，不在阅读过程中把这一题移走。考试保留独立答卷，交卷后根据每题分值汇总。分值内部用整数表示百分之一分。
3. **持久化**：手机用 Room 操作 SQLite，电脑用本地 JSON。按日期和库名统计学习量。完整备份包含 `schemaVersion`、`questions`、`studyDays`、`examResults` 和 `settings`。恢复前进行结构检查；它不是增量合并，也不是直接复制数据库。
4. **反馈**：先完成状态更新和判分，再绘制选项、统计数字和动效。两个客户端从 [tokens.json](../motion-design-system/tokens.json) 读取统一的时长和缩放参数。关闭动画不会改变答题结果。

## Android · Kotlin 原生客户端

代码在 [app/src/main/java/com/example](../app/src/main/java/com/example)。包名 `com.hoho.quiz`，最低 API 24，编译与目标 SDK 35。

| 模块 | 技术与职责 |
| --- | --- |
| `ui/screens`、`ui/dialogs`、`ui/documents` | Jetpack Compose、Material 3；拆分页面、弹窗、系统文件选择和媒体控制 |
| `ui/viewmodel`、`domain` | ViewModel、StateFlow、Kotlin Coroutines；练习轮次、复习队列、考试方案和日历聚合 |
| `data` | Room / SQLite、KSP、DAO 与 Repository；数据库结构版本 4，结构快照在 [app/schemas](../app/schemas) |
| `ui/motion`、`res/raw` | Compose 动画、Lottie Compose，使用 MediaPlayer 和 SurfaceView 播放离线 MP4 |

用 Android Studio 或命令行安装 JDK 17、Android SDK Platform 35 和 Build Tools 34.0.0。将 `ANDROID_HOME` 指向 SDK，或配置不提交的 `local.properties`。在仓库根目录使用自带的 Gradle 8.9 Wrapper：

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
.\gradlew.bat :app:assembleRelease
```

调试包在 `app/build/outputs/apk/debug/`。Release 输出在 `app/build/outputs/apk/release/`，分发时用 Android SDK 的 zipalign、apksigner 对齐、签名并验证。仓库不存放签名密钥。覆盖安装要求包名与签名兼容；当前分发包为关闭调试的 Release 构建，为旧用户升级沿用原 Android Debug 证书。自行构建不保证能覆盖已安装的版本。

## Windows · Electron 客户端

代码在 [desktop](../desktop)。Electron 45.8.1 提供桌面窗口与 Chromium 渲染环境；界面采用 HTML、CSS 和 JavaScript，不需要 Android 模拟器。

- `main.cjs` 负责窗口、文件对话框和本地存储，`preload.cjs` 通过受限接口连接页面。窗口打开上下文隔离和沙箱，页面不直接访问 Node.js。
- `core.mjs`、`study.mjs` 与 `questions.mjs` 处理判分、练习、考试、题库与日历。`storage.cjs` 管理本地文件。便携版使用程序旁的 `data`，安装版使用当前用户的数据目录。
- `ui/` 提供页面与交互。Motion Mini 负责切页与切题，Anime.js 更新进度，Ola 插值统计数字，Lottie Web 显示答对对勾。esbuild 将用到的代码与许可清单打包到本地。
- Electron Packager 生成 Windows x64 程序，应用文件写入 ASAR，视频放到解包资源目录。PowerShell / .NET 生成便携 ZIP；NSIS 生成当前用户安装程序和卸载程序。

构建使用 Windows x64、Node.js 24、npm 和 NSIS 3.13。将 `makensis.exe` 加入 PATH 或用 `MAKENSIS` 指定完整路径。进入 `desktop` 目录执行：

```powershell
npm ci
npm test
npm run test:ui
npm run test:study-ui
npm run test:motion
npm run release
npm run test:release
```

开发时用 `npm start` 启动；测试使用 Node.js 测试运行器与 Playwright。成品位于 `desktop/dist/0.3.1/`。重复打包前应先移开上一份输出，不要在运行过的便携目录上直接压缩发布。构建阶段首次下载依赖需要联网，用户运行应用不需要。

## 演示与分发边界

演示使用独立的示例环境采集交互，再由 React、TypeScript 与 Remotion 编排时间线、字幕和画面，分别输出竖屏和横屏 MP4。应用和首页直接使用渲染后的文件，不需要视频制作环境。详见[动效与无障碍规范](../motion-design-system/README.md)。

Android 构建不从主 assets 目录打包题目；Windows 的 [文件清单](../desktop/scripts/release-files.cjs) 限制 ASAR 内容，[发行脚本](../desktop/scripts/prepare-delivery.mjs) 再核对运行库与媒体文件。测试只用合成数据。发布前需从空数据目录启动、导入再复习，并检查旧数据可重新打开。只分发应用和校验清单，不分发开发机的数据库、个人备份、题源、签名密钥或已使用过的 data 目录。
