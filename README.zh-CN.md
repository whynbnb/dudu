<p align="center">
  <a href="./README.md">English</a>
</p>

<p align="center">
  <img src="./docs/images/logo.png" alt="Dudu logo" width="48" height="48" />
</p>

<h1 align="center">Dudu</h1>

> Vibe Coding维护（DeepSeek Flash V4.1 1214 / OpenCode / HITL）

<p align="center">
  一个由 libghostty 驱动的原生 Android SSH 客户端——为手机、平板和真正的远程工作而打造。
</p>

<p align="center">
  <a href="https://github.com/whynbnb/dudu/releases/latest">下载</a> ·
  <a href="https://github.com/whynbnb/dudu/releases">发布版本</a> ·
  <a href="./docs/en/README.md">English Docs</a> ·
  <a href="./docs/zh/README.md">中文文档</a>
</p>

<p align="center">
  <strong>派生自 <a href="https://github.com/jossephus">jossephus</a> 的 <a href="https://github.com/jossephus/chuchu">Chuchu</a></strong> · <a href="./LICENSE">MIT 许可</a>
</p>

---

**在 Android 上，SSH 本该如此顺手。** Dudu 是真正的原生终端，而不是套壳 WebView：libghostty 通过 JNI 直接渲染，无论手机还是平板，输入、滚动、色彩和终端内图片都干脆利落。

### 功能亮点

- **想怎么连就怎么连** — SSH、Mosh 与 Tailscale SSH；密码、密钥、OpenSSH 证书（可查看详情与有效期）和 keyboard-interactive 认证；加密私钥与 PuTTY `.ppk` 导入；多级跳板机；主机密钥指纹校验；已存密钥快速连接、最近连接和 OpenSSH 配置导入。
- **会话始终在线** — tmux/zmx/herdr 自动发现与接入，按主机选择复用或新建会话，在标签管理/命令面板中随时切换；多会话标签（重命名/颜色/固定）、终端退出/断开探测与重连、重启恢复，以及可拖动调整比例的平板终端/文件分屏与双终端分屏。
- **为触控而生的终端** — 400+ Ghostty 主题、自定义字体、历史搜索、Kitty 终端内图片、会话日志录制、可调回滚行数、响铃声音/振动、可拖动悬浮按键和可配置快捷按键栏。
- **不用离开终端即可管理文件** — SFTP 浏览、编辑、重命名、改权限、新建文件/文件夹与多选复制/移动；后台传输队列支持进度、断点续传、重试与取消；递归上传文件夹、冲突处理（替换/保留两者/跳过）、流式下载和文件夹递归 ZIP 导出。
- **主机与快捷操作** — 分组与折叠状态记忆、置顶主机、拖拽排序、多选批量操作、跨主机批量执行命令、命令片段和主机桌面快捷方式。
- **网络能力** — 本地/远程端口转发与 SOCKS5 动态转发。
- **默认安全** — Android Keystore 加密保存的密码/私钥/口令；应用锁与延迟重新锁定；有上限的剪贴板历史与自动清理；已知主机管理与新旧指纹对比；可手动开启的本地诊断日志，并可从错误页直接分享。
- **备份与恢复** — 完整本地备份主机、端口转发、SSH 密钥、设置、已信任主机指纹与剪贴板历史，可选主密钥加密。
- **手机和平板都是一等公民** — 大屏使用居中的舒适阅读宽度与更大的触控目标，平板双栏设置、终端/文件分屏和双终端分屏，手机两层分类与顺手操作；支持带记忆高级开关与逐项恢复默认的设置搜索、包含 GitHub 链接与 MIT 许可证的关于页面、通知快捷操作、IPv4/重连调节、深色/浅色/跟随系统主题以及中英文界面。
- **灵活终端工具箱** — 可使用可拖动悬浮按键，也可固定在左侧或右侧作为仅图标侧栏，在“设置 > 终端 > 工具箱与悬浮”中随时切换。
- **内置完整使用指南** — 离线中英文文档覆盖初级快速上手、日常终端操作、进阶网络、Agent 工作流和故障排查，支持主题搜索，可从服务器列表帮助按钮或设置进入。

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
