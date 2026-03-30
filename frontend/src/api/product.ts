import client from './client'

function compactParams(params: Record<string, string | number | undefined>) {
  return Object.fromEntries(
    Object.entries(params).filter(([, v]) => v !== undefined && v !== '' && v !== null)
  ) as Record<string, string | number>
}

export const productApi = {
  list: () => client.get('/products'),
  /** 商户工作台：产品列表 + stockWarnCount */
  merchantList: () => client.get('/products/merchant'),
  get: (id: number) => client.get(`/products/${id}`),
  search: (params: Record<string, string | number | undefined>) =>
    client.get('/products/search', { params: compactParams(params) }),
  /** 普通用户浏览产品详情时上报，用于推荐与最近浏览 */
  recordView: (productId: number) => client.post(`/products/${productId}/view`),
  create: (payload: unknown) => client.post('/products', payload),
  update: (id: number, payload: unknown) => client.put(`/products/${id}`, payload),
  remove: (id: number) => client.delete(`/products/${id}`),
  audit: (id: number, status: string) =>
    client.put(`/products/${id}/audit`, null, { params: { status } }),
  reviews: (productId: number) => client.get(`/products/${productId}/reviews`),
  reviewStats: (productId: number) => client.get(`/products/${productId}/reviews/stats`)
}
