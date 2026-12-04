import { Alert, Box } from '@mui/material'
import { useOutletContext } from 'react-router'
import { useEffect, useState } from 'react'
import { useTranslation } from 'react-i18next'
import PageTitle from '../../components/PageTitle'
import PageContainer from '../../components/PageContainer'

import GenericStatCard from '../../components/GenericStatCard'
import InvalidAndExpiringCompetenciesTable, {
  type ExpirationItem,
} from '../../components/SupervisorOverview/InvalidAndExpiringCompetenciesTable'
import EmployeeDialog from '../../components/MyUnit/EmployeeDialog'
import {
  type ExpiringCompetency,
  type OverviewSummary,
  type SummaryFilter,
  type UnitPerson,
} from '../../types/overview'
import { fetchExpiringCompetencies } from '../../services/supervisor/supervisorOverview'
import { getApiErrorMessage } from '../../services/api'
import { formatDate } from '../../utils/formatDate'

// Make sure the expiring qualifications are unique,
// not many instances from different qualifications
function uniqueEmployeeCompetencies(
  competencies: ExpiringCompetency[]
): ExpiringCompetency[] {
  const unique = new Map<string, ExpiringCompetency>()

  for (const competency of competencies) {
    const key = `${String(competency.employeeId)}-${String(competency.competencyId)}`
    if (!unique.has(key)) {
      unique.set(key, competency)
    }
  }

  return [...unique.values()]
}

// The competencies each summary card counts. View details uses the same
// rules to filter the table.
const summaryFilters: Record<
  SummaryFilter,
  (competency: ExpiringCompetency) => boolean
> = {
  invalid: (competency) =>
    competency.status === 'expired' || competency.status === 'missing',
  expiringSoon: (competency) => competency.status === 'expiringSoon',
  requireAction: (competency) =>
    (competency.status === 'missing' ||
      competency.status === 'expired' ||
      competency.status === 'expiringSoon') &&
    competency.renewalDate === null,
  plannedRenewals: (competency) => competency.renewalDate !== null,
}

// Get summary-card counts from the unit's expiring competencies
function calculateSummary(competencies: ExpiringCompetency[]): OverviewSummary {
  const count = (filter: SummaryFilter) =>
    competencies.filter(summaryFilters[filter]).length

  return {
    outdated: count('invalid'),
    expiring: count('expiringSoon'),
    missingRenewals: count('requireAction'),
    plannedRenewals: count('plannedRenewals'),
  }
}

// Competencies shown in the table when no card is selected
function needsAttention(competency: ExpiringCompetency): boolean {
  const isInvalid = competency.status === 'expired'
  const isExpiringSoon = competency.status === 'expiringSoon'
  const isMissing = competency.status === 'missing'

  return (
    (isInvalid || isExpiringSoon || isMissing) &&
    (competency.expirationDate !== null || isMissing)
  )
}

// Days from today to the given ISO date. Past dates return 0.
function daysUntil(isoDate: string): number {
  const now = new Date()
  const today = Date.UTC(now.getFullYear(), now.getMonth(), now.getDate())

  return Math.max(
    0,
    Math.round((new Date(isoDate).getTime() - today) / (24 * 60 * 60 * 1000))
  )
}

// Create table rows for expiring competencies.
// With a card selected, show the competencies that the card counts.
function createExpirationItems(
  competencies: ExpiringCompetency[],
  filter: SummaryFilter | null
): ExpirationItem[] {
  return (
    competencies
      .filter(filter === null ? needsAttention : summaryFilters[filter])
      // Show missing competencies first, then sort by expiration date, then by employee name
      .sort((a, b) => {
        if (a.expirationDate === null) {
          if (b.expirationDate !== null) return -1
        } else if (b.expirationDate === null) {
          return 1
        } else {
          const dateOrder = a.expirationDate.localeCompare(b.expirationDate)
          if (dateOrder !== 0) return dateOrder
        }

        return (
          a.employeeLastName.localeCompare(b.employeeLastName) ||
          a.employeeFirstName.localeCompare(b.employeeFirstName)
        )
      })
      .map((competency, index) => ({
        id: index,
        employeeId: competency.employeeId,
        competencyId: competency.competencyId,
        employee: `${competency.employeeFirstName} ${competency.employeeLastName}`,
        competency: competency.competencyName,
        expires:
          competency.expirationDate === null
            ? null
            : formatDate(competency.expirationDate),
        urgencyDays:
          competency.expirationDate === null
            ? 0
            : daysUntil(competency.expirationDate),
        renewalPlan:
          competency.renewalDate === null
            ? null
            : formatDate(competency.renewalDate),
        status: competency.status,
      }))
  )
}

