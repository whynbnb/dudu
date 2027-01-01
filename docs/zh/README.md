# Dudu

一个现代化的原生 Android SSH 客户端，由 libghostty 驱动。

[English Docs](../en/README.md)

## 功能

- **在 Android 手机和平板上，随时连上任何主机：** 支持 SSH、Mosh 与 Tailscale SSH，覆盖密码、密钥、OpenSSH 证书（可查看详情与有效期）和 keyboard-interactive 认证，支持加密私钥与未加密 PuTTY .ppk 导入、主机密钥指纹校验以及多级跳板机，并针对手机和平板分别优化布局
- 主机分组、置顶主机、拖拽排序、分组排序与折叠状态记忆、多选批量操作、批量执行命令、桌面快捷方式、快速连接（支持已存密钥）与最近连接、OpenSSH 配置导入
- 支持 tmux、zmx 与 herdr 会话发现、自动接入和会话复用；可按主机选择复用已有会话或新建独立会话，并可在标签管理/命令面板中随时切换
- 基于 libghostty 的原生终端渲染器（通过 JNI）
- Kitty 图片协议，支持终端内显示图片
- 400+ Ghostty 主题与自定义终端字体
- 终端历史搜索、选中链接直接打开、命令片段、终端会话日志录制/分享、可调回滚行数与响铃声音/振动、可拖动悬浮功能键和可配置快捷按键栏
- 贴近 Android / Material 风格的界面，支持深色/浅色/跟随系统主题以及简体中文/English 语言切换
- 自适应设置：平板使用左右分栏，手机使用两层分类标签；外观中管理主题与语言，终端显示中管理主题预览、终端字体、字号与输入选项
- 多会话标签（重命名/颜色/固定、自适应顶部标签条/下拉框、主页与设置快捷按钮）、命令面板、终端退出/断开探测与重连、重启后标签恢复、平板终端/文件分屏与双终端分屏
- 有限的剪贴板历史，可通过剪贴板面板呼出
- SFTP 文件浏览器：后台传输队列（进度/重试/取消）、上传与下载断点续传、递归上传文件夹、冲突处理（替换/保留两者/跳过）、流式下载、文件夹递归 ZIP 导出、重命名、新建文件夹/文件、文本编辑、删除、权限修改和多选复制/移动
- 本地/远程端口转发与 SOCKS5 动态转发
- 设置搜索、已知主机管理/导入与主机密钥新旧指纹对比、OpenSSH 配置导入、IPv4/重连次数调节、应用锁延迟重新锁定、剪贴板自动清理、使用 Android Keystore 加密保存的密码/私钥/口令、可在连接错误页分享的可选诊断日志，以及通知快捷操作
- 完整本地备份导入/导出：主机、端口转发、SSH 密钥、设置、已信任主机指纹和剪贴板历史，可选主密钥加密；可选本地诊断日志，支持分享和清空
- 内置离线中英文使用指南，涵盖初级、日常、进阶和故障排查主题，支持搜索

## 技术栈

- Android 应用：Kotlin + Jetpack Compose
- 原生构建编排与 JNI/原生桥接：Zig
- 终端模拟：Ghostty VT
- 原生 SSH 链路：`libssh2` + `openssl`
- 本地数据存储：Room

## 截图

### 手机

| 服务器列表（深色） | 服务器列表（浅色） |
| --- | --- |
| ![服务器列表深色](../images/server-list.png) | ![服务器列表浅色](../images/server-list-light.png) |

| 添加服务器 | 设置 |
| --- | --- |
| ![添加服务器](../images/add-server.png) | ![设置](../images/settings.png) |

### 平板

| 服务器列表（深色） | 服务器列表（浅色） |
| --- | --- |
| ![平板服务器列表深色](../images/server-list-tablet.png) | ![平板服务器列表浅色](../images/server-list-light-tablet.png) |

| 添加服务器 | 设置 |
| --- | --- |
| ![平板添加服务器](../images/add-server-tablet.png) | ![平板设置](../images/settings-tablet.png) |

## 文档

- [功能状态表](feature-status.md) — 原子功能清单与实现状态
- [开发指南](development.md) — 工具链、mise 任务、编译和环境检查
- [隐私政策](privacy.md)
- [自定义快捷字符](custom-keys.md) — 在快捷按键栏中添加自定义单字符按键
- [Zig 说明](zig-style.md) — 建议的编码模式与风格说明，仅供参考

## 上游与项目历史

Dudu 派生自 [jossephus](https://github.com/jossephus) 的 [Chuchu](https://github.com/jossephus/chuchu)。原项目、发布版本及历史位于 [github.com/jossephus/chuchu](https://github.com/jossephus/chuchu)。原项目的灵感、设计与实现归功于上游作者，本 fork 保留 [LICENSE](../../LICENSE) 中的 MIT 许可证。加密备份容器格式仍兼容上游 Chuchu 备份。

原项目灵感来自 iOS SSH 客户端 [vvterm](https://github.com/vivy-company/vvterm)。Chuchu 源于作者希望拥有一个原生 Android SSH 客户端的想法。

上游名称 chuchu 是原作者最喜欢的角色之一，出自阿姆哈拉语书籍 [Yesinbit Kelemat](https://www.goodreads.com/book/show/30759971)（译名 *colors of adios*）。本 fork 已重命名为 Dudu。
