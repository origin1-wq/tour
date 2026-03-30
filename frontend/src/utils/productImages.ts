/** 解析后端 imageUrls：逗号分隔，或 JSON 数组字符串 */
export function parseProductImageUrls(raw: string | null | undefined): string[] {
  if (!raw?.trim()) return []
  const t = raw.trim()
  if (t.startsWith('[')) {
    try {
      const arr = JSON.parse(t) as unknown
      return Array.isArray(arr) ? (arr as string[]).filter((x) => typeof x === 'string' && x.trim()) : []
    } catch {
      return []
    }
  }
  return t
    .split(',')
    .map((s) => s.trim())
    .filter(Boolean)
}

export function firstProductImage(row: {
  productId: number
  imageUrls?: string
  imageUrl?: string
  image?: string
}): string {
  const urls = parseProductImageUrls(row.imageUrls ?? '')
  if (urls.length) return urls[0]
  return row.imageUrl || row.image || `https://picsum.photos/seed/${row.productId}/420/240`
}
