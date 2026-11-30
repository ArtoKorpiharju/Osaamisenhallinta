import { useState } from 'react'

import { Alert, Snackbar } from '@mui/material'
import { useTranslation } from 'react-i18next'

import CompetenceDetailDialog from '../Qualifications/CompetenceDetailDialog'
import ExploreQualifications from '../Qualifications/ExploreQualifications'
import MyQualificationsTable from '../Qualifications/QualificationsTable'
import RemoveQualificationDialog from '../Qualifications/RemoveQualificationDialog'
import useQualifications from '../../hooks/useQualifications'
import {
  type EmployeeCompetency,
  type EmployeeQualification,
} from '../../types/overview'

interface EmployeeQualificationsViewProps {
  userId: number | undefined
  highlightedId?: number
  canManageCritical?: boolean
  showFavorites?: boolean
}

// Only ids are stored. The dialog reads the competence from the loaded data,
// so it shows the new values right after a renewal change is saved.
interface SelectedCompetence {
  competencyId: number
  qualificationId: number
}

// The employee's qualifications for employee and supervisor view
export default function EmployeeQualificationsView({
  userId,
  highlightedId,
  canManageCritical = false,
  showFavorites = true,
}: EmployeeQualificationsViewProps) {
  const { t } = useTranslation()

  const {
    catalogue,
    myQualifications,
    addedIds,
    loading,
    error,
    actionError,
    clearActionError,
    addQualification,
    removeQualification,
    setQualificationCritical,
    toggleFavorite,
    saveRenewalPlan,
    renewCompetency,
  } = useQualifications(userId)

  const [pendingRemoval, setPendingRemoval] =
    useState<EmployeeQualification | null>(null)

  const [selected, setSelected] = useState<SelectedCompetence | null>(null)

  const selectedQualification = selected
    ? catalogue.find((q) => q.qualificationId === selected.qualificationId)
    : undefined
  const selectedCompetence =
    selectedQualification?.requiredCompetencies.find(
      (c) => c.competencyId === selected?.competencyId
    ) ?? null

  const handleConfirmRemove = () => {
    if (pendingRemoval) {
      void removeQualification(pendingRemoval.qualificationId, {
        allowCritical: canManageCritical,
      })
    }
    setPendingRemoval(null)
  }

  const openCompetence = (
    competence: EmployeeCompetency,
    qualification: { qualificationId: number }
  ) => {
    setSelected({
      competencyId: competence.competencyId,
      qualificationId: qualification.qualificationId,
    })
  }

  return (
    <>
      {error && <Alert severity="error">{error}</Alert>}

      {loading && userId !== undefined && (
        <Alert severity="info">{t('qualifications.loading')}</Alert>
      )}

      <MyQualificationsTable
        key={highlightedId}
        qualifications={myQualifications}
        expandedQualificationId={highlightedId}
        canRemoveCritical={canManageCritical}
        onCompetenceClick={openCompetence}
        onRemove={setPendingRemoval}
        onToggleCritical={
          canManageCritical
            ? (qualification, isCritical) => {
                void setQualificationCritical(
                  qualification.qualificationId,
                  isCritical
                )
              }
            : undefined
        }
        onToggleFavorite={
          showFavorites
            ? (qualification) => {
                void toggleFavorite(qualification.qualificationId)
              }
            : undefined
        }
      />

      <ExploreQualifications
        qualifications={catalogue}
        addedIds={addedIds}
        onAdd={(qualification) => {
          void addQualification(qualification)
        }}
        onCompetenceClick={openCompetence}
      />

      <RemoveQualificationDialog
        open={pendingRemoval !== null}
        isCritical={pendingRemoval?.isCritical ?? false}
        onConfirm={handleConfirmRemove}
        onCancel={() => {
          setPendingRemoval(null)
        }}
      />

      <CompetenceDetailDialog
        competence={selectedCompetence}
        qualificationName={selectedQualification?.name}
        onClose={() => {
          setSelected(null)
        }}
        onSaveRenewalPlan={(competence, plan) => {
          void saveRenewalPlan(competence, plan)
        }}
        onConfirmRenewal={(competence, issueDate) => {
          void renewCompetency(competence, issueDate)
        }}
      />

      <Snackbar
        open={actionError !== null}
        autoHideDuration={6000}
        onClose={clearActionError}
      >
        <Alert severity="error" onClose={clearActionError}>
          {actionError}
        </Alert>
      </Snackbar>
    </>
  )
}
