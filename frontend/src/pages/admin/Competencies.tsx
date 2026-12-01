import { useEffect, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { useLocation, useNavigate } from 'react-router'
import {
  Alert,
  Box,
  Button,
  InputAdornment,
  TextField,
  Typography,
} from '@mui/material'
import SearchIcon from '@mui/icons-material/Search'
import AddIcon from '@mui/icons-material/Add'

import PageTitle from '../../components/PageTitle'
import PageContainer from '../../components/PageContainer'
import CompetenciesTable from '../../components/AdminCompetencies/CompetenciesTable'
import CompetencyFormPopUp from '../../components/AdminCompetencies/CompetencyFormPopUp'
import DeleteCompetencyPopUp from '../../components/AdminCompetencies/DeleteCompetencyPopUp'
import { tones } from '../../config/tones'
import { getApiErrorMessage } from '../../services/api'
import {
  createCompetency,
  deleteCompetency,
  fetchAdminCompetencies,
  updateAdminCompetency,
} from '../../services/admin/adminCompetencies'
import {
  type AdminCompetency,
  type AdminCompetencyInput,
} from '../../services/admin/admin'
import { isOpenAddFormState } from '../../utils/navigationState'

function AdminCompetencies() {
  const { t } = useTranslation()
  const location = useLocation()
  const navigate = useNavigate()
  // Admin overview quick action opens this page with new competency popup open
  const [competencyFormOpen, setCompetencyFormOpen] = useState(() =>
    isOpenAddFormState(location.state)
  )
  const [competencyToEdit, setCompetencyToEdit] =
    useState<AdminCompetency | null>(null)
  const [search, setSearch] = useState('')
  const [competencies, setCompetencies] = useState<AdminCompetency[]>([])
  const [error, setError] = useState<string | null>(null)
  const [deleteError, setDeleteError] = useState<string | null>(null)
  const [competencyToDelete, setCompetencyToDelete] =
    useState<AdminCompetency | null>(null)
  const [deleteDialogOpen, setDeleteDialogOpen] = useState(false)
  const [loading, setLoading] = useState(true)
  const [deleting, setDeleting] = useState(false)

  useEffect(() => {
    if (isOpenAddFormState(location.state)) {
      void navigate(location, { replace: true, state: null })
    }
  }, [location, navigate])

  useEffect(() => {
    fetchAdminCompetencies()
      .then(setCompetencies)
      .catch((err: unknown) => {
        setError(
          getApiErrorMessage(err, t('adminCompetencies.errors.load'), {
            400: t('adminCompetencies.errors.badRequest'),
            404: t('adminCompetencies.errors.notFound'),
          })
        )
      })
      .finally(() => {
        setLoading(false)
      })
  }, [t])

  const filteredCompetencies = competencies.filter((item) =>
    item.name.toLowerCase().includes(search.trim().toLowerCase())
  )

  const handleSaveCompetency = async (competency: AdminCompetencyInput) => {
    if (competencyToEdit === null) {
      const createdCompetency = await createCompetency(competency)
      setCompetencies((current) => [...current, createdCompetency])
      return
    }

    const updatedCompetency = await updateAdminCompetency(
      competencyToEdit.id,
      competency
    )
    setCompetencies((current) =>
      current.map((item) =>
        item.id === updatedCompetency.id ? updatedCompetency : item
      )
    )
  }

  const closeDeleteDialog = () => {
    if (deleting) return
    setDeleteError(null)
    setDeleteDialogOpen(false)
  }

  const handleDeleteCompetency = async () => {
    if (competencyToDelete === null) return

    const competency = competencyToDelete
    setDeleteError(null)
    setDeleting(true)

    try {
      await deleteCompetency(competency.id)
      setCompetencies((current) =>
        current.filter((item) => item.id !== competency.id)
      )
      setDeleteDialogOpen(false)
    } catch (deleteError: unknown) {
      setDeleteError(
        getApiErrorMessage(deleteError, t('adminCompetencies.errors.delete'), {
          400: t('adminCompetencies.errors.deleteBadRequest'),
          404: t('adminCompetencies.errors.deleteNotFound'),
          409: t('adminCompetencies.errors.inUse'),
        })
      )
    } finally {
      setDeleting(false)
    }
  }

  return (
    <PageContainer>
      <Box>
        <Box
          sx={{
            display: 'flex',
            alignItems: 'flex-start',
            justifyContent: 'space-between',
            gap: 2,
          }}
        >
          <Box>
            <PageTitle>{t('adminCompetencies.title')}</PageTitle>
            <Typography
              variant="body2"
              sx={{
                mt: 0.5,
                color: 'text.secondary',
              }}
            >
              {t('adminCompetencies.description')}
            </Typography>
          </Box>
          <Button
            variant="contained"
            startIcon={<AddIcon />}
            onClick={() => {
              setCompetencyToEdit(null)
              setCompetencyFormOpen(true)
            }}
            sx={{
              flexShrink: 1,
              mt: '30px',
              backgroundColor: tones.info.main,
            }}
          >
            {t('adminCompetencies.addButton')}
          </Button>
        </Box>
      </Box>

      <Box>
        <TextField
          placeholder={t('adminCompetencies.searchLabel')}
          size="small"
          value={search}
          onChange={(event) => {
            setSearch(event.target.value)
          }}
          slotProps={{
            input: {
              startAdornment: (
                <InputAdornment position="start">
                  <SearchIcon />
                </InputAdornment>
              ),
            },
            htmlInput: {
              'aria-label': t('adminCompetencies.searchLabel'),
            },
          }}
          sx={{ my: 2, width: { xs: '100%', sm: 400 } }}
        />

        {loading && (
          <Alert severity="info">{t('adminCompetencies.loading')}</Alert>
        )}
        {error && <Alert severity="error">{error}</Alert>}
        <Typography
          variant="body2"
          sx={{
            mt: 2,
            color: 'text.secondary',
          }}
        >
          {t('adminCompetencies.resultCount', {
            count: filteredCompetencies.length,
          })}
        </Typography>

        <CompetenciesTable
          items={error === null ? filteredCompetencies : []}
          deleting={deleting}
          onEdit={(competency) => {
            setCompetencyToEdit(competency)
            setCompetencyFormOpen(true)
          }}
          onDelete={(competency) => {
            setDeleteError(null)
            setCompetencyToDelete(competency)
            setDeleteDialogOpen(true)
          }}
        />
      </Box>
      <CompetencyFormPopUp
        open={competencyFormOpen}
        competency={competencyToEdit}
        onSubmit={handleSaveCompetency}
        onClose={() => {
          setCompetencyFormOpen(false)
        }}
        onExited={() => {
          setCompetencyToEdit(null)
        }}
      />
      <DeleteCompetencyPopUp
        open={deleteDialogOpen}
        competency={competencyToDelete}
        deleting={deleting}
        error={deleteError}
        onClose={closeDeleteDialog}
        onExited={() => {
          setCompetencyToDelete(null)
        }}
        onConfirm={() => {
          void handleDeleteCompetency()
        }}
      />
    </PageContainer>
  )
}

export default AdminCompetencies
