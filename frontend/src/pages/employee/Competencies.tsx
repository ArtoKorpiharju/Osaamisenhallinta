import { useOutletContext } from 'react-router'

import PageContainer from '../../components/PageContainer'
import EmployeeCompetenciesView from '../../components/EmployeeViews/EmployeeCompetenciesView'

export default function EmployeeCompetencies() {
  const { userId } = useOutletContext<{ userId: number | undefined }>()

  return (
    <PageContainer>
      <EmployeeCompetenciesView userId={userId} />
    </PageContainer>
  )
}
