export type Tone =
  | 'danger'
  | 'warning'
  | 'info'
  | 'success'
  | 'renewal'
  | 'star'
  | 'criticalBadge'

interface ToneColors {
  main: string
  text: string
  background: string
}

export const tones: Record<Tone, ToneColors> = {
  danger: { main: '#E61E1E', text: '#000000', background: '#EB4C4C' },
  warning: { main: '#E17A14', text: '#000000', background: '#F0A356' },
  info: { main: '#034182', text: '#000000', background: '#e0e3e8' },
  success: { main: '#339C9C', text: '#000000', background: '#92CC8A' },
  renewal: { main: '#034182', text: '#000000', background: '#e0e3e8' },
  star: { main: '#ffee00', text: '#000000', background: '#ffee00' },
  criticalBadge: { main: '#c9a227', text: '#8a6d00', background: '#fdf3c8' },
}

export const qualificationFormColors = {
  panel: '#f9f9fc',
  fieldGroup: '#e5e9f1',
  tableHeader: '#d4dcea',
  input: '#f4f4f4',
  outline: tones.info.main,
  requiredMark: tones.danger.main,
} as const

export const headerBackground = '#e6eef5'

export const qualificationListHeaderBackground = '#e4edf5'
