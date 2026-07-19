import { defineConfig, presetAttributify, presetIcons, presetUno } from 'unocss'

export default defineConfig({
  presets: [presetUno(), presetAttributify(), presetIcons()],
  shortcuts: {
    'surface-card': 'rounded-2xl border border-[var(--border)] bg-[var(--surface)] shadow-[var(--shadow-card)]',
    'focus-ring': 'focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--brand)]/45'
  }
})

