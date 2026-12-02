import { Chip } from '@mui/material'
import { useTranslation } from 'react-i18next'

import ShieldOutlinedIcon from '@mui/icons-material/ShieldOutlined'
import { tones } from '../config/tones'

export default function CriticalBadge() {
  const { t } = useTranslation()

  return (
    <Chip
      icon={<ShieldOutlinedIcon />}
      label={t('common.critical')}
      aria-label={t('common.critical')}
      size="small"
      variant="outlined"
      sx={{
        height: 24,
        borderRadius: 1,
        borderColor: tones.criticalBadge.main,
        bgcolor: tones.criticalBadge.background,
        color: tones.criticalBadge.text,
        fontSize: 12,
        fontWeight: 600,
        '& .MuiChip-icon': {
          ml: 0.75,
          // On phones only the icon is shown, so keep it symmetric.
          mr: { xs: 0.75, sm: '-6px' },
          fontSize: 15,
          color: tones.criticalBadge.text,
        },
        '& .MuiChip-label': {
          pl: 0.5,
          pr: 1,
          display: { xs: 'none', sm: 'inline' },
        },
      }}
    />
  )
}
