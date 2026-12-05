import { useEffect, useState } from 'react'
import { Alert, Box, Snackbar } from '@mui/material'
import { useTranslation } from 'react-i18next'

import ActionRequired from '../EmployeeOverview/ActionRequired'
import MyQualifications from '../EmployeeOverview/MyQualifications'
import SummaryCards from '../EmployeeOverview/SummaryCards'
import CompetenceDetailDialog from '../Qualifications/CompetenceDetailDialog'
import {
  type EmployeeOverview,
  type ActionRequiredItem,
  type OverviewSummary,
  type EmployeeCompetency,
  type SummaryFilter,
} from '../../types/overview'
import { fetchEmployeeOverview } from '../../services/employee/employeeOverview'
import {
  assignCompetency,
  deleteRenewalPlan,
  saveRenewalPlan,
  updateCompetencyIssueDate,
  type RenewalPlanRequest,
} from '../../services/employee/employeeCompetencies'
import { getApiErrorMessage } from '../../services/api'

interface EmployeeOverviewViewProps {
  userId: number | undefined
  onOpenQualifications: (qualificationId?: number) => void
  showFavorites?: boolean
}

// Get summary-card counts from the employee's competencies.
// Also used for filtering the qualifications table to show where the numbers came from.
const summaryFilters: Record<
  SummaryFilter,
  (competency: EmployeeCompetency) => boolean
> = {
  invalid: (competency) =>
    competency.status === 'expired' || competency.status === 'missing',
  expiringSoon: (competency) => competency.status === 'expiringSoon',
  requireAction: (competency) =>
    (competency.status === 'missing' ||
      competency.status === 'expired' ||
      competency.status === 'expiringSoon') &&
    competency.renewalPlan === null,
  plannedRenewals: (competency) => competency.renewalPlan !== null,
}

// Get summary-card counts from the employee's competencies.
function calculateSummary(competencies: EmployeeCompetency[]): OverviewSummary {
  const count = (filter: SummaryFilter) =>
    competencies.filter(summaryFilters[filter]).length

  return {
    outdated: count('invalid'),
    expiring: count('expiringSoon'),
    missingRenewals: count('requireAction'),
    plannedRenewals: count('plannedRenewals'),
  }
}

// Create action cards for missing, expired or expiring soon competencies.
// Show renewal actions when renewal is not planned.
// The item id is the competencyId (a missing competency has no
// employeeCompetencyId), and the same competency is listed only once even if
// it belongs to several qualifications.
function createActionItems(
  competencies: EmployeeCompetency[]
): ActionRequiredItem[] {
  const seen = new Set<number>()

  return competencies.flatMap((competency) => {
    const isMissing = competency.status === 'missing'
    const isInvalid = competency.status === 'expired'
    const isExpiringSoon = competency.status === 'expiringSoon'

    // These statuses don't need attention.
    if (
      competency.renewalPlan ||
      (!isMissing && !isInvalid && !isExpiringSoon) ||
      (competency.expirationDate === null && !isMissing) ||
      seen.has(competency.competencyId)
    ) {
      return []
    }
    seen.add(competency.competencyId)

    const item: ActionRequiredItem = {
      id: String(competency.competencyId),
      title: competency.name,
      ...(competency.expirationDate !== null && {
        dueDate: competency.expirationDate,
      }),
      status: isMissing
        ? { label: 'Missing', tone: 'danger' }
        : isInvalid
          ? { label: 'Invalid', tone: 'danger' }
          : { label: 'Expiring soon', tone: 'warning' },
      actions: [
        competency.status === 'missing'
          ? {
              id: 'add-competency-information',
              label: 'Add competency information',
            }
          : { id: 'plan-renewal', label: 'Plan renewal' },
      ],
      note: { text: 'No renewal planned', tone: 'danger' },
    }

    return [item]
  })
}

