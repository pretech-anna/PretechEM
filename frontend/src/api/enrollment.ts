import request from '@/utils/request'

export interface BatchTokenVO {
  enrollmentToken: string
  batchCode: string
  expiresAt: string
  maxActivations: number
  provisioningJson: string
}

export function createBatch(payload: {
  tenantId?: number
  model: string
  batchSize: number
  ttlHours?: number
}): Promise<BatchTokenVO> {
  return request.post('/admin/enrollments', payload)
}
