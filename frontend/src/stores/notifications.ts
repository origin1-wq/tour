import { defineStore } from 'pinia'
import { notificationApi } from '../api'

export const useNotificationStore = defineStore('notifications', {
  state: () => ({
    unreadCount: 0
  }),
  actions: {
    async fetchUnread() {
      try {
        const { data } = await notificationApi.unreadCount()
        this.unreadCount = Number(data?.count ?? 0)
      } catch {
        this.unreadCount = 0
      }
    }
  }
})
