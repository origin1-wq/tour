import client from './client'

export const userApi = {
  list: () => client.get('/users'),
  me: () => client.get('/users/me'),
  recentViews: () => client.get('/users/me/recent-views'),
  create: (payload: Record<string, unknown>) => client.post('/users', payload),
  update: (id: number, payload: Record<string, unknown>) => client.put(`/users/${id}`, payload),
  remove: (id: number) => client.delete(`/users/${id}`),
  updateProfile: (payload: Record<string, unknown>) => client.post('/users/updateProfile', payload)
}
