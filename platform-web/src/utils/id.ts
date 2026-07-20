/** 表格短 ID：mock 去前缀；UUID 显示末段后 6 位 */
export function shortId(id: string | number | null | undefined): string {
  if (id == null || id === '') return '-'
  const text = String(id)
  if (/^[a-z]+-\d+$/i.test(text)) {
    return text.replace(/^[a-z]+-/i, '')
  }
  const last = text.includes('-') ? text.slice(text.lastIndexOf('-') + 1) : text
  return last.length > 6 ? last.slice(-6) : last
}
