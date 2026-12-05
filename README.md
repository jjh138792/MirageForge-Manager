# MirageForge Manager

**蜃楼工坊 · MirageForge** 官方独立原生 Android 管理器（Kotlin + Jetpack Compose + AIDL RootService）。

> 面向原版 C++ Zygisk 引擎 + Rust CLI / UDS 守护中枢（`mirageforge_cli`）打造的现代原生控制中心，支持 KernelSU / APatch / Magisk Root 环境。

## 核心特性

- **双流派原生设计语言**：内置 **Miuix (HyperOS)** 与 **Material 3 Expressive** 双流派自由切换，支持实时微型手机预览、Material You 双弧实时色卡、Monet 动态配色、自定义 HSL 种子色、全量 9 种 `PaletteStyle` 与 `SPEC_2025 / SPEC_2021` 色彩规范。
- **液态玻璃光学引擎**：Android 13+ 支持 AGSL 实时折射悬浮底栏与毛玻璃模糊，Android 12 自动平滑降级为纯 Compose 悬浮药丸底栏。
- **高阶跨进程通信**：通过 `libsu RootService` 托管 AIDL 特权服务直连 Rust UDS 套接字（`.ipc.sock`），支持 CLI 透明降级与磁盘配置三级兜底读取。
- **完整虚拟化治理**：单应用独立伪装开关（COW / MountNS / Hook、CPU / GPU / 内存 / 文件节点 / 刷新率 / 进程作用域）、五分类硬件模板编辑、在线模板库、`mf://` 分享码、`build.prop` 炼金解析、实时飞行记录仪探针与 OTA 直刷。
- **现代交互体验**：全应用分级系统滑动返回手势拦截 + 首页防误触双击退出，锚定 Q 弹下拉菜单。

## 构建说明

- **JDK**: 21
- **Gradle**: 9.7.1
- **AGP**: 9.4.1 / **Kotlin**: 2.4.20
- **Min SDK**: 31 (Android 12) / **Target SDK**: 35 (Android 15) / **Compile SDK**: 37

```bash
gradle :app:assembleRelease --no-daemon
```

构建产物位于 `app/build/outputs/apk/release/app-release.apk`。

## 开源致谢

- [KernelSU](https://github.com/tiann/KernelSU) — 双流派 Miuix / Material 架构与液态玻璃底栏参考
- [FinaSU](https://github.com/FinaSU) — 首页统计卡片与关于页视觉排版参考
- [Miuix](https://github.com/compose-miuix-ui/miuix) — HyperOS 风格 Compose 组件与模糊库
- [MaterialKolor](https://github.com/jordond/MaterialKolor) — Material You 动态取色与 SPEC_2025 调色板引擎
- [libsu](https://github.com/topjohnwu/libsu) — RootService AIDL 跨进程通信框架

## 开源协议

本项目基于 **GNU General Public License v3.0 or later (GPL-3.0-or-later)** 开源，详见 [LICENSE](LICENSE)。

Copyright © jjh138792
