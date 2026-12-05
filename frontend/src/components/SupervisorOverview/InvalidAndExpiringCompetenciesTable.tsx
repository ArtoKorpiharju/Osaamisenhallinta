import { Box, Chip, Typography } from '@mui/material'
import { useTranslation } from 'react-i18next'

import DataTable, { type DataTableColumn } from '../DataTable'
import FilterChip from '../FilterChip'
import Panel from '../Panel'
import { tones, type Tone } from '../../config/tones'
import type { CompetencyStatus } from '../../types/overview'

export interface ExpirationItem {
  id: number
  employeeId: number
  competencyId: number
  employee: string
  competency: string
  expires: string | null
  urgencyDays: number
  renewalPlan: string | null
  status: CompetencyStatus
}

// Expiring soon is a warning, expired or missing is danger.
const getStatusTone = (status: CompetencyStatus): Tone => {
  switch (status) {
    case 'expiringSoon':
      return 'warning'
    case 'expired':
    case 'missing':
      return 'danger'
    case 'valid':
      return 'info'
  }
}

const getStatusStyles = (status: CompetencyStatus) => {
  const tone = tones[getStatusTone(status)]
  return {
    backgroundColor: tone.background,
    color: tone.text,
  }
}

interface InvalidAndExpiringCompetenciesTableProps {
  items: ExpirationItem[]
  onItemClick?: (item: ExpirationItem) => void
  filterLabel?: string
  onClearFilter?: () => void
}

function InvalidAndExpiringCompetenciesTable({
  items,
  onItemClick,
  filterLabel,
  onClearFilter,
}: InvalidAndExpiringCompetenciesTableProps) {
  const { t } = useTranslation()

  const columns: DataTableColumn<ExpirationItem>[] = [
    {
      id: 'employee',
      label: t('supervisorOverview.invalidAndExpiring.columns.employee'),
      minWidth: 180,
      render: (item) => (
        <Typography
          component="span"
          sx={{
            color: tones.info.main,
            fontWeight: 700,
          }}
        >
          {item.employee}
        </Typography>
      ),
    },
    {
      id: 'competency',
      label: t('supervisorOverview.invalidAndExpiring.columns.competency'),
      minWidth: 300,
      render: (item) => (
        <Typography component="span" sx={{ fontWeight: 600 }}>
          {item.competency}
        </Typography>
      ),
    },
    {
      id: 'expires',
      label: t('supervisorOverview.invalidAndExpiring.columns.expires'),
      minWidth: 140,
      render: (item) =>
        item.expires !== null ? (
          <Typography component="span" sx={{ fontWeight: 600 }}>
            {item.expires}
          </Typography>
        ) : (
          <Typography component="span" sx={{ fontWeight: 600 }}>
            {t('supervisorOverview.invalidAndExpiring.notCompleted')}
          </Typography>
        ),
    },
    {
      id: 'urgencyDays',
      label: t('supervisorOverview.invalidAndExpiring.columns.urgency'),
      minWidth: 110,
      render: (item) => (
        <Chip
          label={`${String(item.urgencyDays)}${t(
            'supervisorOverview.invalidAndExpiring.dayAbbreviation'
          )}`}
          size="small"
          sx={{
            ...getStatusStyles(item.status),
            fontWeight: 700,
          }}
        />
      ),
    },
    {
      id: 'renewalPlan',
      label: t('supervisorOverview.invalidAndExpiring.columns.renewalPlan'),
      minWidth: 140,
      render: (item) =>
        item.renewalPlan === null ? (
          <Chip
            label={t('supervisorOverview.invalidAndExpiring.notPlanned')}
            size="small"
            sx={getStatusStyles(item.status)}
          />
        ) : (
          <Typography component="span" sx={{ fontWeight: 600 }}>
            {item.renewalPlan}
          </Typography>
        ),
    },
  ]

  return (
    <Panel title={t('supervisorOverview.invalidAndExpiring.title')}>
      {filterLabel && onClearFilter && (
        <Box sx={{ mb: 1.5 }}>
          <FilterChip label={filterLabel} onClear={onClearFilter} />
        </Box>
      )}
      <DataTable
        columns={columns}
        rows={items}
        getRowId={(item) => item.id}
        onRowClick={onItemClick}
      />
    </Panel>
  )
}

export default InvalidAndExpiringCompetenciesTable
