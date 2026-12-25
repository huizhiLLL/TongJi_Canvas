# BatchTJ（二改版）

同济大学 Canvas 课堂批量签到工具的 Android 二改版本。

> **二改声明**：本项目基于 [mmmlllnnn/TongJi_Canvas](https://github.com/mmmlllnnn/TongJi_Canvas) 修改而来，感谢原作者 [@mmmlllnnn](https://github.com/mmmlllnnn) 及所有原项目贡献者。
> 本仓库仅保留并维护 **Android 客户端**，原项目的 iOS 客户端及 iOS 构建工作流已移除。当前正在进行界面与交互重构。

## 当前功能

- **多账号管理**：通过统一身份认证在线登录自动提取凭据，或手动录入 Cookie；支持从剪贴板批量导入/导出。
- **课程分组**：自定义课程分组并分配成员，支持按课程或一键全选参与本次签到的账号。
- **扫码批量签到**：使用相机扫描课堂二维码，为所有勾选账号并发请求签到接口。
- **补签与结果反馈**：展示各账号签到状态；遇到二维码过期或网络错误时，可重新扫码仅补签失败账号。
- **签到历史**：本地保存签到记录，可查看每次签到详情与状态码、复制结果或诊断信息。
- **深色模式**：跟随系统切换浅色/深色主题。

## 技术栈（Android）

- Kotlin + Jetpack Compose（Material 3）声明式界面
- Navigation Compose 页面导航，Coroutines 协程并发签到
- CameraX + ML Kit 二维码识别
- OkHttp 网络请求，WebView 统一认证登录与结果页查看
- 本地 SharedPreferences 保存账号凭据、课程分组与签到历史

## 构建要求

- JDK 21
- Android SDK 36（最低支持 Android 9.0 / API 28）
- 仅申请 `CAMERA`（扫码）和 `INTERNET`（登录与签到）权限

在 Android Studio 中直接打开本仓库进行构建和运行，或在命令行执行：

```bash
# Windows
gradlew.bat assembleDebug

# macOS / Linux
./gradlew assembleDebug
```

## 隐私与免责声明

- 登录凭据与签到记录仅保存在设备本地，不上传至第三方服务器。
- 本项目仅供学习与交流使用，请勿用于违反学校规定的行为，使用后果由使用者自行承担。
