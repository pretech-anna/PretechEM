import request from '@/utils/request'

export interface DeviceVO {
  id: number
  tenantId: number
  tenantName?: string
  serialNumber: string
  model?: string
  brand?: string
  manufacturer?: string
  osVersion?: string
  sdkInt?: number
  securityPatch?: string
  mdmVersion?: string
  deviceOwner?: boolean
  ownerPackage?: string
  ownerClass?: string
  status?: string
  lastHeartbeatAt?: string
  createdAt?: string
}

export interface PageResult<T> {
  list: T[]
  total: number
  page: number
  size: number
}

export function pageDevices(params: {
  page: number
  size: number
  status?: string
  model?: string
  keyword?: string
  tenantId?: number
}): Promise<PageResult<DeviceVO>> {
  return request.get('/admin/devices', { params })
}

export function getDevice(id: number): Promise<DeviceVO> {
  return request.get(`/admin/devices/${id}`)
}
