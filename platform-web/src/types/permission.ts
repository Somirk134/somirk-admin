export type PermissionType = 'MENU' | 'ACTION' | 'API' | 'DATA'

export interface PermissionGrant {
  code: string
  type: PermissionType
}

export interface PermissionPayload {
  permissions: string[]
  grants: PermissionGrant[]
}
