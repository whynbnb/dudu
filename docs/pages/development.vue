<script setup lang="ts">
useSeoMeta({
  title: 'Development · dudu',
  description: 'Local development environment and build guide for the dudu Android SSH client.',
})
</script>

<template>
  <main class="min-h-screen px-4 py-6 md:py-10">
    <div class="mx-auto w-full max-w-4xl border border-border bg-bg overflow-hidden">
      <div class="tui-bar flex items-stretch justify-between border-b border-border text-xs">
        <div class="flex items-stretch">
          <span class="seg bg-accent text-onAccent font-bold">DOC</span>
          <span class="seg text-fg">dudu</span>
          <span class="seg text-muted">/development</span>
        </div>
        <div class="flex items-stretch text-muted">
          <NuxtLink to="/" class="seg border-l border-border">home</NuxtLink>
        </div>
      </div>

      <article class="px-6 py-8 md:px-10 md:py-10 prose-dudu">
        <h1>Development</h1>
        <p class="text-sm text-muted">mise toolchain, builds, and environment checks.</p>

        <p>
          Dudu uses <a href="https://mise.jdx.dev/">mise</a> for tool versions and development
          tasks. Project settings live in <code>mise.toml</code>; all build commands run locally.
        </p>

        <h2>1. Toolchain</h2>
        <p><code>mise install</code> manages these tools:</p>
        <ul>
          <li><strong>Android/JVM</strong>: Java 17 for Gradle and Android builds.</li>
          <li><strong>Native</strong>: Zig 0.17.0 and Rust stable with the Android target.</li>
          <li><strong>Apps and docs</strong>: Node.js 22, pnpm 10, ktfmt, and ktlint.</li>
        </ul>
        <p>
          Android SDK/NDK are machine-level installs: install them with Android Studio or Android
          command-line tools, then make sure <code>ANDROID_HOME</code> points to the SDK
          (default: <code>~/Android/Sdk</code>). Tasks use the newest NDK under
          <code>$ANDROID_HOME/ndk</code>, or <code>ANDROID_NDK_HOME</code> if set.
        </p>

        <h2>2. Setup</h2>
        <pre><code>mise install
mise run check</code></pre>
        <p>
          <code>mise run check</code> verifies Java, Zig, Rust, Node, pnpm, the Android SDK, and
          the Android NDK.
        </p>

        <h2>3. Build and run</h2>
        <ul>
          <li><code>mise run build</code> — compile the native JNI library into <code>android/app/src/main/jniLibs/arm64-v8a/libdudu_jni.so</code>.</li>
          <li><code>mise run apk</code> — build the debug APK (depends on <code>build</code>).</li>
          <li><code>mise run app</code> — build, install, and launch Dudu on a connected device.</li>
          <li><code>mise run test</code> — run Android unit tests.</li>
          <li><code>mise run fmt</code> / <code>mise run lint</code> — format or lint Kotlin sources.</li>
        </ul>
        <p>
          The debug APK is written to <code>android/app/build/outputs/apk/debug/app-debug.apk</code>.
          It must include <code>libdudu_jni.so</code>; without the native library, SSH and key
          generation fail on device.
        </p>

        <h2>4. Manual native build</h2>
        <pre><code>export ANDROID_NDK_HOME=/path/to/android-ndk
cd zig-src
zig build jni -Dtarget=aarch64-linux-android</code></pre>
        <p>Then build the Android app with <code>cd android &amp;&amp; ./gradlew assembleDebug</code>.</p>

        <h2>5. Docs site</h2>
        <pre><code>mise run docs       # static output in docs/.output/public
mise run docs-dev   # local development server</code></pre>

        <h2>6. Environment sanity check</h2>
        <pre><code>mise run check
mise current</code></pre>
        <p>
          All required tools and Android paths should resolve before running a build. For suggested
          Zig patterns and style notes, see <NuxtLink to="/zig-style">/zig-style</NuxtLink>.
        </p>
      </article>
    </div>
  </main>
</template>
