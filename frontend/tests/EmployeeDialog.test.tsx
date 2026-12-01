// AI generated testing remember to on this at a later date

import { afterEach, describe, expect, it, vi } from 'vitest'
import { fireEvent, render, screen, within } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import EmployeeDialog from '../src/components/MyUnit/EmployeeDialog'

// The dialog renders the same views the employee sees, so these tests are
// slower than most and get a longer timeout.
const TIMEOUT = 20000

// Replace fetch with a mock that returns the response for each request,
// or 404 for unknown ones. Requests other than GET have the method in
// front of the URL, like 'PATCH /api/...'.
function mockFetch(responses: Record<string, unknown>) {
  const fetchMock = vi.fn((url: string, init?: RequestInit) => {
    const key = init?.method ? `${init.method} ${url}` : url
    const found = key in responses
    return Promise.resolve({
      ok: found,
      status: found ? 200 : 404,
      json: () => Promise.resolve(responses[key]),
    })
  })
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

// Fake required competency in the API response format
function fakeCompetency(
  competencyId: number,
  status: 'EXPIRING_SOON' | 'EXPIRED'
) {
  return {
    employeeCompetencyId: competencyId + 100,
    competencyId,
    competencyName: `Competency ${String(competencyId)}`,
    competencyType: 'TRAINING',
    issueDate: '2025-01-01',
    expirationDate: '2026-12-01',
    status,
    renewalPlan: null,
  }
}

// Fake qualification in the API response format
function fakeQualification(
  id: number,
  critical: boolean,
  favourite: boolean,
  requiredCompetencies: ReturnType<typeof fakeCompetency>[]
) {
  return {
    employeeQualificationId: id + 100,
    qualificationId: id,
    qualificationName: `Qualification ${String(id)}`,
    favourite,
    critical,
    validUntil: null,
    status: 'NOT_QUALIFIED',
    totalRequirementsCount: requiredCompetencies.length,
    metRequirementsCount: 0,
    requiredCompetencies,
  }
}

// Qualification 1 is critical and also the employee's favorite.
// Qualification 2 is only a favorite.
const qualifications = [
  fakeQualification(1, true, true, [fakeCompetency(4, 'EXPIRING_SOON')]),
  fakeQualification(2, false, true, [fakeCompetency(5, 'EXPIRED')]),
]

const fakeResponses = {
  '/api/employees/3/overview': {
    id: 3,
    firstName: 'Mika',
    lastName: 'Niemi',
    email: 'mika.niemi@example.com',
    role: 'EMPLOYEE',
    qualifications,
  },
  '/api/employees/3/qualifications': qualifications,
  '/api/employees/3/competencies': [],
  '/api/qualifications': [1, 2, 6].map((id) => ({
    qualificationId: id,
    qualificationName: `Qualification ${String(id)}`,
    requiredCompetencies: [],
  })),
}

function renderDialog(competencyId?: number) {
  return render(
    <MemoryRouter>
      <EmployeeDialog
        employee={{ id: 3, firstName: 'Mika', lastName: 'Niemi' }}
        competencyId={competencyId}
        open
        onClose={vi.fn()}
      />
    </MemoryRouter>
  )
}

afterEach(() => {
  vi.unstubAllGlobals()
})

describe('EmployeeDialog', () => {
  it(
    "loads the employee's own data on the overview tab",
    async () => {
      const fetchMock = mockFetch(fakeResponses)

      renderDialog()

      const dialog = within(screen.getByRole('dialog', { name: 'Mika Niemi' }))
      expect(await dialog.findByText('Qualification 1')).toBeInTheDocument()
      expect(fetchMock).toHaveBeenCalledWith('/api/employees/3/overview')

      // The supervisor sees only the critical qualifications, without the
      // employee's favorites. A critical favorite shows no star.
      expect(dialog.queryByText('Qualification 2')).not.toBeInTheDocument()
      expect(
        dialog.queryByTitle('Primary qualification')
      ).not.toBeInTheDocument()
      expect(dialog.getByText(/Employer requirement/)).toBeInTheDocument()
      expect(dialog.queryByText(/My favorite/)).not.toBeInTheDocument()

      // Only the competencies of critical qualifications need action.
      expect(dialog.getByText('Competency 4')).toBeInTheDocument()
      expect(dialog.queryByText('Competency 5')).not.toBeInTheDocument()
    },
    TIMEOUT
  )

  it(
    'lets the supervisor manage critical qualifications',
    async () => {
      const fetchMock = mockFetch({
        ...fakeResponses,
        'PATCH /api/employees/3/qualifications/102/critical': null,
      })

      renderDialog()

      const dialog = within(screen.getByRole('dialog', { name: 'Mika Niemi' }))
      fireEvent.click(dialog.getByRole('tab', { name: 'Qualifications' }))

      // A critical qualification can be removed by the supervisor.
      expect(
        await dialog.findByRole('button', { name: 'Remove Qualification 1' })
      ).toBeEnabled()

      // Opening a qualification shows the Critical checkbox, which saves
      // the change right away.
      const myTable = within(
        dialog.getByRole('table', { name: 'My qualifications' })
      )
      const row = myTable
        .getByRole('button', { name: 'Remove Qualification 2' })
        .closest('tr')
      expect(row).not.toHaveTextContent('Critical')

      fireEvent.click(myTable.getByText('Qualification 2'))
      const checkbox = dialog.getByRole('checkbox', {
        name: 'Critical: Qualification 2',
      })
      expect(checkbox).not.toBeChecked()

      fireEvent.click(checkbox)
      expect(checkbox).toBeChecked()
      expect(fetchMock).toHaveBeenCalledWith(
        '/api/employees/3/qualifications/102/critical',
        expect.objectContaining({
          method: 'PATCH',
          body: JSON.stringify({ isCritical: true }),
        })
      )
      expect(row).toHaveTextContent('Critical')

      // Favorites are neither shown nor changeable.
      expect(
        dialog.getByRole('button', { name: 'Remove Qualification 2' })
      ).toBeInTheDocument()
      expect(
        dialog.queryByRole('button', { name: /to Overview|from Overview/ })
      ).not.toBeInTheDocument()
      expect(dialog.queryByText(/Add to Overview/)).not.toBeInTheDocument()
    },
    TIMEOUT
  )
})
