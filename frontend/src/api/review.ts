import client from './client'

export const reviewApi = {
  reviewedOrderIds: () => client.get('/reviews/reviewed-order-ids'),
  mine: () => client.get('/reviews/mine'),
  create: (payload: unknown) => client.post('/reviews', payload),
  update: (reviewId: number, payload: { rating: number; comment?: string }) =>
    client.put(`/reviews/${reviewId}`, payload),
  append: (reviewId: number, payload: { appendComment: string; appendImages?: string }) =>
    client.post(`/reviews/${reviewId}/append`, payload)
}
