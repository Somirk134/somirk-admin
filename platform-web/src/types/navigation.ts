export interface NavigationItem {
  id: string
  parentId: string | null
  name: string
  path: string | null
  icon: string | null
  permission: string | null
  type: string
  sort: number
  visible: boolean
  source: 'PLATFORM' | 'PLUGIN' | string
  children: NavigationItem[]
}
