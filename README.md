# 安卓平板电子相册

这是一个原生 Android/Kotlin/Jetpack Compose 电子相册 V1 工程，面向闲置安卓平板长期全屏展示本地照片和视频。

## 已实现

- 使用系统目录选择器授权本地照片/视频文件夹，并持久保存读取权限。
- 递归扫描目录，支持 `jpg/jpeg/png/webp/heic/mp4/3gp/mov`。
- 图片优先读取 EXIF 拍摄时间，视频优先读取媒体元数据时间，缺失时回退到文件修改时间。
- 使用 SQLite 缓存扫描结果，支持收藏、隐藏和重新扫描。
- “往年今日”：按当前月日优先播放往年同日拍摄的媒体。
- 全屏轮播，支持照片和视频；视频默认静音，播放结束或达到最大时长后切换。
- 过渡效果：随机、淡化、横切、缩放渐变、溶解感。
- 休眠时间：休眠时纯黑屏、停止照片轮播、释放视频播放器；非休眠自动恢复。
- 设置项：轮播间隔、画面填满/完整、时钟叠加、暗化遮罩、休眠时段、视频最长播放。

## 构建要求

- Android Studio 或命令行 Android SDK。
- JDK 17。
- 首次构建需要联网下载 Gradle 插件和 AndroidX 依赖。

命令行构建示例：

```powershell
gradle.bat :app:assembleDebug
```

如果没有全局 Gradle，可以用 Android Studio 打开本目录，让 IDE 自动同步工程。

## 设备验证

1. 用 Android Studio 或 Gradle 生成 debug APK。
2. 连接平板并确认 `adb devices` 能看到设备。
3. 安装 APK：

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

4. 首次打开应用，点“选择文件夹”，授权照片/视频目录。
5. 设置休眠时段、轮播间隔和过渡效果，进入全屏播放。

## 已知限制

- 当前休眠实现是应用内黑屏，不承诺系统级自动熄屏或自动点亮。
- Android 11+ 系统目录授权有限制，根目录、Download、Android/data 等位置可能无法被目录选择器授权。
- 没有实现 NAS、云盘、天气、远程传图或人体感应。
