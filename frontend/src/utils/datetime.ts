import dayjs from 'dayjs'

/** 后端 LocalDateTime 带 T，表格统一按此格式展示 */
export function formatTime(value?: string | null): string {
  if (!value) return '—'
  return dayjs(value).format('YYYY-MM-DD HH:mm:ss')
}
