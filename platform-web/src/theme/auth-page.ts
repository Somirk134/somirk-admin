import type { GlobalThemeOverrides } from 'naive-ui'
import { APP_FONT_FAMILY } from '@/theme/naive'

/** 登录 / 注册页强制浅色组件主题 */
export const authPageThemeOverrides: GlobalThemeOverrides = {
  common: {
    fontFamily: APP_FONT_FAMILY,
    primaryColor: '#111827',
    primaryColorHover: '#1f2937',
    primaryColorPressed: '#0f172a',
    primaryColorSuppl: '#374151',
    borderRadius: '8px',
    bodyColor: '#ffffff',
    cardColor: '#ffffff',
    textColor1: '#111827',
    textColor2: '#6b7280',
    borderColor: '#e5e7eb',
    placeholderColor: '#c2c2c2'
  },
  Input: {
    heightLarge: '40px',
    fontSizeLarge: '14px',
    borderRadius: '8px',
    color: '#ffffff',
    colorFocus: '#ffffff',
    colorDisabled: '#f5f5f5',
    textColor: '#333639',
    placeholderColor: '#c2c2c2',
    border: '1px solid #e0e0e6',
    borderHover: '1px solid #d4d4d8',
    borderFocus: '1px solid #111827',
    boxShadowFocus: '0 0 0 2px rgba(17, 24, 39, 0.08)',
    caretColor: '#111827',
    iconColor: '#9ca3af'
  },
  Form: {
    labelFontSizeTopLarge: '14px',
    labelFontWeight: '500',
    labelTextColor: '#374151',
    feedbackTextColorError: '#d03050',
    asteriskColor: '#d03050'
  },
  Checkbox: {
    fontSizeLarge: '14px',
    textColor: '#4b5563',
    colorChecked: '#111827',
    borderChecked: '1px solid #111827',
    borderFocus: '1px solid #111827'
  },
  Button: {
    heightLarge: '40px',
    fontSizeLarge: '14px',
    borderRadiusLarge: '8px',
    fontWeight: '600',
    textColorPrimary: '#ffffff',
    colorPrimary: '#111827',
    colorHoverPrimary: '#1f2937',
    colorPressedPrimary: '#0f172a',
    colorFocusPrimary: '#111827'
  }
}
