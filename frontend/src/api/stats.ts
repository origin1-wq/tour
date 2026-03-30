import client from './client'

export const statsApi = {
  dashboard: () => client.get('/stats/dashboard')
}
