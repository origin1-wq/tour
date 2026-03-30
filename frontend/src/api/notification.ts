import client from './client'

export const notificationApi = {
  unreadCount: () => client.get('/notifications/unread-count'),
  list: () => client.get('/notifications'),
  markRead: (id: number) => client.put(`/notifications/${id}/read`),
  readAll: () => client.put('/notifications/read-all')
}
