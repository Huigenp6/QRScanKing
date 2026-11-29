# 扫码king (QRScanKing)

[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)
[![Release](https://img.shields.io/badge/Release-v1.0.1-brightgreen.svg)](https://github.com/Huigenp6/QRScanKing/releases)
[![Platform](https://img.shields.io/badge/Platform-Android-green.svg)]()
[![minSdk](https://img.shields.io/badge/minSdk-23-orange.svg)]()
[![Language](https://img.shields.io/badge/Language-Kotlin-purple.svg)]()

基于开源项目 [WeChatQRCode](https://github.com/jenly1314/WeChatQRCode) 二次开发的一款**完全离线**的中文二维码连续扫描 Android 应用。

内置微信二维码识别引擎，识别速度快、精度高，无需联网，扫码结果本地保存，保护隐私，一键复制，适用于连续扫码文本记录。

FA GDS Team

> 📥 **立即下载最新版 APK：[点击这里下载 v1.0.1](https://github.com/Huigenp6/QRScanKing/releases/download/v1.0.1/QRScanKing-v1.0.1.apk)**

## ✨ 功能特性

在原有项目基础上，新增了以下功能：

- **连续自动扫码**：摄像头持续识别，无需手动点击
- **多码同屏识别**：一次识别画面中的多个二维码
- **扫码去重**：自动过滤重复内容，冷却时间可调（永久去重 / 3 秒 / 5 秒 / 30 秒）
- **本地历史记录**：基于 Room 数据库，扫码结果自动保存
- **一键复制 / 分享**：快速复制或分享扫码内容
- **相册二维码识别**：从本地图片中识别二维码
- **文本整合导出**：一键汇总所有扫码文本，支持复制全部 / 导出 TXT / CSV
- **手电筒、震动提示**
- **中英双语**：首次进入可选择语言，随时切换

## 📱 截图

| 扫码主页 | 文本汇总导出 | 设置页 |
|:---:|:---:|:---:|
| <img src="screenshots/1_scan_home.png" width="240"> | <img src="screenshots/2_summary_export.jpg" width="240"> | <img src="screenshots/3_settings.jpg" width="240"> |

## 🛠️ 构建

### 环境要求

- JDK 17
- Android SDK（compileSdk 35）
- Gradle 8.13

### 编译

```bash
./gradlew assembleDebug
```

生成的 APK 位于 `app/build/outputs/apk/debug/app-debug.apk`。

> 本项目仅保留 `arm64-v8a` 架构，适配当前主流新手机。

### 直接下载安装包

不想自己编译？直接到 [Releases 页面](https://github.com/Huigenp6/QRScanKing/releases) 下载最新版 APK 安装即可。

## 📦 技术栈

- **Kotlin**
- **微信二维码识别引擎**（OpenCV 官方模型）
- **CameraScan**：相机扫描框架
- **OpenCV**：图像处理
- **Room**：本地数据库（KSP）
- **ViewBinding + Activity**
- **KSP**：注解处理

## 🙏 致谢

- 原项目 [WeChatQRCode](https://github.com/jenly1314/WeChatQRCode) 作者 Jenly
- 微信团队提供的二维码识别引擎：[opencv_zoo - qrcode_wechatqrcode](https://github.com/opencv/opencv_zoo/tree/main/models/qrcode_wechatqrcode)

## 📄 许可证

本项目沿用原项目的 [Apache License 2.0](LICENSE) 开源协议。
