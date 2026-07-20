import { zipSync, strToU8 } from 'fflate'

export interface ZipEntry {
  path: string
  content: string
}

export function downloadZip(entries: ZipEntry[], filename: string) {
  const files: Record<string, Uint8Array> = {}
  entries.forEach(entry => {
    files[entry.path] = strToU8(entry.content)
  })
  const zipped = zipSync(files, { level: 6 })
  const blob = new Blob([zipped], { type: 'application/zip' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  link.click()
  URL.revokeObjectURL(url)
}