// Employee overview used in employee and supervisor views
export default function EmployeeOverviewView({
  userId,
  onOpenQualifications,
  showFavorites = true,
}: EmployeeOverviewViewProps) {
  const { t } = useTranslation()

  const [employeeOverview, setEmployeeOverview] = useState<EmployeeOverview>()
  const [error, setError] = useState<string | null>(null)
  const [actionError, setActionError] = useState<string | null>(null)
  const [loading, setLoading] = useState(true)
  const [reloadCount, setReloadCount] = useState(0)

  // Only the id is stored, so the dialog shows fresh data after a reload.
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const [summaryFilter, setSummaryFilter] = useState<SummaryFilter | null>(null)

  const qualifications = (employeeOverview?.qualifications ?? []).filter(
    (qualification) => showFavorites || qualification.isCritical
  )
  const competencies = qualifications.flatMap(
    (qualification) => qualification.requiredCompetencies
  )

  const summary = calculateSummary(competencies)
  const actionItems = createActionItems(competencies)

  // With a card selected, show the qualifications that have a counted competency.
  const filteredQualifications =
    summaryFilter === null
      ? qualifications
      : qualifications.filter((qualification) =>
          qualification.requiredCompetencies.some(summaryFilters[summaryFilter])
        )

  const selectedCompetence =
    selectedId === null
      ? null
      : (competencies.find((c) => c.competencyId === selectedId) ?? null)
  // Shown in the dialog breadcrumb.
  const selectedQualificationName = qualifications.find((q) =>
    q.requiredCompetencies.some((c) => c.competencyId === selectedId)
  )?.name

  useEffect(() => {
    if (userId === undefined) return

    // Ignore a late response if the employee changed while fetching
    let ignore = false

    fetchEmployeeOverview(userId)
      .then((data) => {
        if (ignore) return
        setEmployeeOverview(data)
        setError(null)
      })
      .catch((err: unknown) => {
        if (ignore) return
        setError(
          getApiErrorMessage(err, 'Could not load employee overview data', {
            400: 'Bad request for employee overview data',
            404: 'Employee overview data could not be found',
          })
        )
      })
      .finally(() => {
        if (!ignore) setLoading(false)
      })

    return () => {
      ignore = true
    }
  }, [userId, reloadCount])

  // Save the renewal plan, or delete it when `plan` is null.
  const handleSaveRenewalPlan = async (
    competence: EmployeeCompetency,
    plan: RenewalPlanRequest | null
  ) => {
    const id = competence.employeeCompetencyId
    if (userId === undefined || id === null) return

    try {
      if (plan === null) {
        await deleteRenewalPlan(userId, id)
      } else {
        await saveRenewalPlan(userId, id, plan)
      }
      setActionError(null)
      setReloadCount((count) => count + 1)
    } catch (err: unknown) {
      setActionError(
        getApiErrorMessage(err, t('competencies.errors.saveRenewalPlan'), {
          400: t('competencies.errors.invalidRenewalPlan'),
          404: t('competencies.errors.removeNotFound'),
        })
      )
    }
  }

  // A missing competency is assigned to the employee, an existing one gets
  // a new issue date.
  const handleConfirmRenewal = async (
    competence: EmployeeCompetency,
    issueDate: string
  ) => {
    if (userId === undefined) return

    try {
      if (competence.employeeCompetencyId === null) {
        await assignCompetency(userId, competence.competencyId, issueDate)
      } else {
        await updateCompetencyIssueDate(
          userId,
          competence.employeeCompetencyId,
          issueDate
        )
      }
      setActionError(null)
      setReloadCount((count) => count + 1)
    } catch (err: unknown) {
      setActionError(
        getApiErrorMessage(err, t('competencies.errors.renew'), {
          400: t('competencies.errors.invalidIssueDate'),
          404: t('competencies.errors.removeNotFound'),
          409: t('competencies.errors.addConflict'),
        })
      )
    }
  }

  return (
    <>
      {/** Display an error alert if there was an error fetching employee overview. */}
      {error && <Alert severity="error">{error}</Alert>}

      {/** Display an info alert while employee overview is being fetched. */}
      {loading && userId !== undefined && (
        <Alert severity="info">{t('employeeOverview.loading')}</Alert>
      )}

      <SummaryCards
        summary={summary}
        selected={summaryFilter}
        onViewDetails={(filter) => {
          setSummaryFilter((current) => (current === filter ? null : filter))
        }}
      />

      <Box
        sx={{
          display: 'grid',
          gridTemplateColumns: {
            xs: '1fr',
            md: 'minmax(0, 2fr) minmax(0, 1fr)',
          },
          gap: 2,
          alignItems: 'start',
        }}
      >
        <MyQualifications
          qualifications={filteredQualifications}
          showFavorites={showFavorites}
          filterLabel={
            summaryFilter === null
              ? undefined
              : t(`employeeOverview.summary.${summaryFilter}.title`)
          }
          onClearFilter={() => {
            setSummaryFilter(null)
          }}
          onViewAll={() => {
            onOpenQualifications()
          }}
          onQualificationClick={(qualification) => {
            onOpenQualifications(qualification.qualificationId)
          }}
        />
        <ActionRequired
          items={actionItems}
          // Both actions ("Plan renewal" and "Add competency information")
          // open the same competence dialog as the competencies page.
          onAction={(item) => {
            setSelectedId(Number(item.id))
          }}
        />
      </Box>

      <CompetenceDetailDialog
        competence={selectedCompetence}
        qualificationName={selectedQualificationName}
        onClose={() => {
          setSelectedId(null)
        }}
        onSaveRenewalPlan={(competence, plan) => {
          void handleSaveRenewalPlan(competence, plan)
        }}
        onConfirmRenewal={(competence, issueDate) => {
          void handleConfirmRenewal(competence, issueDate)
        }}
      />

      <Snackbar
        open={actionError !== null}
        autoHideDuration={6000}
        onClose={() => {
          setActionError(null)
        }}
      >
        <Alert
          severity="error"
          onClose={() => {
            setActionError(null)
          }}
        >
          {actionError}
        </Alert>
      </Snackbar>
    </>
  )
}
