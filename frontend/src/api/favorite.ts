import client from './client'

export const favoriteApi = {
  list: () => client.get('/favorites'),
  /** 猜你喜欢：与收藏品类/标签相似且未收藏的产品 */
  similar: () => client.get('/favorites/similar'),
  check: (productId: number) => client.get(`/favorites/${productId}/check`),
  toggle: (productId: number) => client.post(`/favorites/${productId}`),
  batchDelete: (productIds: number[]) =>
    client.delete('/favorites/batch', { data: { productIds } })
}
