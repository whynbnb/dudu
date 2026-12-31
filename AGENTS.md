# AGENTS.md

Dudu is a native Android SSH client built with Kotlin/Jetpack Compose and a Zig/JNI
bridge around libghostty. See `README.md` and the `/development` docs page for the
full toolchain and build details.

## Commands

The project uses mise (`mise.toml`):

```sh
mise install          # install project tools
mise run check        # verify toolchain + Android SDK/NDK
mise run build        # build native libdudu_jni.so
mise run apk          # build debug APK (includes native build)
mise run test         # Android unit tests
mise run fmt          # format Kotlin
mise run lint         # lint Kotlin/Gradle
mise run docs         # generate static docs
```

## Working notes

- Keep `.plans/progress.txt` updated after feature-level changes with a brief dated entry.
- `zigdoc` is useful for checking current Zig APIs, e.g. `zigdoc std.fs` or
  `zigdoc std.posix.getuid`.
- Suggested Zig patterns and style notes live in `docs/pages/zig-style.vue` (`/zig-style`).
  They are reference guidance only, not mandatory rules — match the surrounding code
  and use judgment.
- Update docs when behavior or setup instructions change; verify changes with the
  relevant mise tasks before finishing.
