import { useState } from 'react'
import {
  Alert,
  Box,
  Button,
  Checkbox,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  FormControl,
  FormControlLabel,
  MenuItem,
  TextField,
  Typography,
} from '@mui/material'
import { useTranslation } from 'react-i18next'

import type { CompetencyType } from '../../types/overview'
import { headerBackground, tones } from '../../config/tones'
import { getApiErrorMessage } from '../../services/api'
import type {
  AdminCompetency,
  AdminCompetencyInput,
} from '../../services/admin/admin'

interface CompetencyFormPopUpProps {
  open: boolean
  competency: AdminCompetency | null
  onClose: () => void
  onExited: () => void
  onSubmit: (competency: AdminCompetencyInput) => Promise<void>
}

const competencyTypes: CompetencyType[] = [
  'training',
  'license',
  'certificate',
  'skill',
  'other',
]

interface CompetencyFormContentProps {
  competency: AdminCompetency | null
  onClose: () => void
  onSubmit: (competency: AdminCompetencyInput) => Promise<void>
}

// Parent component: renders the dialog and controls when the form is resetting
export default function CompetencyFormPopUp({
  open,
  competency,
  onClose,
  onExited,
  onSubmit,
}: CompetencyFormPopUpProps) {
  return (
    <Dialog
      open={open}
      onClose={onClose}
      maxWidth="xs"
      fullWidth
      aria-labelledby="competency-dialog-title"
      slotProps={{ transition: { onExited } }}
    >
      <CompetencyFormContent
        // Changing the key makes React remount the form, resetting its local state
        // when the dialog opens/closes or a different competency is selected.
        key={`${String(open)}-${String(competency?.id ?? 'new')}`}
        competency={competency}
        onClose={onClose}
        onSubmit={onSubmit}
      />
    </Dialog>
  )
}

