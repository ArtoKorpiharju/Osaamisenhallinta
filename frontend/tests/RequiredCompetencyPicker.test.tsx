import { useState } from 'react'
import {
  cleanup,
  fireEvent,
  render,
  screen,
  waitFor,
} from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'

import RequiredCompetencyPicker from '../src/components/Qualifications/RequiredCompetencyPicker'
import {
  fetchQualificationCompetencies,
  type RequiredCompetency,
} from '../src/services/admin/adminQualifications'

vi.mock('../src/services/admin/adminQualifications', () => ({
  fetchQualificationCompetencies: vi.fn(),
}))

const fireSafety: RequiredCompetency = {
  competencyId: 1,
  competencyName: 'Fire Safety Training',
}

const firstAid: RequiredCompetency = {
  competencyId: 2,
  competencyName: 'First Aid Training',
}

const onSelectionChange = vi.fn()

beforeEach(() => {
  vi.resetAllMocks()

  vi.mocked(fetchQualificationCompetencies).mockResolvedValue([
    fireSafety,
    firstAid,
  ])
})

afterEach(cleanup)

function PickerHarness() {
  const [selected, setSelected] = useState<RequiredCompetency[]>([fireSafety])

  return (
    <RequiredCompetencyPicker
      value={selected}
      onChange={(next) => {
        onSelectionChange(next)
        setSelected(next)
      }}
    />
  )
}

it('does not remove selected competencies when Backspace is pressed in an empty field', async () => {
  render(<PickerHarness />)

  await waitFor(() => {
    expect(fetchQualificationCompetencies).toHaveBeenCalledOnce()
  })

  const input = screen.getByRole('combobox')

  fireEvent.focus(input)
  fireEvent.keyDown(input, {
    key: 'Backspace',
    code: 'Backspace',
  })

  expect(onSelectionChange).not.toHaveBeenCalled()

  expect(
    screen.getByRole('button', {
      name: 'Remove Fire Safety Training',
    })
  ).toBeInTheDocument()
})

it('removes a selected competency using its trash button', () => {
  render(<PickerHarness />)

  fireEvent.click(
    screen.getByRole('button', {
      name: 'Remove Fire Safety Training',
    })
  )

  expect(onSelectionChange).toHaveBeenCalledExactlyOnceWith([])

  expect(
    screen.queryByRole('button', {
      name: 'Remove Fire Safety Training',
    })
  ).not.toBeInTheDocument()
})

it('shows matching suggestions after typing and adds the selected competency', async () => {
  render(<PickerHarness />)

  const input = screen.getByRole('combobox')

  fireEvent.focus(input)

  expect(screen.queryByRole('listbox')).not.toBeInTheDocument()

  fireEvent.change(input, {
    target: { value: 'first' },
  })

  fireEvent.click(
    await screen.findByRole('option', {
      name: 'First Aid Training',
    })
  )

  expect(onSelectionChange).toHaveBeenCalledExactlyOnceWith([
    fireSafety,
    firstAid,
  ])

  expect(
    screen.getByRole('button', {
      name: 'Remove First Aid Training',
    })
  ).toBeInTheDocument()

  expect(input).toHaveValue('')
})

it('shows a message when no competencies match the search', async () => {
  render(<PickerHarness />)

  const input = screen.getByRole('combobox')

  fireEvent.focus(input)
  fireEvent.change(input, {
    target: { value: 'does-not-exist' },
  })

  expect(
    await screen.findByText('No competencies match your search.')
  ).toBeInTheDocument()
})
