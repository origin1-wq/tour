import client from './client'

export const orderApi = {
  list: () => client.get('/orders'),
  create: (payload: unknown) => client.post('/orders', payload),
  /** 批量取消待支付订单（全部为 UNPAID 才成功） */
  batchCancel: (orderIds: number[]) => client.put('/orders/batch/cancel', { orderIds }),
  pay: (id: number) => client.put(`/orders/${id}/pay`),
  cancel: (id: number) => client.put(`/orders/${id}/cancel`),
  refund: (id: number, approve: boolean) =>
    client.put(`/orders/${id}/refund`, null, { params: { approve } }),
  update: (id: number, body: unknown) => client.put(`/orders/${id}`, body),
  remove: (id: number) => client.delete(`/orders/${id}`),
  statsRevenue: () => client.get('/orders/stats/revenue')
}
