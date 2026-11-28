import { useNavigate, useOutletContext } from 'react-router'
import { useTranslation } from 'react-i18next'
import PageTitle from '../../components/PageTitle'
import PageContainer from '../../components/PageContainer'
import EmployeeOverviewView from '../../components/EmployeeViews/EmployeeOverviewView'

const paths = {
  qualifications: '/employee/Qualifications',
  competencies: '/employee/Competencies',
}

export default function EmployeeOverview() {
  const { t } = useTranslation()
  const navigate = useNavigate()

  const { userId } = useOutletContext<{ userId: number | undefined }>()

  return (
    <PageContainer>
      <PageTitle>{t('employeeOverview.title')}</PageTitle>

      <EmployeeOverviewView
        userId={userId}
        onOpenQualifications={(qualificationId) => {
          void navigate(
            qualificationId === undefined
              ? paths.qualifications
              : `${paths.qualifications}/${String(qualificationId)}`
          )
        }}
        onOpenCompetencies={() => {
          void navigate(paths.competencies)
        }}
      />
    </PageContainer>
  )
}
