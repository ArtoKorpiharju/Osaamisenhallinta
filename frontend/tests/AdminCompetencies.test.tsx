import {
  cleanup,
  fireEvent,
  render,
  screen,
  waitFor,
  within,
} from '@testing-library/react'
import '@testing-library/jest-dom/vitest'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { ApiError } from '../src/services/api'

import AdminCompetencies from '../src/pages/admin/Competencies'
import * as adminCompetenciesApi from '../src/services/admin/adminCompetencies'
import type { AdminCompetency } from '../src/services/admin/admin'

const competency: AdminCompetency = {
  id: 7,
  name: 'Fire Safety Training',
  type: 'training',
  validityMonths: 12,
}

const secondCompetency: AdminCompetency = {
  id: 8,
  name: 'First Aid',
  type: 'certificate',
  validityMonths: null,
}

const competencies = [competency, secondCompetency]

beforeEach(() => {
  vi.restoreAllMocks()

  // Mock only the API boundary. The page and all child components remain real.
  vi.spyOn(adminCompetenciesApi, 'fetchAdminCompetencies').mockResolvedValue(
    competencies
  )
  vi.spyOn(adminCompetenciesApi, 'createCompetency').mockResolvedValue({
    id: 9,
    name: 'Manual Handling',
    type: 'skill',
    validityMonths: 6,
  })
})

afterEach(() => {
  cleanup()
  vi.restoreAllMocks()
})

it('renders the competencies table with fetched data', async () => {
  render(<AdminCompetencies />)

  await waitFor(() => {
    expect(screen.getByText('Fire Safety Training')).toBeInTheDocument()
    expect(screen.getByText('First Aid')).toBeInTheDocument()
  })
})

it('opens the competency form popup when a competency row is clicked', async () => {
  render(<AdminCompetencies />)

  const row = await screen.findByRole('row', {
    name: /Fire Safety Training/i,
  })

  fireEvent.click(row)

  expect(await screen.findByRole('dialog')).toBeInTheDocument()

  expect(screen.getByRole('textbox', { name: /name/i })).toHaveValue(
    'Fire Safety Training'
  )
})

it('opens the competency form popup when the "Add competence" button is clicked', async () => {
  render(<AdminCompetencies />)

  const addButton = await screen.findByRole('button', {
    name: /Add new competency/i,
  })

  fireEvent.click(addButton)

  expect(await screen.findByRole('dialog')).toBeInTheDocument()

  expect(screen.getByRole('textbox', { name: /name/i })).toHaveValue('')
})

it('opens the delete competency popup when the delete button is clicked', async () => {
  render(<AdminCompetencies />)

  const row = await screen.findByRole('row', {
    name: /Fire Safety Training/i,
  })

  const deleteButton = within(row).getByRole('button', {
    name: /delete/i,
  })

  fireEvent.click(deleteButton)

  expect(await screen.findByRole('dialog')).toBeInTheDocument()

  expect(
    screen.getByText(
      /Are you sure you want to delete "Fire Safety Training"\? This cannot be undone\./i
    )
  ).toBeInTheDocument()
})

it('creates a new competency successfully', async () => {
  const createSpy = vi.mocked(adminCompetenciesApi.createCompetency)

  render(<AdminCompetencies />)

  fireEvent.click(
    await screen.findByRole('button', { name: /Add new competency/i })
  )

  const dialog = await screen.findByRole('dialog')

  fireEvent.change(within(dialog).getByRole('textbox', { name: /name/i }), {
    target: { value: 'Manual Handling' },
  })

  const typeSelect = within(dialog).getByRole('combobox', { name: /type/i })

  fireEvent.mouseDown(typeSelect)

  fireEvent.click(await screen.findByRole('option', { name: /skill/i }))

  fireEvent.click(
    within(dialog).getByRole('button', { name: /add competency/i })
  )

  await waitFor(() => {
    expect(createSpy).toHaveBeenCalledWith({
      name: 'Manual Handling',
      type: 'skill',
      validityMonths: 1,
    })
  })

  expect(await screen.findByText('Manual Handling')).toBeInTheDocument()
})

it('creates a competency without expiry', async () => {
  const createSpy = vi.mocked(adminCompetenciesApi.createCompetency)

  render(<AdminCompetencies />)

  fireEvent.click(
    await screen.findByRole('button', { name: /Add new competency/i })
  )

  const dialog = await screen.findByRole('dialog')

  fireEvent.change(within(dialog).getByRole('textbox', { name: /name/i }), {
    target: { value: 'Manual Handling' },
  })

  fireEvent.mouseDown(within(dialog).getByRole('combobox', { name: /type/i }))

  fireEvent.click(await screen.findByRole('option', { name: /skill/i }))

  fireEvent.click(
    within(dialog).getByRole('checkbox', { name: /does not expire/i })
  )

  fireEvent.click(
    within(dialog).getByRole('button', { name: /add competency/i })
  )

  await waitFor(() => {
    expect(createSpy).toHaveBeenCalledWith({
      name: 'Manual Handling',
      type: 'skill',
      validityMonths: null,
    })
  })
})

it('updates an existing competency successfully', async () => {
  const updateSpy = vi
    .spyOn(adminCompetenciesApi, 'updateAdminCompetency')
    .mockResolvedValue({
      ...competency,
      name: 'Updated Fire Safety Training',
    })

  render(<AdminCompetencies />)

  const row = await screen.findByRole('row', {
    name: /Fire Safety Training/i,
  })

  fireEvent.click(row)

  const dialog = await screen.findByRole('dialog')

  fireEvent.change(within(dialog).getByRole('textbox', { name: /name/i }), {
    target: { value: 'Updated Fire Safety Training' },
  })

  fireEvent.click(within(dialog).getByRole('button', { name: /save/i }))

  await waitFor(() => {
    expect(updateSpy).toHaveBeenCalledWith(7, {
      name: 'Updated Fire Safety Training',
      type: 'training',
      validityMonths: 12,
    })
  })

  expect(
    await screen.findByText('Updated Fire Safety Training')
  ).toBeInTheDocument()
})

