# HOHO Motion Design System

Android 0.1.18 / Windows 0.3.1 · 交互规范 1.0

两个客户端只维护一份数值来源：`tokens.json`。Android 用 Gradle 编译到 `BuildConfig.MOTION_*`，Windows 用 esbuild 内联为离线资源。两端的「界面动效 → 查看动效说明」从同一组值生成，修改时无需手动同步两个设置页。改完配置要重新构建两个客户端；已安装软件不读取外部配置。

## 交互约定

| 行为 | 参数 | 画面与中断规则 |
|---|---|---|
| 按下 | pressMs 80，pressScale 0.98 | 以中心收缩；松手或滚动取消时回到原尺寸，不缩减点击范围。 |
| 选择选项 | optionMs 120 | 背景和选择标志过渡。考试未交卷不显示对错图标。 |
| 导航 | tabMs 180 | 指示器沿栏移动，手机横向、电脑纵向。文字与图标保持清晰。 |
| 切题 | questionMs 150 | 新题轻移淡入。旧题不可再次点按，不锁住下一题。 |
| 打开弹窗 | dialogMs 180，dialogScale 0.96 | 从中心淡入放大，关闭立即可用。正文过长只滚动正文。 |
| 切换月份 | calendarMs 180 | 下一月从右、上一月从左出现，再点同月日期不滑动。 |
| 统计 | numberMs 200 | 仅视觉数字插值，读屏和存储始终使用真实值。倒计时不补间。 |
| 翻题进度 | progressMs 180 | 从当前可见值过渡到目标题位。 |
| 新答对 | checkMs 200 | 单次本地对勾；回看已有答案不重播。静态时保留图标与文字。 |
| 庆祝 | 首页 180 + 4150，考试 280 + 4100 毫秒 | 喷射与落下相互独立。首页本库当日达到 30 题；礼花跨页保留，未结束再回首页不叠加、不排队。无震动。 |
| 过长题库名 | bankScrollMs 8000，bankPauseMs 1600 | 宽度不足才往返移动，支持暂停或手动查看。 |

## 视觉与可访问性

- 低饱和蓝白，标题深墨蓝，蓝色强调操作；深色使用亮文字及低明度蓝面板。正确、错误和选中状态同时给出文字或符号。标题、正文使用系统字体，数字列使用等宽数字。
- 页面用留白与分隔线区分内容。手机以 16dp 为主要边距，内部分组间距 8–12dp；仅底部 Deco 模糊背景，图标与文字不模糊。电脑保留侧栏和键鼠焦点，主要边距 24–44px，内容最大宽度 1080px。
- 答后正文不限制行数。非空时保留「完整解析」；复习未揭晓与考试未交卷时不提前显示答案。视频先分配安全区和控制栏，再按剩余空间等比缩放。极矮窗口允许隐藏时间文字，读屏仍能访问。
- 手动关闭、系统减少动效或者低资源（Android 低 RAM；桌面报告内存不超过 2 GB 或逻辑核心不超过 2 个）时使用静态反馈，不改变用户保存的开关。震动仅在手机独立管理，不与动画绑定。

## 实现与维护

- Android：`app/build.gradle.kts`、`ui/motion/Controls.kt`、`ui/screens/HohoMotion.kt`、`MotionGuide.kt`、`QuizAnimations.kt`。原生 Compose 和 Lottie，无 WebView。统计回调、答题判定和考试时钟不依赖动画的完成。
- Windows：`desktop/ui/motion.js` 负责调度和销毁，Motion Mini 切页与切题，Anime.js 进度，Ola 统计，Lottie Web Light 离线对勾。导航、日历、选项使用浏览器原生动画；`celebration.js` 在页面之外绘制不拦截输入的礼花。
- 审核时先关动效再做同一操作，确认结果、计分与焦点一样。再检查快速连点、切走后返回、换月、字号放大和深浅色。视频选择、播放、拖动和退出须保持独立。
- Android：在仓库根目录运行 `gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`。
- Windows：在 desktop 目录运行 `npm.cmd test`、`npm.cmd run test:ui`、`npm.cmd run test:study-ui`、`npm.cmd run test:motion`。打包后再运行 `node tests/motion-smoke.cjs --packaged`。
