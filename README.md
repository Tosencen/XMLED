<div align="center">

# XMLED

**一款 Android LED 滚动字幕应用**

[![Android](https://img.shields.io/badge/Android-26%2B-brightgreen)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5.0-blue)](https://kotlinlang.org)
[![License](https://img.shields.io/badge/License-MIT-yellow)](LICENSE)

</div>

---

## 功能特性

| 功能 | 说明 |
|:---|:---|
| LED 点阵效果 | Canvas 绘制真实 LED 点阵背景，密度可调 |
| 滚动字幕 | 左滚、右滚、居中三种模式，无缝循环 |
| 多行文字 | 支持换行，每行独立居中 |
| 字幕轮播 | 多条字幕组成队列，按设定间隔自动循环 |
| Emoji 支持 | 文字内容支持 Emoji 表情，主页可快捷插入 |
| 闪烁效果 | 可调节闪烁频率 |
| 亮度调节 | 文字与点阵亮度 10%~100% 可调 |
| 镜像翻转 | 水平 / 垂直镜像，适配 LED 屏物理安装方向 |
| 全屏预览 | 横竖屏全屏显示，点击屏幕调节字号 |
| 主题切换 | 12 种主题色（MD3 HCT 色板），深色/浅色/跟随系统 + 三档对比度 |
| 动态取色 | Android 12+ 支持 Material You 壁纸取色 |
| 颜色自定义 | 11 种文字颜色 + 11 种背景颜色 |
| 配置导入导出 | JSON 格式配置可在同型号设备间一键分享 |
| 在线更新 | 通过 GitHub Releases 检查更新 |

## 截图预览

<div align="center">

| 首页 | 主题 | 设置 | 全屏预览 |
|:---:|:---:|:---:|:---:|
| ![首页](screenshots/001.png) | ![主题](screenshots/002.png) | ![设置](screenshots/003.png) | ![全屏](screenshots/004.png) |

</div>

## 技术栈

- **语言** — Kotlin
- **UI 框架** — Jetpack Compose (BOM 2026.12.00 / Material3 1.5.0)
- **设计规范** — Material Design 3（自研 HCT 色板，非近似 HSL）
- **数据存储** — DataStore Preferences（文本输入合并写入）
- **架构** — ViewModel + StateFlow + `collectAsStateWithLifecycle`
- **图形渲染** — Canvas + Native Paint（点阵位图缓存，滚动帧零重绘）

## 环境要求

| 项目 | 版本 |
|:---|:---|
| Android Studio | Otter (2025.2.1)+ |
| Gradle | 9.9.3 |
| Kotlin | 2.5.0 |
| AGP | 9.5.3 |
| compileSdk | 37.1 |
| minSdk | 26 |

## 快速开始

```bash
# 克隆项目
git clone https://github.com/Tosencen/XMLED.git

# 用 Android Studio 打开项目

# 运行到设备或模拟器
```

## 下载安装

前往 [Releases](https://github.com/Tosencen/XMLED/releases) 页面下载最新 APK。

## 许可证

本项目采用 [MIT License](LICENSE) 开源协议。
