/** 与后端 PassengerDTO 一致的大陆 18 位身份证 */
export const ID_CARD_PATTERN =
  /^[1-9]\d{5}(18|19|20)\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\d|3[01])\d{3}[0-9Xx]$/

export type PassengerRow = { realName: string; idCard: string }

export function syncPassengerRows(rows: PassengerRow[], quantity: number) {
  const n = Math.max(1, quantity)
  while (rows.length < n) rows.push({ realName: '', idCard: '' })
  while (rows.length > n) rows.pop()
}

export function validatePassengers(rows: PassengerRow[]): string | null {
  for (let i = 0; i < rows.length; i++) {
    const r = rows[i]
    const name = r.realName?.trim() ?? ''
    const card = r.idCard?.trim() ?? ''
    if (!name) return `请填写第 ${i + 1} 位出行人姓名`
    if (!card) return `请填写第 ${i + 1} 位出行人身份证号`
    if (!ID_CARD_PATTERN.test(card)) return `第 ${i + 1} 位身份证号格式不正确`
  }
  return null
}
