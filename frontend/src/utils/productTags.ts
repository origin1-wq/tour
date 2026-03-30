/** 与后端 parseTags 一致：逗号/中文逗号/顿号/分号分隔 */
export function splitProductTags(raw?: string | null): string[] {
  if (!raw?.trim()) return []
  return raw.split(/[,，、;；]/g).map((s) => s.trim()).filter(Boolean)
}
