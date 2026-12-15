# KT3启动器

## 该桌面app需配合我修改的carlife一起使用
https://github.com/webtv8/carlife

## 简介

`KT3启动器`是基于库斯途（Ku）车机桌面进行 Kotlin 重制的系统桌面应用，并在此基础上加入途胜（Tu）与 ix35（35）车机系统的兼容（理论也兼容ix25），一套代码适配三款车型。

项目仅适配 Android 4.4.3 车机环境。应用以系统应用身份运行：包名 `com.hsae.d531mc.launcher`，共享用户 ID 为 `android.uid.system`，使用飞思卡尔（freescale）系统签名。

## 特性

- **桌面与主题**：支持 0/1/2 三套主题；支持 4/6/8 列图标切换（在首页第 1 槽长按弹出选择菜单）；快捷栏槽位动态生成，图标与布局按主题适配。
- **第三方应用支持**：后台扫描已安装应用，按黑名单过滤并排序；按主题合成应用图标并缓存；应用安装/卸载时动态刷新；槽位按包名持久化。
- **空调控制**：底部空调悬浮条、空调控制页、座椅预设，以及风量、温度、风向、空气质量/PM2.5 等控制与显示。
- **车机服务与桌面小部件**：系统服务注册（LauncherService、AirConditionerService），以及音源、蓝牙电话、音乐、地图、天气、USB 媒体、行车信息等模块。

## 结构

```text
launcher-ku/
├── app/        # APK 入口：AndroidManifest.xml、LauncherApplication、资源
├── core/       # 基础层：契约接口、bean/event/常量/通用工具、空调接口
├── service/    # 服务层：后台服务、Model 与监听器、广播接收器、AIDL 接口
├── ui/         # 界面层：Activity、View、adapter、dialog，以及列数/第三方应用/主题工具
└── libs/       # 编译期依赖 jar（autosdk / tianshuang / framework-patch 等）
```

模块依赖方向：`app` 依赖 `service`、`ui`、`core`；`service` 依赖 `core`、`ui`；`ui` 依赖 `core`。
