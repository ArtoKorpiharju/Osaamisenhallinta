import { beforeEach, describe, expect, it, vi } from 'vitest'
import {
  fireEvent,
  render,
  screen,
  waitFor,
  within,
} from '@testing-library/react'
import EmployeeCompetenciesView from '../src/components/EmployeeViews/EmployeeCompetenciesView'
import ExploreCompetencies from '../src/components/Competencies/ExploreCompetencies'
import { fetchCompetencies } from '../src/services/competencies'
import {
  deleteEmployeeCompetency,
  fetchEmployeeCompetencies,
} from '../src/services/employee/employeeCompetencies'
import type { CatalogueCompetency } from '../src/types/competencies'
import type { EmployeeCompetency } from '../src/types/overview'

// Replace the backend calls with mock functions, so no real fetch happens.
// vi.mock is moved to the top of the file by Vitest automatically.
vi.mock('../src/services/competencies', () => ({
  fetchCompetencies: vi.fn(),
}))

vi.mock('../src/services/employee/employeeCompetencies', () => ({
  fetchEmployeeCompetencies: vi.fn(),
  deleteEmployeeCompetency: vi.fn(),
  assignCompetency: vi.fn(),
  deleteRenewalPlan: vi.fn(),
  saveRenewalPlan: vi.fn(),
  updateCompetencyIssueDate: vi.fn(),
}))

// Test data
const firstAid: EmployeeCompetency = {
  employeeCompetencyId: 1,
  competencyId: 10,
  name: 'First aid training',
  type: 'training',
  issueDate: '2025-01-10',
  expirationDate: '2028-01-10',
  status: 'valid',
  renewalPlan: null,
}

const forklift: EmployeeCompetency = {
  employeeCompetencyId: 2,
  competencyId: 11,
  name: 'Forklift licence',
  type: 'license',
  issueDate: '2022-03-01',
  expirationDate: '2026-03-01',
  status: 'expired',
  renewalPlan: null,
}

const catalogue: CatalogueCompetency[] = [
  { competencyId: 10, name: 'First aid training', type: 'training' },
  { competencyId: 20, name: 'Rope access', type: 'certificate' },
]

beforeEach(() => {
  vi.resetAllMocks()
  vi.mocked(fetchCompetencies).mockResolvedValue([])
  vi.mocked(fetchEmployeeCompetencies).mockResolvedValue([])
  vi.mocked(deleteEmployeeCompetency).mockResolvedValue(undefined)
})

describe('Competencies', () => {
  // Test the page loading.
  // Without a userId the page doesn't fetch the employee's data.
  it('shows the my competencies and explore sections', async () => {
    render(<EmployeeCompetenciesView userId={undefined} />)

    expect(
      screen.getByRole('heading', { name: 'My Competencies' })
    ).toBeInTheDocument()
    expect(
      screen.getByRole('heading', { name: 'Explore competencies' })
    ).toBeInTheDocument()

    // Empty tables
    expect(
      screen.getByText('You have no competencies yet.')
    ).toBeInTheDocument()
    expect(screen.getByText('No competencies found.')).toBeInTheDocument()

    // Wait for the mocked catalogue fetch to finish.
    await waitFor(() => {
      expect(fetchCompetencies).toHaveBeenCalled()
    })
  })

  // Test explore competencies component
  it('disables the Added button for a competency that is already added', () => {
    render(
      <ExploreCompetencies
        competencies={catalogue}
        addedIds={new Set([10])}
        onAdd={vi.fn()}
      />
    )

    // Already added competency cannot be added again
    const added = screen.getByRole('row', { name: /First aid training/ })
    expect(within(added).getByRole('button', { name: 'Added' })).toBeDisabled()

    // A competency that is not added can be added
    const notAdded = screen.getByRole('row', { name: /Rope access/ })
    expect(within(notAdded).getByRole('button', { name: 'Add' })).toBeEnabled()
  })

  // Test the whole remove flow: page + table + dialog + hook.
  // Only the backend calls are mocked.
  describe('removing a competency', () => {
    // The backend returns both competencies first and only one after delete.
    function renderWithTwoCompetencies() {
      vi.mocked(fetchEmployeeCompetencies)
        .mockResolvedValueOnce([firstAid, forklift])
        .mockResolvedValueOnce([forklift])

      render(<EmployeeCompetenciesView userId={1} />)
    }

    it('asks for confirmation before removing', async () => {
      renderWithTwoCompetencies()

      const row = await screen.findByRole('row', { name: /First aid training/ })
      fireEvent.click(
        within(row).getByRole('button', { name: 'Remove First aid training' })
      )

      // The dialog is always shown and nothing is deleted yet
      const dialog = await screen.findByRole('dialog')
      expect(within(dialog).getByText('Remove Competency?')).toBeInTheDocument()
      expect(
        within(dialog).getByText(
          'First aid training will be removed from My Competencies -list'
        )
      ).toBeInTheDocument()
      expect(deleteEmployeeCompetency).not.toHaveBeenCalled()
    })

    it('keeps the competency when the user cancels', async () => {
      renderWithTwoCompetencies()

      const row = await screen.findByRole('row', { name: /First aid training/ })
      fireEvent.click(
        within(row).getByRole('button', { name: 'Remove First aid training' })
      )

      const dialog = await screen.findByRole('dialog')
      fireEvent.click(within(dialog).getByRole('button', { name: 'Cancel' }))

      await waitFor(() => {
        expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
      })
      expect(deleteEmployeeCompetency).not.toHaveBeenCalled()
      expect(
        screen.getByRole('row', { name: /First aid training/ })
      ).toBeInTheDocument()
    })

    it('removes the competency from the list after confirming', async () => {
      renderWithTwoCompetencies()

      const row = await screen.findByRole('row', { name: /First aid training/ })
      fireEvent.click(
        within(row).getByRole('button', { name: 'Remove First aid training' })
      )

      const dialog = await screen.findByRole('dialog')
      fireEvent.click(within(dialog).getByRole('button', { name: 'Remove' }))

      // Deleted with the right ids (userId 1, employeeCompetencyId 1)
      await waitFor(() => {
        expect(deleteEmployeeCompetency).toHaveBeenCalledWith(1, 1)
      })

      // Wait until the dialog is fully closed. While a MUI dialog is open
      // (also during its closing animation) the rest of the page is
      // aria-hidden, and getByRole / queryByRole ignore hidden elements.
      await waitFor(() => {
        expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
      })

      // The list is reloaded and the removed row is gone, the other stays
      await waitFor(() => {
        expect(
          screen.queryByRole('row', { name: /First aid training/ })
        ).not.toBeInTheDocument()
      })
      expect(
        screen.getByRole('row', { name: /Forklift licence/ })
      ).toBeInTheDocument()
    })
  })
})
