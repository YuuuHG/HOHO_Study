# HOHO Desktop

Windows 10/11 x64 离线学习软件。安装版和便携版功能相同，**均不包含题库或个人记录**。使用成品不需要另装 Electron、Node.js 或 Android 模拟器。

## 选择版本

| 版本 | 首次使用 | 学习数据 |
| --- | --- | --- |
| Portable ZIP | 完整解压到可写目录，双击 `HOHO.exe`，不要直接在 ZIP 中运行 | 程序旁的 `data\`，关闭程序后整包移动 |
| Setup EXE | 运行安装程序，只安装到当前用户的 `%LOCALAPPDATA%\Programs\HOHO`，从开始菜单打开 | `%LOCALAPPDATA%\HOHO\data`，升级和卸载均保留 |

安装版与便携版不共享目录。升级、迁移或重装前请先导出完整备份。若要在便携版之间迁移，也可关闭两个程序，再把旧版 `data\` 复制到尚未启动的新版程序旁。不要只复制 EXE。Windows 发行文件未签名，请先核对发布页提供的 SHA-256。

## 日常操作

1. 初次打开显示空的「我的题库」。可直接点「导入题目」，也可先点「新建题库」自定义名称。请选择自己制作或有权使用的 JSON、TXT、Markdown 文件。题目导入为追加，不清除学习进度。
2. 右上角切换全局题库。日历可切换当前库或全部题库，查看当日各库作答量。练习可选顺序、随机或分类；切题与重启保留本轮作答。数字键 1–9 选答案，Enter 确认多选，方向键左右切题。
3. 复习可筛选、搜索、按序重做错题。答对后仍保留历史错题；「重置错题」清除当前库的错误记录和掌握标记，保留收藏和练习进度。模拟考试支持按题型设置数量、每题分值与时长，交卷后可复盘。
4. 「设置与数据」中可调整主题、字号、界面动效和提醒。提醒仅在程序打开时显示。可在「离线学习视频」观看 53 秒的横版使用演示，播放、拖动与倍速均不影响学习记录。
5. 通过完整 JSON 备份在 Windows 与 Android 间手动迁移。**恢复备份会整体替换数据，不会合并**，请先备份两端。桌面端恢复前保留 `import-before-时间戳.json`。空题库不能导出或恢复为完整备份。错题导出仅含历史错题，不代替完整备份。

可在「设置与数据 → 打开数据目录」找到 `hoho.json` 和上一次保存的 `hoho.previous.json`。遇到异常请先关闭程序并复制整个数据目录。软件不提供云同步。

## 开发与发布

- `main.cjs`、`preload.cjs`：Electron 主进程、文件选择器和固定 IPC 接口。渲染进程使用上下文隔离与沙箱，不直接访问系统文件。
- `storage.cjs`：临时文件写入、本地 JSON 与上一版快照。已有数据损坏时不自动覆盖。
- `core.mjs`、`study.mjs`、`questions.mjs`：题目格式、判分、记录、日历、题库管理、考试与备份逻辑。
- `ui/`：桌面侧栏、键盘操作、阅读区、主题和本地视频。Motion、Anime.js、Ola 和 Lottie Web 由 esbuild 打包，本地动效参数见 `../motion-design-system/tokens.json`。
- `scripts/package.cjs` 使用 Electron Packager 从空白临时目录打包。仅复制 `scripts/release-files.cjs` 列出的应用文件，并逐一比对归档内容。不要把个人数据或自行导入的题库放进通用分发包。

构建环境：Windows x64、Node.js 24、npm。完整发行还需 NSIS Unicode 3（本版使用 3.13）；将 `makensis.exe` 加入 PATH，或设置 `MAKENSIS` 为其绝对路径。请在桌面项目目录运行：

```powershell
npm ci
npm test
npm run test:ui
npm run test:study-ui
npm run release
npm run test:motion -- --packaged
npm run test:release
```

`npm start` 用于开发预览；`npm run package` 只生成未压缩的 Windows 程序目录。`npm run release` 包含该步骤，随后生成 ZIP 与 Setup EXE，输出到 `dist/<版本号>/`。重新构建前请移走旧的构建目录，尤其是已经运行过、可能含有学习数据的目录。

测试使用隔离临时目录和合成数据。成品测试会真实解压便携包，并在临时目录静默安装、覆盖安装及卸载，跳过开始菜单和卸载注册表写入。
