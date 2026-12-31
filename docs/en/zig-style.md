# Zig Notes

Reference patterns for the Zig side of Dudu.

[中文](../zh/zig-style.md) · [Documentation index](../README.md)

These notes are suggestions collected from the project's Zig code, not strict rules. Match the file you are editing and use judgment. Zig APIs move quickly, so verify against the version in [`mise.toml`](../../mise.toml) before relying on a snippet.

## Discovering APIs

`zigdoc` is a convenient way to inspect the standard library and dependencies:

```sh
zigdoc std.fs
zigdoc std.posix.getuid
zigdoc ghostty-vt.Terminal
```

## Common patterns

These reflect recent Zig APIs and may differ from older examples.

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

### build.zig executable/test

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

## Suggested code style

- **Naming**: `camelCase` functions/methods, `snake_case` variables and parameters, `PascalCase` types, `SCREAMING_SNAKE_CASE` constants.
- **Struct initialization**: prefer `const foo: Type = .{ .field = value };` over repeating the type name.
- **File structure**: start with a `//!` module comment, then imports from `std` to `builtin` to project modules; use `std.log.scoped(...)` for logging.
- **Function order**: `init` → `deinit` → public API → private helpers.
- **Memory**: pass allocators explicitly and use `errdefer` for cleanup on error.
- **Docs**: `///` for public API, `//` for implementation notes; explain why more than what.
- **Tests**: inline tests are welcome; register them in the relevant test block.

## Safety suggestions

Inspired by [TigerStyle](https://github.com/tigerbeetle/tigerbeetle/blob/main/docs/TIGER_STYLE.md):

- **Assertions**: target real invariants — bounds checks, null checks before dereference, API boundaries, and state transitions. Avoid trivially true assertions or re-checking internal arguments.
- **Function size**: keep functions focused (roughly under 70 lines when practical); centralize control flow and move pure computation into helpers.
- **Comments**: explain the reason behind non-obvious thresholds, timing values, and protocol behavior.
