import { useEffect, useRef, useState } from 'react'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import { useTranslation } from 'react-i18next'
import { Link, useNavigate, useParams } from 'react-router'

import RequiredCompetencyPicker from '../../components/Qualifications/RequiredCompetencyPicker'
import {
  createAdminQualification,
  fetchAdminQualification,
  updateAdminQualification,
  type RequiredCompetency,
} from '../../services/admin/adminQualifications'
import { getApiErrorMessage } from '../../services/api'
import { qualificationFormColors } from '../../config/tones'
import PageContainer from '../../components/PageContainer'

export default function AddQualification() {
  const { qualificationId } = useParams<{ qualificationId: string }>()

  // Reset the form when navigating between different qualifications.
  return (
    <QualificationForm
      key={qualificationId ?? 'new'}
      qualificationId={qualificationId}
    />
  )
}

function QualificationForm({
  qualificationId,
}: {
  qualificationId: string | undefined
}) {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const isEditing = qualificationId !== undefined

  const [name, setName] = useState('')
  const [selectedCompetencies, setSelectedCompetencies] = useState<
    RequiredCompetency[]
  >([])
  const [isLoading, setIsLoading] = useState(isEditing)
  const [hasError, setHasError] = useState(false)
  const [isSaving, setIsSaving] = useState(false)
  const [saveError, setSaveError] = useState<unknown>(null)

  // Prevent duplicate requests before the disabled button has rerendered.
  const saveInFlight = useRef(false)

  const trimmedName = name.trim()
  const canSave =
    trimmedName.length > 0 &&
    trimmedName.length <= 255 &&
    selectedCompetencies.length > 0 &&
    !isSaving

  useEffect(() => {
    if (qualificationId === undefined) {
      return
    }

    let active = true

    void fetchAdminQualification(qualificationId)
      .then((qualification) => {
        if (active) {
          setName(qualification.qualificationName)
          setSelectedCompetencies(qualification.requiredCompetencies)
          setIsLoading(false)
        }
      })
      .catch(() => {
        if (active) {
          setHasError(true)
          setIsLoading(false)
        }
      })

    return () => {
      active = false
    }
  }, [qualificationId])

  async function handleSave() {
    if (!canSave || saveInFlight.current) {
      return
    }

    saveInFlight.current = true
    setIsSaving(true)
    setSaveError(null)

    const input = {
      name: trimmedName,
      requiredCompetenciesIds: [
        ...new Set(selectedCompetencies.map((item) => item.competencyId)),
      ],
    }

    try {
      if (qualificationId === undefined) {
        await createAdminQualification(input)
      } else {
        await updateAdminQualification(qualificationId, input)
      }

      // Return only after the backend confirms that the changes were saved.
      void navigate('/admin/qualifications')
    } catch (error) {
      setSaveError(error)
    } finally {
      saveInFlight.current = false
      setIsSaving(false)
    }
  }

  const backButton = (
    <Button
      component={Link}
      to="/admin/qualifications"
      disabled={isSaving}
      onClick={(event) => {
        if (saveInFlight.current) {
          event.preventDefault()
        }
      }}
      sx={{ alignSelf: 'flex-start', textTransform: 'none' }}
    >
      {t('adminQualifications.backToList', {
        defaultValue: '← Back to Qualifications',
      })}
    </Button>
  )

  if (isLoading) {
    return (
      <PageContainer>
        {backButton}
        <Typography role="status" variant="body2">
          {t('adminQualifications.loadingQualification', {
            defaultValue: 'Loading qualification…',
          })}
        </Typography>
      </PageContainer>
    )
  }

  if (hasError) {
    return (
      <PageContainer>
        {backButton}
        <Alert severity="error">
          {t('adminQualifications.loadQualificationError', {
            defaultValue: 'Could not load this qualification.',
          })}
        </Alert>
      </PageContainer>
    )
  }

  return (
    <PageContainer>
      {backButton}

      <Paper
        component="form"
        id="admin-qualification-form"
        noValidate
        onSubmit={(event) => {
          event.preventDefault()
          void handleSave()
        }}
        variant="outlined"
        sx={{ p: 3, bgcolor: qualificationFormColors.panel }}
      >
        <Stack spacing={3}>
          <div>
            <Typography component="h1" variant="h2">
              {t(
                isEditing
                  ? 'adminQualifications.editTitle'
                  : 'adminQualifications.addTitle',
                {
                  defaultValue: isEditing
                    ? 'Edit qualification'
                    : 'Add qualification',
                }
              )}
            </Typography>

            <Typography variant="body2" sx={{ mt: 0.5 }}>
              {t('adminQualifications.addDescription', {
                defaultValue: 'Define the name for this qualification.',
              })}
            </Typography>
          </div>

          <Stack
            spacing={0.5}
            sx={{
              width: '100%',
              maxWidth: 480,
              boxSizing: 'border-box',
              p: 3,
              bgcolor: qualificationFormColors.fieldGroup,
              border: `1px solid ${qualificationFormColors.outline}`,
              borderRadius: 1,
            }}
          >
            <Typography
              component="label"
              htmlFor="qualification-name"
              variant="body2"
            >
              {t('adminQualifications.name', { defaultValue: 'Name' })}
              <span
                aria-hidden="true"
                style={{ color: qualificationFormColors.requiredMark }}
              >
                {' *'}
              </span>
            </Typography>

            <TextField
              id="qualification-name"
              required
              size="small"
              value={name}
              disabled={isSaving}
              slotProps={{
                htmlInput: {
                  maxLength: 255,
                },
              }}
              onChange={(event) => {
                setName(event.target.value)
                setSaveError(null)
              }}
              sx={{
                maxWidth: 400,
                bgcolor: qualificationFormColors.input,
              }}
            />
          </Stack>
        </Stack>
      </Paper>

      <Box
        component="fieldset"
        disabled={isSaving}
        sx={{ m: 0, p: 0, border: 0, minWidth: 0 }}
      >
        <RequiredCompetencyPicker
          value={selectedCompetencies}
          onChange={(competencies) => {
            if (!saveInFlight.current) {
              setSelectedCompetencies(competencies)
              setSaveError(null)
            }
          }}
        />
      </Box>

      {saveError !== null && (
        <Alert severity="error">
          {getApiErrorMessage(
            saveError,
            t('adminQualifications.saveError', {
              defaultValue:
                'Could not save the qualification. Please try again.',
            }),
            {
              400: t('adminQualifications.invalidQualification', {
                defaultValue:
                  'Check the qualification name and select at least one competency.',
              }),
              404: t('adminQualifications.saveNotFound', {
                defaultValue:
                  'The qualification or a selected competency no longer exists. Reload the page and try again.',
              }),
              409: t('adminQualifications.duplicateName', {
                defaultValue: 'A qualification with this name already exists.',
              }),
            }
          )}
        </Alert>
      )}

      <Stack
        direction="row"
        spacing={2}
        useFlexGap
        sx={{
          justifyContent: 'flex-end',
          flexWrap: 'wrap',
          p: 2,
          '& .MuiButton-root': {
            textTransform: 'none',
            fontWeight: 700,
          },
        }}
      >
        <Button
          component={Link}
          to="/admin/qualifications"
          variant="outlined"
          disabled={isSaving}
          onClick={(event) => {
            if (saveInFlight.current) {
              event.preventDefault()
            }
          }}
        >
          {t('adminQualifications.cancel', { defaultValue: 'Cancel' })}
        </Button>

        {/* Associate the footer button with the form without moving its layout. */}
        <Button
          type="submit"
          form="admin-qualification-form"
          variant="contained"
          disabled={!canSave}
        >
          {isSaving
            ? t('adminQualifications.saving', {
                defaultValue: 'Saving…',
              })
            : t(
                isEditing
                  ? 'adminQualifications.saveChanges'
                  : 'adminQualifications.addTitle',
                {
                  defaultValue: isEditing
                    ? 'Save changes'
                    : 'Add qualification',
                }
              )}
        </Button>
      </Stack>
    </PageContainer>
  )
}
