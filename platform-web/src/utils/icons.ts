import { markRaw, type Component } from 'vue'
import {
  AnalyticsOutline,
  BookOutline,
  ChatbubbleOutline,
  CodeSlashOutline,
  DocumentTextOutline,
  DocumentsOutline,
  FolderOpenOutline,
  HammerOutline,
  HardwareChipOutline,
  HomeOutline,
  LayersOutline,
  ListOutline,
  LogInOutline,
  MegaphoneOutline,
  MenuOutline,
  NotificationsOutline,
  OptionsOutline,
  PeopleCircleOutline,
  PeopleOutline,
  PersonOutline,
  PieChartOutline,
  PulseOutline,
  ServerOutline,
  SettingsOutline,
  TimerOutline
} from '@vicons/ionicons5'

export const navIconMap: Record<string, Component> = {
  HomeOutline: markRaw(HomeOutline),
  SettingsOutline: markRaw(SettingsOutline),
  PersonOutline: markRaw(PersonOutline),
  PeopleOutline: markRaw(PeopleOutline),
  MenuOutline: markRaw(MenuOutline),
  BookOutline: markRaw(BookOutline),
  OptionsOutline: markRaw(OptionsOutline),
  DocumentTextOutline: markRaw(DocumentTextOutline),
  ListOutline: markRaw(ListOutline),
  LogInOutline: markRaw(LogInOutline),
  PulseOutline: markRaw(PulseOutline),
  PeopleCircleOutline: markRaw(PeopleCircleOutline),
  TimerOutline: markRaw(TimerOutline),
  LayersOutline: markRaw(LayersOutline),
  HardwareChipOutline: markRaw(HardwareChipOutline),
  AnalyticsOutline: markRaw(AnalyticsOutline),
  ServerOutline: markRaw(ServerOutline),
  PieChartOutline: markRaw(PieChartOutline),
  FolderOpenOutline: markRaw(FolderOpenOutline),
  DocumentsOutline: markRaw(DocumentsOutline),
  NotificationsOutline: markRaw(NotificationsOutline),
  ChatbubbleOutline: markRaw(ChatbubbleOutline),
  MegaphoneOutline: markRaw(MegaphoneOutline),
  HammerOutline: markRaw(HammerOutline),
  CodeSlashOutline: markRaw(CodeSlashOutline)
}

/** 路径 → 图标名（接口 icon 缺失时兜底，对齐 Mars） */
export const routeIconFallback: Record<string, string> = {
  '/': 'HomeOutline',
  '/system/user': 'PersonOutline',
  '/system/role': 'PeopleOutline',
  '/system/menu': 'MenuOutline',
  '/system/dict': 'BookOutline',
  '/system/settings': 'OptionsOutline',
  '/log/operlog': 'ListOutline',
  '/log/loginlog': 'LogInOutline',
  '/monitor/online': 'PeopleCircleOutline',
  '/monitor/job': 'TimerOutline',
  '/monitor/cache': 'LayersOutline',
  '/monitor/server': 'HardwareChipOutline',
  '/monitor/api-access': 'AnalyticsOutline',
  '/monitor/server-manager': 'ServerOutline',
  '/monitor/druid': 'PieChartOutline',
  '/file/list': 'DocumentsOutline',
  '/message/notice': 'MegaphoneOutline',
  '/message/chat': 'ChatbubbleOutline',
  '/tool/gen': 'CodeSlashOutline'
}

export function resolveNavIcon(name: string | null | undefined, path?: string | null): Component {
  const key = typeof name === 'string' ? name.trim() : ''
  if (key && navIconMap[key]) return navIconMap[key]
  const routeKey = typeof path === 'string' ? path.trim() : ''
  if (routeKey) {
    const fallback = routeIconFallback[routeKey]
    if (fallback && navIconMap[fallback]) return navIconMap[fallback]
  }
  return navIconMap.MenuOutline
}
