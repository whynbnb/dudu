<script setup lang="ts">
useSeoMeta({
  title: 'Zig Notes · dudu',
  description: 'Suggested Zig patterns and style notes for the dudu native bridge.',
})
</script>

<template>
  <main class="min-h-screen px-4 py-6 md:py-10">
    <div class="mx-auto w-full max-w-4xl border border-border bg-bg overflow-hidden">
      <div class="tui-bar flex items-stretch justify-between border-b border-border text-xs">
        <div class="flex items-stretch">
          <span class="seg bg-accent text-onAccent font-bold">DOC</span>
          <span class="seg text-fg">dudu</span>
          <span class="seg text-muted">/zig-style</span>
        </div>
        <div class="flex items-stretch text-muted">
          <NuxtLink to="/development" class="seg border-l border-border">development</NuxtLink>
          <NuxtLink to="/" class="seg border-l border-border">home</NuxtLink>
        </div>
      </div>

      <article class="px-6 py-8 md:px-10 md:py-10 prose-dudu">
        <h1>Zig Notes</h1>
        <p class="text-sm text-muted">Reference patterns for the Zig side of Dudu.</p>

        <p>
          These notes are suggestions collected from the project's Zig code, not strict rules.
          Match the file you are editing and use judgment. Zig APIs move quickly, so verify
          against the version in <code>mise.toml</code> before relying on a snippet.
        </p>

        <h2>Discovering APIs</h2>
        <p><code>zigdoc</code> is a convenient way to inspect the standard library and dependencies:</p>
        <pre><code>zigdoc std.fs
zigdoc std.posix.getuid
zigdoc ghostty-vt.Terminal</code></pre>

        <h2>Common patterns</h2>
        <p>These reflect recent Zig APIs and may differ from older examples.</p>

        <h3>ArrayList</h3>
        <pre><code>var list: std.ArrayList(u32) = .empty;
defer list.deinit(allocator);
try list.append(allocator, 42);</code></pre>

        <h3>stdout/stderr writer</h3>
        <pre><code>var buf: [4096]u8 = undefined;
const writer = std.fs.File.stdout().writer(&amp;buf);
defer writer.flush() catch {};
try writer.print("hello {s}\n", .{"world"});</code></pre>

        <h3>build.zig executable/test</h3>
        <pre><code>b.addExecutable(.{
    .name = "foo",
    .root_module = b.createModule(.{
        .root_source_file = b.path("src/main.zig"),
        .target = target,
        .optimize = optimize,
    }),
});</code></pre>

        <h2>Suggested code style</h2>
        <ul>
          <li><strong>Naming</strong>: <code>camelCase</code> functions/methods, <code>snake_case</code> variables and parameters, <code>PascalCase</code> types, <code>SCREAMING_SNAKE_CASE</code> constants.</li>
          <li><strong>Struct initialization</strong>: prefer <code>const foo: Type = .{ .field = value };</code> over repeating the type name.</li>
          <li><strong>File structure</strong>: start with a <code>//!</code> module comment, then imports from <code>std</code> to <code>builtin</code> to project modules; use <code>std.log.scoped(...)</code> for logging.</li>
          <li><strong>Function order</strong>: <code>init</code> → <code>deinit</code> → public API → private helpers.</li>
          <li><strong>Memory</strong>: pass allocators explicitly and use <code>errdefer</code> for cleanup on error.</li>
          <li><strong>Docs</strong>: <code>///</code> for public API, <code>//</code> for implementation notes; explain why more than what.</li>
          <li><strong>Tests</strong>: inline tests are welcome; register them in the relevant test block.</li>
        </ul>

        <h2>Safety suggestions</h2>
        <p>
          Inspired by <a href="https://github.com/tigerbeetle/tigerbeetle/blob/main/docs/TIGER_STYLE.md">TigerStyle</a>:
        </p>
        <ul>
          <li><strong>Assertions</strong>: target real invariants — bounds checks, null checks before dereference, API boundaries, and state transitions. Avoid trivially true assertions or re-checking internal arguments.</li>
          <li><strong>Function size</strong>: keep functions focused (roughly under 70 lines when practical); centralize control flow and move pure computation into helpers.</li>
          <li><strong>Comments</strong>: explain the reason behind non-obvious thresholds, timing values, and protocol behavior.</li>
        </ul>
      </article>
    </div>
  </main>
</template>