// Child component: manages the form fields, validation and submission
function CompetencyFormContent({
  competency,
  onClose,
  onSubmit,
}: CompetencyFormContentProps) {
  const { t } = useTranslation()

  const [name, setName] = useState(competency?.name ?? '')

  const [type, setType] = useState<CompetencyType | ''>(competency?.type ?? '')

  const [validForLimitedTime, setValidForLimitedTime] = useState(
    competency?.validityMonths !== null
  )

  const [validityMonths, setValidityMonths] = useState(
    competency?.validityMonths == null ? '1' : String(competency.validityMonths)
  )

  const [error, setError] = useState<string | null>(null)

  const [submitting, setSubmitting] = useState(false)

  const isEditing = competency !== null

  const handleSubmit = async () => {
    setError(null)
    const months = Number(validityMonths)

    if (
      !name.trim() ||
      type === '' ||
      (validForLimitedTime && (!Number.isInteger(months) || months < 1))
    ) {
      setError(t('adminCompetencies.errors.validation'))
      return
    }

    setSubmitting(true)

    try {
      await onSubmit({
        name: name.trim(),
        type,
        validityMonths: validForLimitedTime ? months : null,
      })

      onClose()
    } catch (submitError: unknown) {
      setError(
        getApiErrorMessage(
          submitError,
          t(
            isEditing
              ? 'adminCompetencies.errors.update'
              : 'adminCompetencies.errors.create'
          ),
          {
            400: t('adminCompetencies.errors.createBadRequest'),
            404: t('adminCompetencies.errors.updateNotFound'),
            409: t('adminCompetencies.errors.conflict'),
          }
        )
      )
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <>
      <DialogTitle
        id="competency-dialog-title"
        variant="h2"
        sx={{
          bgcolor: headerBackground,
          color: tones.info.main,
        }}
      >
        {t(
          isEditing
            ? 'adminCompetencies.dialog.editTitle'
            : 'adminCompetencies.dialog.title'
        )}
      </DialogTitle>

      <DialogContent
        sx={{
          display: 'flex',
          flexDirection: 'column',
          gap: 5,
          '&:first-of-type': { pt: 3 },
        }}
      >
        <Box>
          <Typography component="div" variant="subtitle1" sx={{ mb: 0.5 }}>
            {t('adminCompetencies.dialog.name')}{' '}
            <Box component="span" sx={{ color: tones.danger.main }}>
              *
            </Box>
          </Typography>

          <TextField
            fullWidth
            required
            size="small"
            value={name}
            slotProps={{
              htmlInput: {
                'aria-label': t('adminCompetencies.dialog.name'),
              },
            }}
            onChange={(event) => {
              setName(event.target.value)
              setError(null)
            }}
          />
        </Box>

        <Box>
          <Typography component="div" variant="subtitle1" sx={{ mb: 0.5 }}>
            {t('adminCompetencies.dialog.type')}{' '}
            <Box component="span" sx={{ color: tones.danger.main }}>
              *
            </Box>
          </Typography>

          <TextField
            fullWidth
            required
            select
            size="small"
            value={type}
            slotProps={{
              select: {
                'aria-label': t('adminCompetencies.dialog.type'),
              },
            }}
            onChange={(event) => {
              const selectedType = competencyTypes.find(
                (competencyType) => competencyType === event.target.value
              )

              setType(selectedType ?? '')
              setError(null)
            }}
          >
            {competencyTypes.map((competencyType) => (
              <MenuItem key={competencyType} value={competencyType}>
                {t(`competencies.types.${competencyType}`)}
              </MenuItem>
            ))}
          </TextField>
        </Box>

        <FormControl>
          <Typography component="div" variant="subtitle1">
            {t('adminCompetencies.dialog.validity')}{' '}
            <Box component="span" sx={{ color: tones.danger.main }}>
              *
            </Box>
          </Typography>

          <FormControlLabel
            control={
              <Checkbox
                size="small"
                checked={validForLimitedTime}
                onChange={(event) => {
                  setValidForLimitedTime(event.target.checked)
                  setError(null)
                }}
              />
            }
            label={t('adminCompetencies.dialog.limitedTime')}
          />

          <FormControlLabel
            control={
              <Checkbox
                size="small"
                checked={!validForLimitedTime}
                onChange={(event) => {
                  setValidForLimitedTime(!event.target.checked)
                  setError(null)
                }}
              />
            }
            label={t('adminCompetencies.dialog.noExpiry')}
          />
        </FormControl>

        {validForLimitedTime && (
          <Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
            <Typography variant="body1">
              {t('adminCompetencies.dialog.validFor')}
            </Typography>

            <TextField
              type="number"
              size="small"
              value={validityMonths}
              onChange={(event) => {
                setValidityMonths(event.target.value)
                setError(null)
              }}
              slotProps={{
                htmlInput: {
                  min: 1,
                  step: 1,
                  'aria-label': t(
                    'adminCompetencies.dialog.validityMonthsLabel'
                  ),
                },
              }}
              sx={{ width: 64 }}
            />

            <Typography variant="body1">
              {t('adminCompetencies.dialog.month', {
                count: Number(validityMonths),
              })}
            </Typography>
          </Box>
        )}

        {error && <Alert severity="error">{error}</Alert>}
      </DialogContent>

      <DialogActions sx={{ px: 2, pb: 2, gap: 2 }}>
        <Button
          onClick={onClose}
          variant="outlined"
          color="inherit"
          disabled={submitting}
        >
          {t('adminCompetencies.dialog.cancel')}
        </Button>

        <Button
          type="button"
          variant="contained"
          onClick={() => {
            void handleSubmit()
          }}
          disabled={submitting}
          sx={{
            bgcolor: tones.info.main,
          }}
        >
          {submitting
            ? t(
                isEditing
                  ? 'adminCompetencies.dialog.updating'
                  : 'adminCompetencies.dialog.adding'
              )
            : t(
                isEditing
                  ? 'adminCompetencies.dialog.save'
                  : 'adminCompetencies.dialog.add'
              )}
        </Button>
      </DialogActions>
    </>
  )
}
