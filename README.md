# BatchTJ（Fork 版）

同济大学 Canvas 课堂批量签到 Android 客户端。

> 基于 [mmmlllnnn/TongJi_Canvas](https://github.com/mmmlllnnn/TongJi_Canvas) 修改，感谢原作者及贡献者。仅保留 Android 端（移除 iOS 源码与构建工作流），包名改为 `com.huizhi.tongji_canvas`。

## 界面预览

<p align="center">
  <img src="docs/images/home.jpg" width="320" alt="主页" />
  <img src="docs/images/login.jpg" width="320" alt="添加账号" />
</p>

## 改动要点

- 统一学术蓝主题、卡片与状态色规范，适配深色模式。
- 主页单列表 + 课程筛选胶囊，点卡片即勾选；删除移入编辑弹窗并二次确认。
- 凭据分未验证 / 已验证 / 已失效三态，支持单个或批量验证，失效自动标红。
- 签到结果优先展示失败、过期、失效项，支持重扫仅补签失败账号。

## 功能

- **多账号**：统一身份认证在线登录或手动录入 Cookie，支持剪贴板导入/导出。
- **课程分组**：自定义分组并分配成员，按组勾选参与签到。
- **扫码批量签到**：为勾选账号并发签到，支持过期或网络异常后的补签。
- **签到历史**：本地保存记录，可查看状态码、复制结果或诊断信息。

## 说明

- 包名独立，可与原版共存；凭据与签到记录仅保存在本机。
- Release 已开启代码与资源裁剪，仅保留真机架构分包（arm64 约 10 MB）。
- 仅供学习交流，请遵守学校规定，使用后果自负。

## 构建环境

- 使用 JDK 17，项目内 Java 与 Kotlin 的编译目标统一为 17。
- 在项目根目录运行 `./gradlew assembleDebug testDebugUnitTest`。
