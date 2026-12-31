# dudu docs site

Static landing page for [dudu](https://github.com/whynbnb/dudu), built with
Nuxt 3 + Tailwind. Styled to match the in-app terminal aesthetic (Tokyo Night
palette, JetBrains Mono, terminal-block accents).

## Develop

```sh
cd docs
npm install
npm run dev      # local dev server
```

## Build static site

```sh
npm run generate
# output in .output/public — deploy that to any static host
```

If you deploy under a subpath (e.g. GitHub Pages at `/dudu/`):

```sh
NUXT_APP_BASE_URL=/dudu/ npm run generate
```

## Layout

- `app.vue` — single-page landing
- `assets/css/main.css` — global styles + custom utilities (`.term-block`, `.chip`, `.btn`)
- `tailwind.config.js` — palette + fonts
- `pages/index.vue` — landing page
- `pages/privacy.vue` — privacy policy
- `pages/development.vue` — local toolchain, build, and environment guide
- `pages/zig-style.vue` — reference Zig patterns and style notes
- `public/` — logo, sample screenshots and demo gif (copied from `../assets`)
