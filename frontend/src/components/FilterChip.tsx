import { Chip } from '@mui/material'
import { useTranslation } from 'react-i18next'

interface FilterChipProps {
  label: string
  onClear: () => void
}

// Shows which filter a table has. Clicking the chip clears the filter.
export default function FilterChip({ label, onClear }: FilterChipProps) {
  const { t } = useTranslation()

  return (
    <Chip
      label={label}
      size="small"
      aria-label={t('common.clearFilter', { name: label })}
      onClick={onClear}
      onDelete={onClear}
    />
  )
}
