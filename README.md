# 安大课间 · AHU Campus Pocket

[![下载最新版 Android APK · 0.7.7](download.svg)](https://github.com/yiweiruizhi/AHU-Campus-Pocket/raw/refs/heads/apk/AHU-0.7.7.apk)

**[直接下载最新版 APK · 0.7.7 水镜](https://github.com/yiweiruizhi/AHU-Campus-Pocket/raw/refs/heads/apk/AHU-0.7.7.apk)** · 3.60 MiB · Android 8.0+

已有主线版可直接覆盖安装，无需卸载。独立版与主线数据不互通。

[全部 23 个版本及更新日志](CHANGELOG.md) · [校验值](SHA256SUMS.txt)

## 功能

面向安徽大学学生的非官方 Android 校园助手。版本 0.7.7「水镜」，支持 Android 8.0 及以上。

- **今日与课表**：查看最近课程、上课进度和周课表，支持手动添加日程、考试和提醒。
- **教务**：同步成绩、考试安排和培养方案，按课程类别查看学分进度。
- **寝室**：绑定寝室，查看寝室与空调剩余电量，设置低电量预警。仅查询，不提供充值。
- **外观**：六套主题、中英文切换、桌面小组件和减少动效选项。

## 开发

原生 Java 负责 Android 集成、同步与提醒，HTML/CSS/JavaScript 界面位于 app/assets。三方学校服务需要本人有权使用的账号，页面改版可能影响同步。请勿在 Issue 中上传账号、密码、登录链接或包含个人信息的截图。

### 构建开发版

使用 Linux 或 WSL、Bash、JDK 17、Python 3、Android SDK Platform 34、Build Tools 34.0.0。设置 ANDROID_SDK_ROOT，并将 R8_JAR 指向本机的 R8 独立 JAR（含 D8）。

~~~bash
export ANDROID_JAR="$ANDROID_SDK_ROOT/platforms/android-34/android.jar"
export BUILD_TOOLS="$ANDROID_SDK_ROOT/build-tools/34.0.0"
export R8_JAR="/path/to/r8.jar"
bash build.sh
~~~

输出 release/ahu-debug.apk。首次构建自动生成本机调试签名，后续构建沿用。调试包与正式版同包名但签名不同，不能覆盖正式版，建议使用模拟器测试。请勿提交 signing 目录。

### 离线测试

使用 Node.js 18 或更高版本，在仓库根目录运行：

~~~bash
node test-model.js
node test-offline.cjs
node test-power-rpc.js
~~~

测试使用模拟数据，不需要登录。校徽、名称及图形素材的权利归各自权利人所有。本项目不代表学校。
