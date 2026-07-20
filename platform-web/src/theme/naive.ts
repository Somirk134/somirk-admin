import type { GlobalThemeOverrides } from 'naive-ui'

/** 与 theme.css --somirk-font-family 保持一致 */
export const APP_FONT_FAMILY =
  "Inter, -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, 'Noto Sans', 'PingFang SC', 'Hiragino Sans GB', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif"

export const THEME_COLORS = [
  { name: '企业蓝', color: '#1677ff' },
  { name: '墨黑', color: '#0f172a' },
  { name: '拂晓蓝', color: '#1890ff' },
  { name: '薄荷绿', color: '#18a058' },
  { name: '薄暮', color: '#f5222d' },
  { name: '火山', color: '#fa541c' },
  { name: '日暮', color: '#faad14' },
  { name: '明青', color: '#13c2c2' },
  { name: '极客蓝', color: '#2f54eb' },
  { name: '酱紫', color: '#722ed1' }
]

function lighten(hex: string, amount: number) {
  const h = hex.replace('#', '')
  const r = Math.min(255, parseInt(h.slice(0, 2), 16) + amount)
  const g = Math.min(255, parseInt(h.slice(2, 4), 16) + amount)
  const b = Math.min(255, parseInt(h.slice(4, 6), 16) + amount)
  return `#${r.toString(16).padStart(2, '0')}${g.toString(16).padStart(2, '0')}${b.toString(16).padStart(2, '0')}`
}

function darken(hex: string, amount: number) {
  const h = hex.replace('#', '')
  const r = Math.max(0, parseInt(h.slice(0, 2), 16) - amount)
  const g = Math.max(0, parseInt(h.slice(2, 4), 16) - amount)
  const b = Math.max(0, parseInt(h.slice(4, 6), 16) - amount)
  return `#${r.toString(16).padStart(2, '0')}${g.toString(16).padStart(2, '0')}${b.toString(16).padStart(2, '0')}`
}

export function adjustColor(hex: string, amount: number) {
  return amount >= 0 ? lighten(hex, amount) : darken(hex, Math.abs(amount))
}

function palette(baseColor: string) {
  return {
    primary: baseColor,
    hover: lighten(baseColor, 30),
    pressed: darken(baseColor, 20),
    suppl: darken(baseColor, 10),
    light: lighten(baseColor, 60),
    lighter: lighten(baseColor, 80)
  }
}

export function lightThemeOverrides(primaryColor: string): GlobalThemeOverrides {
  const colors = palette(primaryColor)
  return {
    common: {
      fontFamily: APP_FONT_FAMILY,
      fontFamilyMono: "ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, 'Liberation Mono', 'Courier New', monospace",
      primaryColor: colors.primary,
      primaryColorHover: colors.hover,
      primaryColorPressed: colors.pressed,
      primaryColorSuppl: colors.suppl,
      textColorBase: '#1f2937',
      textColor1: '#1f2937',
      textColor2: '#6b7280',
      textColor3: '#9ca3af',
      borderColor: '#e5e7eb',
      dividerColor: '#e5e7eb',
      inputColor: '#f9fafb',
      tableColor: '#ffffff',
      cardColor: '#ffffff',
      modalColor: '#ffffff',
      popoverColor: '#ffffff',
      borderRadius: '8px',
      borderRadiusSmall: '6px',
      bodyColor: '#f3f4f6',
      hoverColor: '#f3f4f6'
    },
    Button: { borderRadiusMedium: '8px', heightMedium: '36px' },
    Card: { borderRadius: '12px', paddingMedium: '20px', borderColor: '#e5e7eb' },
    DataTable: {
      borderRadius: '12px',
      thColor: '#f9fafb',
      thTextColor: '#6b7280',
      thFontWeight: '600',
      tdColor: '#ffffff',
      borderColor: '#e5e7eb'
    },
    Input: { borderRadius: '8px', heightMedium: '36px', color: '#f9fafb' },
    InternalSelection: {
      borderRadius: '8px',
      color: '#f9fafb',
      colorActive: '#f9fafb'
    },
    Form: {
      labelFontSizeTopMedium: '14px',
      labelTextColor: '#374151'
    },
    Menu: {
      itemHeight: '44px',
      borderRadius: '8px',
      itemColorActive: '#f3f4f6',
      itemColorActiveHover: '#e5e7eb',
      itemTextColorActive: colors.primary,
      itemIconColorActive: colors.primary
    },
    Dialog: { borderRadius: '12px' }
  }
}

export function darkThemeOverrides(primaryColor: string): GlobalThemeOverrides {
  const colors = palette(primaryColor)
  return {
    common: {
      fontFamily: APP_FONT_FAMILY,
      fontFamilyMono: "ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, 'Liberation Mono', 'Courier New', monospace",
      primaryColor: colors.light,
      primaryColorHover: colors.lighter,
      primaryColorPressed: colors.primary,
      primaryColorSuppl: colors.hover,
      bodyColor: '#101014',
      cardColor: '#18181c',
      modalColor: '#18181c',
      popoverColor: '#27272a',
      tableColor: '#18181c',
      inputColor: '#27272a',
      borderColor: '#3f3f46',
      dividerColor: '#3f3f46',
      hoverColor: '#27272a',
      borderRadius: '8px'
    },
    Button: { borderRadiusMedium: '8px', heightMedium: '36px' },
    Card: { borderRadius: '12px', color: '#18181c', borderColor: '#3f3f46' },
    DataTable: {
      borderRadius: '12px',
      thColor: '#262629',
      thTextColor: '#ffffffa6',
      tdColor: '#18181c',
      tdColorHover: '#262629',
      borderColor: '#3f3f46'
    },
    Input: { borderRadius: '8px', color: '#27272a', border: '1px solid #3f3f46' },
    InternalSelection: {
      borderRadius: '8px',
      color: '#27272a',
      colorActive: '#27272a',
      border: '1px solid #3f3f46'
    },
    Menu: {
      itemHeight: '44px',
      borderRadius: '8px',
      color: '#18181c',
      itemColorActive: '#27272a',
      itemTextColorActive: colors.light,
      itemIconColorActive: colors.light
    },
    Dialog: { borderRadius: '12px', color: '#18181c' }
  }
}
