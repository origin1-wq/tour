import { defineStore } from 'pinia'
import { authApi, userApi } from '../api'

type UserProfile = {
  userId: number
  username: string
  phone: string
  roleType: string
  avatar: string
  email: string
  realName: string
  gender: string
  idCard: string
  companyName: string
  address: string
  contactPerson: string
  /** 逗号分隔旅游偏好 */
  preferences?: string | null
  /** 常驻城市 */
  city?: string | null
  /** 生日 yyyy-MM-dd */
  birthday?: string | null
  /** 逗号分隔出行偏好（推荐优先） */
  travelPreferences?: string | null
}

function readStoredUser(): UserProfile | null {
  const raw = localStorage.getItem('user')
  if (raw == null || raw === '') return null
  try {
    return JSON.parse(raw) as UserProfile
  } catch {
    localStorage.removeItem('user')
    return null
  }
}

export const useAuthStore = defineStore('auth', {
  state: () => ({
    user: readStoredUser()
  }),
  actions: {
    async login(username: string, password: string) {
      const response = await authApi.login({ username, password })
      const data = response.data
      localStorage.setItem('token', data.token)
      await this.fetchMe()
    },
    async register(username: string, password: string, phone: string, role: string, preferences?: string) {
      const response = await authApi.register({
        username,
        password,
        phone,
        role,
        ...(preferences ? { preferences } : {})
      })
      const data = response.data
      localStorage.setItem('token', data.token)
      await this.fetchMe()
    },
    async fetchMe() {
      const response = await userApi.me()
      const data = response.data
      this.user = data
      localStorage.setItem('user', JSON.stringify(data))
    },
    async updateProfile(profileData: any) {
      await userApi.updateProfile(profileData)
      await this.fetchMe()
    },
    logout() {
      localStorage.removeItem('token')
      localStorage.removeItem('user')
      this.user = null
    }
  }
})
