import { Box } from '@mui/material'
import { useTranslation } from 'react-i18next'

import StatCard from '../GenericStatCard'
import { type OverviewSummary, type SummaryFilter } from '../../types/overview'

interface SummaryCardsProps {
  summary: OverviewSummary
  selected?: SummaryFilter | null
  onViewDetails?: (filter: SummaryFilter) => void
}

export default function SummaryCards({
  summary,
  selected = null,
  onViewDetails,
}: SummaryCardsProps) {
  const { t } = useTranslation()

  const detailsProps = (filter: SummaryFilter) => ({
    selected: selected === filter,
    onViewDetails: onViewDetails
      ? () => {
          onViewDetails(filter)
        }
      : undefined,
  })

  return (
    <Box
      sx={{
        display: 'grid',
        gridTemplateColumns: {
          xs: '1fr',
          sm: 'repeat(2, 1fr)',
          lg: 'repeat(4, 1fr)',
        },
        gap: 1,
      }}
    >
      <StatCard
        title={t('employeeOverview.summary.invalid.title')}
        value={summary.outdated}
        description={t('employeeOverview.summary.invalid.description')}
        highlight={t('employeeOverview.summary.invalid.highlight')}
        tone="danger"
        {...detailsProps('invalid')}
      />
      <StatCard
        title={t('employeeOverview.summary.expiringSoon.title')}
        value={summary.expiring}
        description={t('employeeOverview.summary.expiringSoon.description')}
        tone="warning"
        {...detailsProps('expiringSoon')}
      />
      <StatCard
        title={t('employeeOverview.summary.requireAction.title')}
        value={summary.missingRenewals}
        description={t('employeeOverview.summary.requireAction.description')}
        tone="renewal"
        {...detailsProps('requireAction')}
      />
      <StatCard
        title={t('employeeOverview.summary.plannedRenewals.title')}
        value={summary.plannedRenewals}
        description={t('employeeOverview.summary.plannedRenewals.description')}
        tone="success"
        {...detailsProps('plannedRenewals')}
      />
    </Box>
  )
}
