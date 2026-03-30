import client from './client'

export const auditApi = {
  list: (params: { page: number; size: number }) => client.get('/audits', { params })
}
