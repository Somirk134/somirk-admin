import { marked } from 'marked'

marked.setOptions({
  gfm: true,
  breaks: true
})

export function renderMarkdown(content: string) {
  return marked.parse(content, { async: false }) as string
}

export function isMarkdownFile(name: string, language?: string) {
  return name.endsWith('.md') || language === 'markdown'
}
