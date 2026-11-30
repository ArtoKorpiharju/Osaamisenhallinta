import {
  cleanup,
  fireEvent,
  render,
  screen,
  waitFor,
} from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'

import AddQualification from '../src/pages/admin/AddQualification'
import {
  createAdminQualification,
  fetchAdminQualification,
  fetchQualificationCompetencies,
  updateAdminQualification,
} from '../src/services/admin/adminQualifications'

vi.mock('../src/services/admin/adminQualifications', () => ({
  createAdminQualification: vi.fn(),
  fetchAdminQualification: vi.fn(),
  fetchQualificationCompetencies: vi.fn(),
  updateAdminQualification: vi.fn(),
}))

const competency = {
  competencyId: 7,
  competencyName: 'Fire Safety Training',
}

const qualification = {
  qualificationId: 3,
  qualificationName: 'Safety Officer',
  requiredCompetencies: [competency],
}

beforeEach(() => {
  vi.resetAllMocks()

  vi.mocked(fetchQualificationCompetencies).mockResolvedValue([competency])

  vi.mocked(fetchAdminQualification).mockResolvedValue(qualification)
  vi.mocked(createAdminQualification).mockResolvedValue(qualification)
  vi.mocked(updateAdminQualification).mockResolvedValue(qualification)
})

afterEach(cleanup)

function renderForm(path: string) {
  render(
    <MemoryRouter initialEntries={[path]}>
      <Routes>
        <Route
          path="/admin/qualifications/new"
          element={<AddQualification />}
        />
        <Route
          path="/admin/qualifications/:qualificationId/edit"
          element={<AddQualification />}
        />
        <Route
          path="/admin/qualifications"
          element={<h1>Qualifications list</h1>}
        />
      </Routes>
    </MemoryRouter>
  )
}

async function fillNewQualification() {
  fireEvent.change(screen.getByRole('textbox', { name: /^name/i }), {
    target: { value: '  Safety Officer  ' },
  })

  const input = screen.getByRole('combobox')

  fireEvent.focus(input)
  fireEvent.change(input, {
    target: { value: 'fire' },
  })

  fireEvent.click(
    await screen.findByRole('option', {
      name: 'Fire Safety Training',
    })
  )
}

it('requires a name and at least one competency before creating', () => {
  renderForm('/admin/qualifications/new')

  const submit = screen.getByRole('button', {
    name: /^add qualification$/i,
  })

  expect(submit).toBeDisabled()

  fireEvent.change(screen.getByRole('textbox', { name: /^name/i }), {
    target: { value: 'Safety Officer' },
  })

  expect(submit).toBeDisabled()
})

it('creates a qualification with the trimmed name and competency IDs', async () => {
  renderForm('/admin/qualifications/new')

  await fillNewQualification()

  fireEvent.click(
    screen.getByRole('button', {
      name: /^add qualification$/i,
    })
  )

  await waitFor(() => {
    expect(createAdminQualification).toHaveBeenCalledExactlyOnceWith({
      name: 'Safety Officer',
      requiredCompetenciesIds: [7],
    })
  })

  expect(
    await screen.findByRole('heading', {
      name: 'Qualifications list',
    })
  ).toBeInTheDocument()

  expect(updateAdminQualification).not.toHaveBeenCalled()
})

it('loads an existing qualification and saves its changes', async () => {
  renderForm('/admin/qualifications/3/edit')

  const nameInput = await screen.findByRole('textbox', {
    name: /^name/i,
  })

  expect(fetchAdminQualification).toHaveBeenCalledWith('3')
  expect(nameInput).toHaveValue('Safety Officer')

  expect(
    screen.getByRole('button', {
      name: 'Remove Fire Safety Training',
    })
  ).toBeInTheDocument()

  fireEvent.change(nameInput, {
    target: { value: 'Senior Safety Officer' },
  })

  fireEvent.click(
    screen.getByRole('button', {
      name: /^save changes$/i,
    })
  )

  await waitFor(() => {
    expect(updateAdminQualification).toHaveBeenCalledExactlyOnceWith('3', {
      name: 'Senior Safety Officer',
      requiredCompetenciesIds: [7],
    })
  })

  expect(
    await screen.findByRole('heading', {
      name: 'Qualifications list',
    })
  ).toBeInTheDocument()

  expect(createAdminQualification).not.toHaveBeenCalled()
})

it('keeps the form and entered information when creation fails', async () => {
  vi.mocked(createAdminQualification).mockRejectedValue(
    new Error('Request failed')
  )

  renderForm('/admin/qualifications/new')

  await fillNewQualification()

  fireEvent.click(
    screen.getByRole('button', {
      name: /^add qualification$/i,
    })
  )

  expect(await screen.findByRole('alert')).toHaveTextContent(
    'Could not save the qualification. Please try again.'
  )

  expect(screen.getByRole('textbox', { name: /^name/i })).toHaveValue(
    '  Safety Officer  '
  )

  expect(
    screen.getByRole('button', {
      name: 'Remove Fire Safety Training',
    })
  ).toBeInTheDocument()

  expect(
    screen.queryByRole('heading', {
      name: 'Qualifications list',
    })
  ).not.toBeInTheDocument()
})
