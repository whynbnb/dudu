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
        <p class="text-sm text-muted">Local toolchain, builds, and environment checks.</p>

        <p>
          Dudu is a normal local project. The repository's <code>flake.nix</code> is the single
          source of truth for the toolchain, and all build commands can be run from your machine.
        </p>

        <h2>1. Toolchain</h2>
        <p>The Nix development shell provides everything needed to build the native library, Android app, and docs site:</p>
        <ul>
          <li><strong>Android</strong>: SDK platform 36, build-tools 35, platform-tools, NDK 29, CMake, Gradle, JDK 17/21.</li>
          <li><strong>Native</strong>: Zig 0.17.0, Rust toolchain support, and the Android NDK environment variables.</li>
          <li><strong>Apps and docs</strong>: Node.js, pnpm, ktfmt, and ktlint.</li>
        </ul>

        <h2>2. With Nix</h2>
        <p>Install Nix, then enter the development shell from the repository root:</p>
        <pre><code>nix develop</code></pre>
        <p>The shell exports <code>ANDROID_HOME</code>, <code>ANDROID_SDK_ROOT</code>, <code>ANDROID_NDK_HOME</code>, <code>ANDROID_NDK_ROOT</code>, and <code>JAVA_HOME</code>.</p>

        <h2>3. Build and run</h2>
        <ul>
          <li><code>make build</code> — compile the arm64 JNI library into <code>android/app/src/main/jniLibs/arm64-v8a/libdudu_jni.so</code>.</li>
          <li><code>make app</code> — assemble and install the debug APK, then launch Dudu on a connected device.</li>
          <li><code>cd android &amp;&amp; ./gradlew assembleDebug</code> — build the debug APK without installing.</li>
          <li><code>cd android &amp;&amp; ./gradlew testDebugUnitTest</code> — run Android unit tests.</li>
          <li><code>make fmt</code> / <code>make lint</code> — format or lint Kotlin sources.</li>
        </ul>
        <p>The debug APK is written to <code>android/app/build/outputs/apk/debug/app-debug.apk</code>. Run <code>make build</code> first so the APK includes <code>libdudu_jni.so</code>; without it, native SSH and key generation fail on device.</p>

        <h2>4. Without Nix</h2>
        <p>Install JDK 17+, Android SDK/NDK, Zig 0.17.0, Node.js, and pnpm manually, then build the native library:</p>
        <pre><code>export ANDROID_NDK_HOME=/path/to/android-ndk
cd zig-src
zig build jni -Dtarget=aarch64-linux-android</code></pre>
        <p>Then build the app from <code>android/</code> with <code>./gradlew assembleDebug</code>.</p>

        <h2>5. Docs site</h2>
        <pre><code>cd docs
pnpm install
pnpm run dev       # local development server
pnpm run generate  # static output in docs/.output/public</code></pre>

        <h2>6. Environment sanity check</h2>
        <p>After changing the Nix environment or shell setup, verify that the toolchain is available:</p>
        <pre><code>nix print-dev-env .
which zig
which java
echo "$ANDROID_NDK_HOME"</code></pre>
        <p>All three values should resolve before running <code>make build</code>.</p>
      </article>
    </div>
  </main>
</template>
