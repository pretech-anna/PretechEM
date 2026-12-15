import request from '@/utils/request'

export interface SnItem {
  id: number
  tenantId: number
  sn: string
  model?: string
  status: string
  deviceId?: number
  activatedAt?: string
  remark?: string
}

export interface PageResult<T> {
  list: T[]
  total: number
}

export function pageSns(params: {
  page: number
  size: number
  tenantId?: number
  status?: string
}): Promise<PageResult<SnItem>> {
  return request.get('/admin/sn-whitelist', { params })
}

export function importSns(payload: {
  tenantId?: number
  items: Array<{ sn: string; model?: string; ownerPkg?: string; ownerCls?: string; remark?: string }>
}): Promise<{ imported: number; revived: number; skipped: number; conflicts: string[] }> {
  return request.post('/admin/sn-whitelist/import', payload)
}

export function resetSn(sn: string, tenantId?: number): Promise<void> {
  return request.post(`/admin/sn-whitelist/${encodeURIComponent(sn)}/reset`, null, {
    params: tenantId ? { tenantId } : {},
  })
}
