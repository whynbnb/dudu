# AGENTS.md

Dudu is a native Android SSH client built with Kotlin/Jetpack Compose and a Zig/JNI
bridge around libghostty.

- Toolchain, mise usage, and build instructions: see `README.md` and the `/development` docs page.
- Suggested Zig patterns and style notes: see `docs/pages/zig-style.vue` (`/zig-style`). These are reference guidance only, not mandatory rules — match the surrounding code and use judgment.
- `zigdoc` is handy for checking current Zig APIs, e.g. `zigdoc std.fs` or `zigdoc std.posix.getuid`.
- When changing behavior or setup, keep README/docs in sync and verify with the relevant build/tests.
