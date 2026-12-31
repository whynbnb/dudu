# Zig 说明

Dudu 原生 Zig 代码的参考模式与风格建议。

[English](../en/zig-style.md) · [文档首页](../README.md)

以下内容是从项目 Zig 代码中整理出的建议，不是强制规则。请优先与当前文件的风格保持一致，并根据实际情况判断。Zig API 变化较快，使用示例前请结合 [`mise.toml`](../../mise.toml) 中的 Zig 版本验证。

## 查询 API

`zigdoc` 是查看标准库和依赖 API 的便捷方式：

```sh
zigdoc std.fs
zigdoc std.posix.getuid
zigdoc ghostty-vt.Terminal
```

## 常见模式

以下示例反映较新的 Zig API，可能与旧文档不同。

### ArrayList

```zig
var list: std.ArrayList(u32) = .empty;
defer list.deinit(allocator);
try list.append(allocator, 42);
```

### stdout/stderr writer

```zig
var buf: [4096]u8 = undefined;
const writer = std.fs.File.stdout().writer(&buf);
defer writer.flush() catch {};
try writer.print("hello {s}\n", .{"world"});
```

### build.zig 可执行文件/测试

```zig
b.addExecutable(.{
    .name = "foo",
    .root_module = b.createModule(.{
        .root_source_file = b.path("src/main.zig"),
        .target = target,
        .optimize = optimize,
    }),
});
```

## 风格建议

- **命名**：函数/方法用 `camelCase`，变量和参数用 `snake_case`，类型用 `PascalCase`，常量用 `SCREAMING_SNAKE_CASE`。
- **结构体初始化**：优先使用 `const foo: Type = .{ .field = value };`，避免重复类型名。
- **文件结构**：以 `//!` 模块注释开头，导入顺序按 `std` → `builtin` → 项目模块；日志可使用 `std.log.scoped(...)`。
- **函数顺序**：`init` → `deinit` → 公共 API → 私有辅助函数。
- **内存**：显式传递 allocator，并在出错路径使用 `errdefer` 清理资源。
- **文档注释**：公共 API 使用 `///`，实现说明使用 `//`；多解释原因，而不只是描述做了什么。
- **测试**：欢迎在同一文件中编写内联测试，并注册到相应的测试块。

## 安全性建议

参考 [TigerStyle](https://github.com/tigerbeetle/tigerbeetle/blob/main/docs/TIGER_STYLE.md)：

- **断言**：针对真正的不变量，例如边界检查、解引用前的空值检查、API 边界和状态转换。避免恒真断言或反复检查内部参数。
- **函数长度**：尽量保持函数聚焦（在合适时控制在约 70 行以内）；集中控制流，把纯计算拆到辅助函数中。
- **注释**：对不明显的阈值、时间参数和协议行为解释原因。
