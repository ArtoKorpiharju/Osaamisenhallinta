import {
  cleanup,
  fireEvent,
  render,
  screen,
  waitFor,
  within,
} from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'

import AdminQualifications from '../src/pages/admin/Qualifications'
import {
  deleteAdminQualification,
  fetchAdminQualifications,
} from '../src/services/admin/adminQualifications'

vi.mock('../src/services/admin/adminQualifications', () => ({
  fetchAdminQualifications: vi.fn(),
  deleteAdminQualification: vi.fn(),
}))

beforeEach(() => {
  vi.resetAllMocks()

  vi.mocked(fetchAdminQualifications).mockResolvedValue([
    {
      qualificationId: 1,
      qualificationName: 'NDT Inspector',
      requiredCompetencies: [],
    },
    {
      qualificationId: 2,
      qualificationName: 'Safety Supervisor',
      requiredCompetencies: [],
    },
  ])

  vi.mocked(deleteAdminQualification).mockResolvedValue(undefined)
})

afterEach(cleanup)

function renderQualifications() {
  render(
    <MemoryRouter>
      <AdminQualifications />
    </MemoryRouter>
  )
}

async function openDeleteDialog() {
  fireEvent.click(
    await screen.findByRole('button', {
      name: 'Delete NDT Inspector',
    })
  )

  return screen.findByRole('dialog')
}

it('filters qualifications by name without changing the total count', async () => {
  renderQualifications()

  expect(await screen.findByText('NDT Inspector')).toBeInTheDocument()
  expect(screen.getByText('Safety Supervisor')).toBeInTheDocument()

  fireEvent.change(screen.getByRole('searchbox'), {
    target: { value: 'safety' },
  })

  expect(screen.queryByText('NDT Inspector')).not.toBeInTheDocument()
  expect(screen.getByText('Safety Supervisor')).toBeInTheDocument()
  expect(screen.getByText('Total qualifications: 2')).toBeInTheDocument()
})

it('keeps the table visible when no qualifications match the search', async () => {
  renderQualifications()

  await screen.findByText('NDT Inspector')

  fireEvent.change(screen.getByRole('searchbox'), {
    target: { value: 'does-not-exist' },
  })

  expect(
    screen.getByRole('columnheader', {
      name: 'Qualification',
    })
  ).toBeInTheDocument()

  expect(
    await screen.findByText('No qualifications match your search.')
  ).toBeInTheDocument()

  expect(screen.getByText('Total qualifications: 2')).toBeInTheDocument()
})

it('keeps the qualification when deletion is cancelled', async () => {
  renderQualifications()

  const dialog = await openDeleteDialog()

  expect(within(dialog).getByText('NDT Inspector')).toBeInTheDocument()

  fireEvent.click(within(dialog).getByRole('button', { name: /^no$/i }))

  await waitFor(() => {
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
  })

  expect(deleteAdminQualification).not.toHaveBeenCalled()
  expect(screen.getByText('NDT Inspector')).toBeInTheDocument()
})

it('deletes the qualification through the API after confirmation', async () => {
  renderQualifications()

  const dialog = await openDeleteDialog()

  fireEvent.click(within(dialog).getByRole('button', { name: /^yes$/i }))

  await waitFor(() => {
    expect(deleteAdminQualification).toHaveBeenCalledExactlyOnceWith(1)
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
  })

  expect(screen.queryByText('NDT Inspector')).not.toBeInTheDocument()
  expect(screen.getByText('Safety Supervisor')).toBeInTheDocument()
  expect(screen.getByText('Total qualifications: 1')).toBeInTheDocument()
})

it('keeps the qualification and shows an error when deletion fails', async () => {
  vi.mocked(deleteAdminQualification).mockRejectedValue(
    new Error('Request failed')
  )

  renderQualifications()

  const dialog = await openDeleteDialog()

  fireEvent.click(within(dialog).getByRole('button', { name: /^yes$/i }))

  expect(await within(dialog).findByRole('alert')).toHaveTextContent(
    'Could not delete the qualification. Please try again.'
  )

  expect(screen.getByRole('dialog')).toBeInTheDocument()

  // Close the error dialog before checking the background table.
  fireEvent.click(within(dialog).getByRole('button', { name: /^no$/i }))

  await waitFor(() => {
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
  })

  expect(
    screen.getByRole('button', {
      name: 'Delete NDT Inspector',
    })
  ).toBeInTheDocument()

  expect(screen.getByText('Total qualifications: 2')).toBeInTheDocument()
  expect(deleteAdminQualification).toHaveBeenCalledExactlyOnceWith(1)
})
