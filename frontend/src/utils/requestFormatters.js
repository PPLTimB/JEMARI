/**
 * Helper pemformatan dan URL aset bersama untuk modul Request Freelancer (PBI-17)
 */

export function formatRupiah(value) {
  const num = Number(value || 0)
  return new Intl.NumberFormat('id-ID', {
    style: 'currency',
    currency: 'IDR',
    minimumFractionDigits: 0,
    maximumFractionDigits: 0,
  }).format(num)
}

export function formatDateId(dateStr) {
  if (!dateStr) return '-'
  const date = new Date(dateStr)
  if (Number.isNaN(date.getTime())) return String(dateStr)
  return date.toLocaleDateString('id-ID', {
    day: 'numeric',
    month: 'short',
    year: 'numeric',
  })
}

export function formatRemainingDays(deadlineStr) {
  if (!deadlineStr) {
    return { text: 'Tanpa tenggat', variant: 'normal' }
  }
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  const target = new Date(deadlineStr)
  target.setHours(0, 0, 0, 0)

  if (Number.isNaN(target.getTime())) {
    return { text: String(deadlineStr), variant: 'normal' }
  }

  const diffDays = Math.round((target - today) / (1000 * 60 * 60 * 24))
  if (diffDays < 0) {
    return { text: `Lewat ${Math.abs(diffDays)} hari`, variant: 'expired' }
  }
  if (diffDays === 0) {
    return { text: 'Berakhir hari ini', variant: 'urgent' }
  }
  if (diffDays <= 3) {
    return { text: `${diffDays} hari lagi`, variant: 'urgent' }
  }
  return { text: `${diffDays} hari lagi`, variant: 'normal' }
}

export function resolveAssetUrl(rawUrl) {
  if (!rawUrl) return ''
  const trimmed = String(rawUrl).trim()
  if (!trimmed) return ''
  if (trimmed.startsWith('http://') || trimmed.startsWith('https://') || trimmed.startsWith('data:')) {
    return trimmed
  }
  if (trimmed.startsWith('/api/')) {
    return trimmed
  }
  const apiOrigin = (import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api').replace(/\/api\/?$/, '')
  if (trimmed.startsWith('/')) {
    return `${apiOrigin}${trimmed}`
  }
  return `${apiOrigin}/uploads/${encodeURIComponent(trimmed)}`
}

export function formatMonitoringStatus(status) {
  const labels = {
    DIBUKA: 'Dibuka',
    MENUNGGU_PEMBAYARAN: 'Menunggu Pembayaran',
    DIPROSES: 'Diproses',
    SELESAI: 'Selesai',
    DITUTUP: 'Ditutup',
    DIBATALKAN: 'Dibatalkan',
  }
  return labels[status] || status || '-'
}

export function getMonitoringStatusBadgeClass(status) {
  const classes = {
    DIBUKA: 'badge-dibuka',
    MENUNGGU_PEMBAYARAN: 'badge-menunggu',
    DIPROSES: 'badge-diproses',
    SELESAI: 'badge-selesai',
    DITUTUP: 'badge-ditutup',
    DIBATALKAN: 'badge-dibatalkan',
  }
  return classes[status] || 'badge-ditutup'
}

export function formatItemTypeLabel(itemType) {
  if (itemType === 'REQUEST') return 'Request'
  if (itemType === 'PROJECT') return 'Proyek'
  return itemType || '-'
}

export function formatDateTimeId(dateTimeStr) {
  if (!dateTimeStr) return '-'
  const date = new Date(dateTimeStr)
  if (Number.isNaN(date.getTime())) return String(dateTimeStr)
  return date.toLocaleDateString('id-ID', {
    day: 'numeric',
    month: 'short',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  })
}
