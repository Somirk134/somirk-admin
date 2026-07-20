let seq = 1000
export function nextId(prefix = 'id') {
  seq += 1
  return `${prefix}-${seq}`
}
