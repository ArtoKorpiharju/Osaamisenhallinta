import { useEffect, useState } from 'react'
import Card from '../../components/Card'
import QuickActions from '../../components/QuickActions'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Typography from '@mui/material/Typography'
import type { SvgIconComponent } from '@mui/icons-material'
import PageTitle from '../../components/PageTitle'
import { useTranslation } from 'react-i18next'
import PageContainer from '../../components/PageContainer'
import { getApiErrorMessage } from '../../services/api'
import { fetchAdminCompetencies } from '../../services/admin/adminCompetencies'
import { fetchAdminQualifications } from '../../services/admin/adminQualifications'
import { type AdminCompetency } from '../../services/admin/admin'
import { type CompetencyType } from '../../types/overview'

import AttachFileIcon from '@mui/icons-material/AttachFile'
import DirectionsWalkIcon from '@mui/icons-material/DirectionsWalk'
import Diversity1Icon from '@mui/icons-material/Diversity1'
import FolderOpenIcon from '@mui/icons-material/FolderOpen'
import SensorOccupiedIcon from '@mui/icons-material/SensorOccupied'

interface AdminOverviewCounts {
  certificates: number
  skills: number
  trainings: number
  licenses: number
  qualifications: number
}

function countByType(
  competencies: AdminCompetency[],
  type: CompetencyType
): number {
  return competencies.filter((competency) => competency.type === type).length
}

export default function AdminOverview() {
  const { t } = useTranslation()

  const [counts, setCounts] = useState<AdminOverviewCounts | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    let ignore = false

    Promise.all([fetchAdminCompetencies(), fetchAdminQualifications()])
      .then(([competencies, qualifications]) => {
        if (ignore) return
        setCounts({
          certificates: countByType(competencies, 'certificate'),
          skills: countByType(competencies, 'skill'),
          trainings: countByType(competencies, 'training'),
          licenses: countByType(competencies, 'license'),
          qualifications: qualifications.length,
        })
        setError(null)
      })
      .catch((err: unknown) => {
        if (ignore) return
        setError(getApiErrorMessage(err, t('adminOverview.errors.load')))
      })

    return () => {
      ignore = true
    }
  }, [t])

  const cards: {
    key: keyof AdminOverviewCounts
    icon: SvgIconComponent
  }[] = [
    { key: 'certificates', icon: AttachFileIcon },
    { key: 'skills', icon: DirectionsWalkIcon },
    { key: 'trainings', icon: Diversity1Icon },
    { key: 'licenses', icon: FolderOpenIcon },
    { key: 'qualifications', icon: SensorOccupiedIcon },
  ]
  const cardComponents = cards.map(({ key, icon }) => (
    <Card
      key={key}
      item={t(`adminOverview.cards.${key}`)}
      icon={icon}
      value={counts?.[key] ?? null}
    />
  ))

  return (
    <PageContainer gap={2}>
      <Box>
        <PageTitle>{t('adminOverview.title')}</PageTitle>

        <Typography
          sx={{
            mt: 0.5,
            fontSize: 13,
            color: 'text.secondary',
          }}
        >
          {t('adminOverview.description')}
        </Typography>
      </Box>

      {error && <Alert severity="error">{error}</Alert>}

      <Box sx={{ display: 'flex', flexDirection: 'column', gap: 2 }}>
        <Box
          sx={{
            display: 'flex',
            flexWrap: 'wrap',
            gap: '25px',
          }}
        >
          {cardComponents}
        </Box>

        <Box>
          <QuickActions />
        </Box>
      </Box>
    </PageContainer>
  )
}
