import client from './client'

export type RecommendRulePayload = {
  cityWeight: number
  ageWeight: number
  preferenceWeight: number
  behaviorWeight: number
}

export const recommendationApi = {
  personalized: () => client.get('/recommendations/personalized'),
  trending: () => client.get('/recommendations/trending'),
  similar: (productId: number) => client.get(`/recommendations/similar/${productId}`),
  /** 管理员：当前生效权重 */
  getRules: () => client.get('/recommendations/rules'),
  /** 管理员：更新权重（四项和为 100） */
  updateRules: (payload: RecommendRulePayload) => client.put('/recommendations/rules', payload)
}