export default function SupervisorOverview() {
  const { t } = useTranslation()

  const { unitId } = useOutletContext<{ unitId: number | undefined }>()

  const [expiringCompetencies, setExpiringCompetencies] = useState<
    ExpiringCompetency[]
  >([])
  const [error, setError] = useState<string | null>(null)
  const [loading, setLoading] = useState(true)

  const [dialogEmployee, setDialogEmployee] = useState<UnitPerson | null>(null)
  const [dialogCompetencyId, setDialogCompetencyId] = useState<number>()
  const [dialogOpen, setDialogOpen] = useState(false)
  const [reloadCount, setReloadCount] = useState(0)
  const [summaryFilter, setSummaryFilter] = useState<SummaryFilter | null>(null)

  const competencies = uniqueEmployeeCompetencies(expiringCompetencies)
  const summary = calculateSummary(competencies)
  const expirationItems = createExpirationItems(competencies, summaryFilter)

  // Clicking the selected card again shows all rows.
  const detailsProps = (filter: SummaryFilter) => ({
    selected: summaryFilter === filter,
    onViewDetails: () => {
      setSummaryFilter((current) => (current === filter ? null : filter))
    },
  })

  // Fetch the expiring competencies data. Reloads after the employee
  // dialog closes, since renewal plans may have changed in it.
  useEffect(() => {
    if (unitId === undefined) return
    fetchExpiringCompetencies(unitId)
      .then(setExpiringCompetencies)
      .catch((err: unknown) => {
        setError(
          getApiErrorMessage(err, 'Could not load supervisor overview data', {
            400: 'Bad request for supervisor overview data',
            404: 'Supervised unit could not be found',
          })
        )
      })
      .finally(() => {
        setLoading(false)
      })
  }, [unitId, reloadCount])

  // Open the clicked competency's details in the employee's dialog
  const openCompetency = (item: ExpirationItem) => {
    const found = competencies.find(
      (competency) => competency.employeeId === item.employeeId
    )
    if (!found) return

    setDialogEmployee({
      id: found.employeeId,
      firstName: found.employeeFirstName,
      lastName: found.employeeLastName,
    })
    setDialogCompetencyId(item.competencyId)
    setDialogOpen(true)
  }

  // Page container
  return (
    <PageContainer>
      <PageTitle>{t('supervisorOverview.title')}</PageTitle>

      {error && <Alert severity="error">{error}</Alert>}
      {loading && unitId !== undefined && (
        <Alert severity="info">{t('supervisorOverview.loading')}</Alert>
      )}

      <Box
        sx={{
          display: 'grid',
          gridTemplateColumns: {
            xs: '1fr',
            sm: 'repeat(2, minmax(0, 1fr))',
            lg: 'repeat(4, minmax(0, 1fr))',
          },
          gap: 2,
        }}
      >
        <GenericStatCard
          title={t('supervisorOverview.summary.invalid.title')}
          value={summary.outdated}
          description={t('supervisorOverview.summary.invalid.description')}
          highlight={
            summary.outdated > 0
              ? t('supervisorOverview.summary.invalid.highlight')
              : undefined
          }
          tone="danger"
          {...detailsProps('invalid')}
        />

        <GenericStatCard
          title={t('supervisorOverview.summary.expiringSoon.title')}
          value={summary.expiring}
          description={t('supervisorOverview.summary.expiringSoon.description')}
          tone="warning"
          {...detailsProps('expiringSoon')}
        />

        <GenericStatCard
          title={t('supervisorOverview.summary.requireAction.title')}
          value={summary.missingRenewals}
          description={t(
            'supervisorOverview.summary.requireAction.description'
          )}
          tone="renewal"
          {...detailsProps('requireAction')}
        />

        <GenericStatCard
          title={t('supervisorOverview.summary.plannedRenewals.title')}
          value={summary.plannedRenewals}
          description={t(
            'supervisorOverview.summary.plannedRenewals.description'
          )}
          tone="success"
          {...detailsProps('plannedRenewals')}
        />
      </Box>

      <InvalidAndExpiringCompetenciesTable
        items={expirationItems}
        onItemClick={openCompetency}
        filterLabel={
          summaryFilter === null
            ? undefined
            : t(`supervisorOverview.summary.${summaryFilter}.title`)
        }
        onClearFilter={() => {
          setSummaryFilter(null)
        }}
      />

      <EmployeeDialog
        employee={dialogEmployee}
        competencyId={dialogCompetencyId}
        open={dialogOpen}
        onClose={() => {
          setDialogOpen(false)
          setReloadCount((count) => count + 1)
        }}
      />
    </PageContainer>
  )
}