it('deletes a competency successfully', async () => {
  const deleteSpy = vi
    .spyOn(adminCompetenciesApi, 'deleteCompetency')
    .mockResolvedValue(undefined)

  render(<AdminCompetencies />)

  const row = await screen.findByRole('row', {
    name: /Fire Safety Training/i,
  })

  fireEvent.click(within(row).getByRole('button', { name: /delete/i }))

  const dialog = await screen.findByRole('dialog')

  fireEvent.click(within(dialog).getByRole('button', { name: /delete/i }))

  await waitFor(() => {
    expect(deleteSpy).toHaveBeenCalledWith(7)
  })

  expect(screen.queryByText('Fire Safety Training')).not.toBeInTheDocument()
})

it('filters competencies based on search input', async () => {
  render(<AdminCompetencies />)

  const searchInput = await screen.findByRole('textbox', {
    name: /search competencies/i,
  })

  fireEvent.change(searchInput, { target: { value: 'First Aid' } })

  expect(await screen.findByText('First Aid')).toBeInTheDocument()
  expect(screen.queryByText('Fire Safety Training')).not.toBeInTheDocument()
})

it('shows an error message when fetching competencies fails', async () => {
  vi.spyOn(adminCompetenciesApi, 'fetchAdminCompetencies').mockRejectedValue(
    new Error('Network error')
  )

  render(<AdminCompetencies />)

  expect(
    await screen.findByText(/Could not load competencies./i)
  ).toBeInTheDocument()
})

it('shows an error message when trying to delete critical competency', async () => {
  const deleteSpy = vi
    .spyOn(adminCompetenciesApi, 'deleteCompetency')
    .mockRejectedValue(new ApiError(409))

  render(<AdminCompetencies />)

  const row = await screen.findByRole('row', {
    name: /Fire Safety Training/i,
  })

  fireEvent.click(within(row).getByRole('button', { name: /delete/i }))

  const dialog = await screen.findByRole('dialog')

  fireEvent.click(within(dialog).getByRole('button', { name: /delete/i }))

  expect(await within(dialog).findByRole('alert')).toHaveTextContent(
    /This competency is used by a qualification and cannot be deleted./i
  )

  expect(deleteSpy).toHaveBeenCalledWith(competency.id)
})

it('shows an error message when trying to save a competency without a name', async () => {
  render(<AdminCompetencies />)

  const addButton = await screen.findByRole('button', {
    name: /Add new competency/i,
  })

  fireEvent.click(addButton)

  const dialog = await screen.findByRole('dialog')

  fireEvent.change(within(dialog).getByRole('textbox', { name: /name/i }), {
    target: { value: '' },
  })

  fireEvent.click(
    within(dialog).getByRole('button', { name: /add competency/i })
  )

  expect(
    await within(dialog).findByText(
      /Enter a name and type. Limited validity must be at least 1 month./i
    )
  ).toBeInTheDocument()
})

it('shows an error message when trying to save a competency without a type', async () => {
  render(<AdminCompetencies />)

  const addButton = await screen.findByRole('button', {
    name: /Add new competency/i,
  })

  fireEvent.click(addButton)

  const dialog = await screen.findByRole('dialog')

  fireEvent.change(within(dialog).getByRole('textbox', { name: /name/i }), {
    target: { value: 'New Competency' },
  })

  fireEvent.click(
    within(dialog).getByRole('button', { name: /add competency/i })
  )

  expect(
    await within(dialog).findByText(
      /Enter a name and type. Limited validity must be at least 1 month./i
    )
  ).toBeInTheDocument()
})

it('keep the competency when deletion is cancelled', async () => {
  render(<AdminCompetencies />)

  const row = await screen.findByRole('row', {
    name: /Fire Safety Training/i,
  })

  fireEvent.click(within(row).getByRole('button', { name: /delete/i }))

  const dialog = await screen.findByRole('dialog')

  fireEvent.click(within(dialog).getByRole('button', { name: /cancel/i }))

  await waitFor(() => {
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
  })

  expect(screen.getByText('Fire Safety Training')).toBeInTheDocument()
})

it('add no competency when creation fails', async () => {
  const createSpy = vi
    .spyOn(adminCompetenciesApi, 'createCompetency')
    .mockRejectedValue(new ApiError(500))

  render(<AdminCompetencies />)

  fireEvent.click(
    await screen.findByRole('button', { name: /Add new competency/i })
  )

  const dialog = await screen.findByRole('dialog')

  fireEvent.change(within(dialog).getByRole('textbox', { name: /name/i }), {
    target: { value: 'New Competency' },
  })

  fireEvent.mouseDown(within(dialog).getByRole('combobox', { name: /type/i }))

  fireEvent.click(await screen.findByRole('option', { name: /skill/i }))

  fireEvent.click(
    within(dialog).getByRole('button', { name: /add competency/i })
  )

  await waitFor(() => {
    expect(createSpy).toHaveBeenCalledWith({
      name: 'New Competency',
      type: 'skill',
      validityMonths: 1,
    })
  })

  expect(
    await within(dialog).findByText(/Could not add competency./i)
  ).toBeInTheDocument()

  expect(screen.queryByText('New Competency')).not.toBeInTheDocument()
})
