import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import {
  cleanup,
  fireEvent,
  render,
  screen,
  within,
} from '@testing-library/react'
import { MemoryRouter, Route, Routes, useLocation } from 'react-router'
import AdminOverview from '../src/pages/admin/Overview'
import AdminCompetencies from '../src/pages/admin/Competencies'
import * as adminCompetenciesApi from '../src/services/admin/adminCompetencies'
import * as adminQualificationsApi from '../src/services/admin/adminQualifications'
import type { AdminCompetency } from '../src/services/admin/admin'
import type { AdminQualification } from '../src/services/admin/adminQualifications'
import type { CompetencyType } from '../src/types/overview'
import { isOpenAddFormState } from '../src/utils/navigationState'

// Shows where the page navigated to, and whether the router state still
// asks for the add form to open.
function CurrentLocation() {
  const location = useLocation()
  return (
    <>
      <div data-testid="current-path">{location.pathname}</div>
      <div data-testid="open-add-form">
        {String(isOpenAddFormState(location.state))}
      </div>
    </>
  )
}

function renderPage() {
  return render(
    <MemoryRouter initialEntries={['/admin/overview']}>
      <Routes>
        <Route path="/admin/overview" element={<AdminOverview />} />
        <Route
          path="/admin/competencies"
          element={
            <>
              <AdminCompetencies />
              <CurrentLocation />
            </>
          }
        />
        <Route path="*" element={<CurrentLocation />} />
      </Routes>
    </MemoryRouter>
  )
}

function competency(id: number, type: CompetencyType): AdminCompetency {
  return { id, name: `Competency ${String(id)}`, type, validityMonths: null }
}

function qualification(id: number): AdminQualification {
  return {
    qualificationId: id,
    qualificationName: `Qualification ${String(id)}`,
    requiredCompetencies: [],
  }
}

// Different count for each card, so each card's value is unambiguous.
// 'other' competencies are not shown on any card.
const competencies = [
  competency(1, 'certificate'),
  competency(2, 'skill'),
  competency(3, 'skill'),
  competency(4, 'training'),
  competency(5, 'training'),
  competency(6, 'training'),
  competency(7, 'other'),
]

const qualifications = [
  qualification(1),
  qualification(2),
  qualification(3),
  qualification(4),
  qualification(5),
]

beforeEach(() => {
  vi.restoreAllMocks()

  vi.spyOn(adminCompetenciesApi, 'fetchAdminCompetencies').mockResolvedValue(
    competencies
  )
  vi.spyOn(
    adminQualificationsApi,
    'fetchAdminQualifications'
  ).mockResolvedValue(qualifications)
})

afterEach(() => {
  cleanup()
  vi.restoreAllMocks()
})

describe('AdminOverview', () => {
  it('shows the admin center cards and quick actions', async () => {
    renderPage()

    expect(screen.getByText('Admin Center')).toBeInTheDocument()

    // Summary cards rendered with counts from the backend
    for (const [card, count] of [
      ['Total certificates', '1'],
      ['Total skills', '2'],
      ['Total trainings', '3'],
      ['Total licenses', '0'],
      ['Total qualifications', '5'],
    ]) {
      const cardElement = screen.getByRole('group', { name: card })
      expect(await within(cardElement).findByText(count)).toBeInTheDocument()
    }

    // Quick action buttons rendered
    expect(
      screen.getByRole('button', { name: 'Add competence' })
    ).toBeInTheDocument()
    expect(
      screen.getByRole('button', { name: 'Add qualification' })
    ).toBeInTheDocument()
  })

  it('shows an error and placeholder values when loading fails', async () => {
    vi.spyOn(
      adminQualificationsApi,
      'fetchAdminQualifications'
    ).mockRejectedValue(new Error('Network error'))

    renderPage()

    expect(
      await screen.findByText('Could not load admin overview data.')
    ).toBeInTheDocument()

    const cardElement = screen.getByRole('group', {
      name: 'Total certificates',
    })
    expect(within(cardElement).getByText('–')).toBeInTheDocument()
  })

  it('opens the add competency form from the "Add competence" quick action', async () => {
    renderPage()

    fireEvent.click(screen.getByRole('button', { name: 'Add competence' }))

    expect(screen.getByTestId('current-path')).toHaveTextContent(
      '/admin/competencies'
    )
    const dialog = await screen.findByRole('dialog')
    expect(within(dialog).getByRole('textbox', { name: /name/i })).toHaveValue(
      ''
    )

    // The request is cleared so a reload does not open the form again,
    // while the form stays open.
    expect(screen.getByTestId('open-add-form')).toHaveTextContent('false')
    expect(screen.getByRole('dialog')).toBeInTheDocument()
  })

  it('goes to the add qualification page from the "Add qualification" quick action', () => {
    renderPage()

    fireEvent.click(screen.getByRole('button', { name: 'Add qualification' }))

    expect(screen.getByTestId('current-path')).toHaveTextContent(
      '/admin/qualifications/new'
    )
  })
})
