# 自定义快捷字符

如何在 Dudu 的终端快捷按键栏中添加自定义单字符按键。

[English](../en/custom-keys.md) · [文档首页](../README.md)

打开 **Settings → Terminal → Accessory keys → Customize**，在 **Custom character**
中输入一个字符，选择 **Add character**，最后选择 **Save**。

例如，可以添加反引号（`` ` ``）作为自定义 tmux 前缀，或添加 `?` 作为帮助快捷键。

每个自定义按键只发送一个 Unicode 码点，不会自动附加 Enter。空白字符、控制字符和
多码点序列不会被接受；需要时请使用现有的 Space 和 Enter 按键。

自定义按键可以在选择器中开关，也可以通过长按并拖动预览来调整顺序。只有选择
**Save** 后更改才会保存。
