import { useOutletContext, useParams } from 'react-router'
import { useTranslation } from 'react-i18next'

import PageTitle from '../../components/PageTitle'
import PageContainer from '../../components/PageContainer'
import EmployeeQualificationsView from '../../components/EmployeeViews/EmployeeQualificationsView'

export default function Qualifications() {
  const { t } = useTranslation()
  const { userId } = useOutletContext<{ userId: number | undefined }>()
  const { id } = useParams()
  const parsedId = Number(id)
  const highlightedId =
    id !== undefined && Number.isInteger(parsedId) ? parsedId : undefined

  return (
    <PageContainer>
      <PageTitle>{t('qualifications.title')}</PageTitle>

      <EmployeeQualificationsView
        userId={userId}
        highlightedId={highlightedId}
      />
    </PageContainer>
  )
}
