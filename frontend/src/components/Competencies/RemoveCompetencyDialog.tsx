import {
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Typography,
} from '@mui/material'
import { alpha } from '@mui/material/styles'
import { useTranslation } from 'react-i18next'
import { tones } from '../../config/tones'

interface RemoveCompetencyDialogProps {
  open: boolean
  competencyName?: string
  onConfirm: () => void
  onCancel: () => void
}

export default function RemoveCompetencyDialog({
  open,
  competencyName,
  onConfirm,
  onCancel,
}: RemoveCompetencyDialogProps) {
  const { t } = useTranslation()

  // Displays the confirmation dialog only when open is true.
  // Closing the dialog through the backdrop or Escape also triggers onCancel.
  return (
    <Dialog open={open} onClose={onCancel} maxWidth="xs" fullWidth>
      <DialogTitle sx={{ typography: 'h5', textAlign: 'center', pt: 3 }}>
        {t('competencies.removeDialog.title')}
      </DialogTitle>

      <DialogContent>
        <Typography variant="body2" sx={{ textAlign: 'center' }}>
          {t('competencies.removeDialog.message', {
            name: competencyName ?? '',
          })}
        </Typography>
      </DialogContent>

      <DialogActions sx={{ justifyContent: 'center', gap: 4, pb: 3, pt: 2 }}>
        <Button
          variant="contained"
          // Confirms the removal; the parent component handles the actual action.
          onClick={onConfirm}
          sx={{
            borderRadius: 5,
            px: 4,
            bgcolor: tones.info.main,
          }}
        >
          {t('competencies.removeDialog.confirm')}
        </Button>

        <Button
          variant="contained"
          // Closes the dialog without removing the competency.
          onClick={onCancel}
          sx={{
            borderRadius: 5,
            px: 4,
            bgcolor: tones.info.background,
            color: 'text.primary',
            boxShadow: 'none',
            '&:hover': {
              bgcolor: alpha(tones.info.main, 0.2),
              boxShadow: 'none',
            },
          }}
        >
          {t('competencies.removeDialog.cancel')}
        </Button>
      </DialogActions>
    </Dialog>
  )
}
