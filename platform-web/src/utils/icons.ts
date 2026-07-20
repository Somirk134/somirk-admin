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
  PulseOutline,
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
  FolderOpenOutline: markRaw(FolderOpenOutline),
  DocumentsOutline: markRaw(DocumentsOutline),
  NotificationsOutline: markRaw(NotificationsOutline),
  ChatbubbleOutline: markRaw(ChatbubbleOutline),
  MegaphoneOutline: markRaw(MegaphoneOutline),
  HammerOutline: markRaw(HammerOutline),
  CodeSlashOutline: markRaw(CodeSlashOutline)
}

export function resolveNavIcon(name: string | null): Component | null {
  if (!name) return null
  return navIconMap[name] ?? null
}
