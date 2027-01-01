<p align="center">
  <a href="./README.md">English</a>
</p>

<p align="center">
  <img src="./docs/images/logo.png" alt="Dudu logo" width="48" height="48" />
</p>

<h1 align="center">Dudu</h1>

> Vibe Coding维护（DeepSeek Flash V4.1 1214 / OpenCode / HITL）

<p align="center">
  一个现代化的原生 Android SSH 客户端，由 libghostty 驱动。
</p>

<p align="center">
  <a href="https://github.com/whynbnb/dudu/releases/latest">下载</a> ·
  <a href="https://github.com/whynbnb/dudu/releases">发布版本</a> ·
  <a href="./docs/en/README.md">English Docs</a> ·
  <a href="./docs/zh/README.md">中文文档</a>
</p>

---

**在 Android 手机和平板上，随时连上任何主机。** Dudu 支持 SSH、Mosh 与 Tailscale SSH，覆盖密码、密钥、OpenSSH 证书（可查看详情与有效期）、keyboard-interactive 认证，以及加密私钥与 PuTTY `.ppk` 导入、主机密钥指纹校验和多级跳板机——无论是手机小屏还是平板大屏布局，再复杂的远程环境也能一键直达。它还提供快速连接（支持已存密钥）与最近连接、主机多选批量操作与拖拽排序/分组排序/折叠状态记忆、SFTP 浏览编辑（多选复制/移动、后台传输队列与断点续传、递归上传文件夹与冲突处理、流式与文件夹 ZIP 下载、取消传输、新建空文件）、SOCKS5 动态端口转发、400+ Ghostty 主题、自定义终端字体、tmux/zmx/herdr 会话复用自动接入、终端历史搜索、可调回滚行数与响铃反馈、终端会话日志录制、中英文界面切换、多会话标签（重命名/颜色/固定、重启恢复、平板终端/文件分屏与双终端分屏）、IPv4/重连次数调节以及带可选主密钥保护的完整本地备份。设置支持搜索，命令片段可在终端或选中的多台主机上批量执行，支持剪贴板自动清理、应用锁延迟重新锁定、PuTTY `.ppk` 密钥导入、主机桌面快捷方式、主机密钥新旧指纹对比以及通知快捷操作。本地保存的密码和私钥使用 Android Keystore 加密，并可手动开启本地诊断日志方便排查问题。它是 [jossephus](https://github.com/jossephus) 的 [Chuchu](https://github.com/jossephus/chuchu) 的 fork，并保留 [LICENSE](./LICENSE) 中的 MIT 许可证。

## 截图

### 手机

<table>
  <tr>
    <td align="center"><a href="./docs/images/server-list.png"><img src="./docs/images/server-list.png" alt="服务器列表深色" width="260" /></a><br/>服务器列表（深色）</td>
    <td align="center"><a href="./docs/images/server-list-light.png"><img src="./docs/images/server-list-light.png" alt="服务器列表浅色" width="260" /></a><br/>服务器列表（浅色）</td>
  </tr>
  <tr>
    <td align="center"><a href="./docs/images/add-server.png"><img src="./docs/images/add-server.png" alt="添加服务器" width="260" /></a><br/>添加服务器</td>
    <td align="center"><a href="./docs/images/settings.png"><img src="./docs/images/settings.png" alt="设置" width="260" /></a><br/>设置</td>
  </tr>
</table>

### 平板

<table>
  <tr>
    <td align="center"><a href="./docs/images/server-list-tablet.png"><img src="./docs/images/server-list-tablet.png" alt="平板服务器列表深色" width="360" /></a><br/>服务器列表（深色）</td>
    <td align="center"><a href="./docs/images/server-list-light-tablet.png"><img src="./docs/images/server-list-light-tablet.png" alt="平板服务器列表浅色" width="360" /></a><br/>服务器列表（浅色）</td>
  </tr>
  <tr>
    <td align="center"><a href="./docs/images/add-server-tablet.png"><img src="./docs/images/add-server-tablet.png" alt="平板添加服务器" width="360" /></a><br/>添加服务器</td>
    <td align="center"><a href="./docs/images/settings-tablet.png"><img src="./docs/images/settings-tablet.png" alt="平板设置" width="360" /></a><br/>设置</td>
  </tr>
</table>

## 开发

Dudu 使用 [mise](https://mise.jdx.dev/) 管理工具链和任务。你还需要在本机安装 Android SDK 和 NDK（使用 Android Studio 即可）；完整配置说明见 [中文开发指南](./docs/zh/development.md) 或 [English development guide](./docs/en/development.md)。

```sh
mise install
mise run check
mise run build   # 原生 JNI 库
mise run debug   # 快速构建 debug APK（不重编原生）
mise run apk     # 完整 debug APK（含原生编译）
```

其他任务：`mise run app`、`mise run run`、`mise run release`、`mise run test`、`mise run fmt`、`mise run lint`。

Debug APK 使用独立包名 `me.whynbnb.dudu.debug`（Android 包名不能包含连字符），输出在 `android/app/build/outputs/apk/debug/app-debug.apk`。

## 文档

- [文档索引](./docs/README.md)
- [English](./docs/en/README.md)
- [中文](./docs/zh/README.md)
