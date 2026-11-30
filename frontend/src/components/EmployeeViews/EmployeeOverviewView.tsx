import { Alert, Box } from '@mui/material'
import { useEffect, useState } from 'react'
import { useTranslation } from 'react-i18next'

import ActionRequired from '../EmployeeOverview/ActionRequired'
import MyQualifications from '../EmployeeOverview/MyQualifications'
import SummaryCards from '../EmployeeOverview/SummaryCards'
import {
  type EmployeeOverview,
  type ActionRequiredItem,
  type OverviewSummary,
  type EmployeeCompetency,
} from '../../types/overview'
import { fetchEmployeeOverview } from '../../services/employee/employeeOverview'
import { getApiErrorMessage } from '../../services/api'

interface EmployeeOverviewViewProps {
  userId: number | undefined
  onOpenQualifications: (qualificationId?: number) => void
  onOpenCompetencies: () => void
  showFavorites?: boolean
}

// Get summary-card counts from the employee's competencies.
// Missing renewals count only missing, expired or expiring competencies without a plan.
// Planned renewals count any competency that has a plan.
function calculateSummary(competencies: EmployeeCompetency[]): OverviewSummary {
  return competencies.reduce(
    (counts, competency) => {
      if (competency.status === 'expired' || competency.status === 'missing') {
        counts.outdated++
      }

      if (competency.status === 'expiringSoon') {
        counts.expiring++
      }

      if (
        (competency.status === 'missing' ||
          competency.status === 'expired' ||
          competency.status === 'expiringSoon') &&
        competency.renewalPlan === null
      ) {
        counts.missingRenewals++
      }

      if (competency.renewalPlan !== null) {
        counts.plannedRenewals++
      }
      return counts
    },
    { outdated: 0, expiring: 0, missingRenewals: 0, plannedRenewals: 0 }
  )
}

// Create action cards for missing, expired or expiring soon competencies.
// Show renewal actions when renewal is not planned.
function createActionItems(
  competencies: EmployeeCompetency[]
): ActionRequiredItem[] {
  return competencies.flatMap((competency) => {
    const isMissing = competency.status === 'missing'
    const isInvalid = competency.status === 'expired'
    const isExpiringSoon = competency.status === 'expiringSoon'

    // These statuses don't need attention.
    if (
      competency.renewalPlan ||
      (!isMissing && !isInvalid && !isExpiringSoon) ||
      (competency.expirationDate === null && !isMissing)
    ) {
      return []
    }

    const item: ActionRequiredItem = {
      id: String(competency.employeeCompetencyId),
      title: competency.name,
      ...(competency.expirationDate !== null && {
        dueDate: competency.expirationDate,
      }),
      status:
        isMissing || isInvalid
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
  onOpenCompetencies,
  showFavorites = true,
}: EmployeeOverviewViewProps) {
  const { t } = useTranslation()

  const [employeeOverview, setEmployeeOverview] = useState<EmployeeOverview>()
  const [error, setError] = useState<string | null>(null)
  const [loading, setLoading] = useState(true)

  const qualifications = (employeeOverview?.qualifications ?? []).filter(
    (qualification) => showFavorites || qualification.isCritical
  )
  const competencies = qualifications.flatMap(
    (qualification) => qualification.requiredCompetencies
  )

  const summary = calculateSummary(competencies)
  const actionItems = createActionItems(competencies)

  useEffect(() => {
    if (userId === undefined) return

    // Ignore a late response if the employee changed while fetching
    let ignore = false

    fetchEmployeeOverview(userId)
      .then((data) => {
        if (!ignore) setEmployeeOverview(data)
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
  }, [userId])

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
        onViewDetails={() => {
          onOpenCompetencies()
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
          qualifications={qualifications}
          showFavorites={showFavorites}
          onViewAll={() => {
            onOpenQualifications()
          }}
          onQualificationClick={(qualification) => {
            onOpenQualifications(qualification.qualificationId)
          }}
        />
        <ActionRequired
          items={actionItems}
          onAction={(_item, actionId) => {
            switch (actionId) {
              case 'add-competency-information':
              case 'plan-renewal':
                onOpenCompetencies()
                break
            }
          }}
        />
      </Box>
    </>
  )
}
