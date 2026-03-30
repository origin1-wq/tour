import client from './client'

export type LoginPayload = { username: string; password: string }
export type RegisterPayload = {
  username: string
  password: string
  phone: string
  role: string
  /** 逗号分隔，可选 */
  preferences?: string
}

export const authApi = {
  login: (payload: LoginPayload) => client.post('/auth/login', payload),
  register: (payload: RegisterPayload) => client.post('/auth/register', payload)
}
