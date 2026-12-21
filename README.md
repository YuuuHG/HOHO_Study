# HOHO · 好好刷题

**用自己的题目练习，在手机和电脑上离线复习。** HOHO 适合整理课程笔记、自测和备考：把一份题目文件导入本地，按章节或随机练习，自己配一张限时试卷，最后回到错题本重新作答。无需注册，没有云端账号。

[下载安装包](https://github.com/YuuuHG/HOHO_Study/releases/tag/v0.3.1) · [快速上手](docs/USER_GUIDE.md) · [制作题库](docs/QUESTION_FORMAT.md) · [开发与构建](docs/DEVELOPMENT.md)

## 选择版本

| 平台 | 下载 | 适合哪种用法 |
| --- | --- | --- |
| Android 7.0 及以上 | [手机版 0.1.18 · APK](https://github.com/YuuuHG/HOHO_Study/releases/download/v0.3.1/HOHO-Android-0.1.18.apk) | 在手机上安装，利用碎片时间学习 |
| Windows 10 / 11 x64 | [便携版 0.3.1 · ZIP](https://github.com/YuuuHG/HOHO_Study/releases/download/v0.3.1/HOHO-Windows-0.3.1-x64-Portable.zip) | 解压整个文件夹，打开 `HOHO.exe`，数据随目录移动 |
| Windows 10 / 11 x64 | [安装版 0.3.1 · EXE](https://github.com/YuuuHG/HOHO_Study/releases/download/v0.3.1/HOHO-Windows-0.3.1-x64-Setup.exe) | 安装到当前用户，从开始菜单启动，数据与程序分开存放 |

**三个版本均不附带题库或个人记录。** 新装显示「我的题库 · 0 题」是正常状态。在「设置 → 题库管理 → 导入到当前题库」选择 JSON、TXT 或 Markdown 文件即可开始。旧用户升级前请先导出完整备份；应用不会因升级到无题库版主动清除已有题目。

发布页的 Source code 是源码，不是便携版。[下载 SHA-256 校验清单](https://github.com/YuuuHG/HOHO_Study/releases/download/v0.3.1/SHA256SUMS.txt) · [核验方法](docs/USER_GUIDE.md#下载与安装)

## 看一次完整的学习过程

点击预览图或下方链接打开完整 MP4。演示中的古诗词仅用于展示操作，安装后不会出现在题库里。两端的设置页也可以离线播放。

<table>
<tr><th>Android · 触屏操作</th><th>Windows · 键鼠操作</th></tr>
<tr>
<td align="center"><a href="https://github.com/YuuuHG/HOHO_Study/raw/refs/heads/main/app/src/main/res/raw/hoho_guide.mp4"><img src="docs/demo/android.gif" width="196" alt="手机：切换题库、查看日历、做题、组卷和重做错题"></a></td>
<td align="center"><a href="https://github.com/YuuuHG/HOHO_Study/raw/refs/heads/main/desktop/ui/media/hoho-guide.mp4"><img src="docs/demo/windows.gif" width="620" alt="电脑：从学习总览进入练习、查看解析、限时考试及复习"></a></td>
</tr>
<tr>
<td align="center"><a href="app/src/main/res/raw/hoho_guide.mp4">手机版完整演示 · 41 秒</a></td>
<td align="center"><a href="desktop/ui/media/hoho-guide.mp4">电脑版完整演示 · 53 秒</a></td>
</tr>
</table>

## 每天怎么用

- **首页**：选中题库后继续上一轮。点击日历上的一天，查看当天各个题库分别做了多少题。
- **练习**：按顺序、随机或分类作答。翻回上一题可以看到本轮选择，答后直接阅读解析。
- **模拟考试**：按题型设置题数、每题分值与时长，交卷后逐题复盘。
- **复习**：筛选待巩固、已掌握或收藏，在原页面连续重做。答对后保留历史错误次数。

手机和电脑各自保存数据，不会自动同步。换设备时请先阅读[手动迁移与备份](docs/USER_GUIDE.md#手动迁移与备份)：**导入题目是追加，从备份恢复是替换。**

## 用 AI 批量制作题库

1. 下载 [HOHO 题库排版 Skill](skills/hoho-question-bank-format/SKILL.md)。支持 Skill 的助手可加载该文件并调用 `$hoho-question-bank-format`。其他助手可以直接读取你上传的这份文件。
2. 把题册和标准答案表一起交给助手，说明题目范围，并指定答案以哪份文件为准。批量整理推荐输出 UTF-8 JSON。
3. 要求按「卷别或章节＋题型＋原题号」对齐答案，保留原选项顺序，并交付题数对账和复核清单。题源缺页、答案冲突或图文不清的条目，确认后再补入。
4. 先往 HOHO 的空测试库导入。在「设置 → 题库管理 → 导入到当前题库」选文件，核对总数，抽查每种题型的正确与错误作答。

[查看可复制的指令与验收方法](ABOUT.md#用-hoho-题库排版-skill)

[项目介绍](ABOUT.md) · [动效规范](motion-design-system/README.md) · [更新记录](CHANGELOG.md)
