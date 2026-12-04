import { type ReactNode, useMemo, useState } from 'react'
import { alpha } from '@mui/material/styles'
import { Box, Chip, InputAdornment, TextField, Typography } from '@mui/material'
import { useTranslation } from 'react-i18next'
import SearchIcon from '@mui/icons-material/Search'
import { tones } from '../../config/tones'
import {
  type CompetencyType,
  type EmployeeCompetency,
} from '../../types/overview'

type TypeFilter = CompetencyType | 'all'

// Order of the type chips after the "All" chip.
const typeOrder: CompetencyType[] = [
  'certificate',
  'license',
  'skill',
  'training',
  'other',
]

interface SearchCompetenceProps {
  competencies: readonly EmployeeCompetency[]
  // Receives the competencies that match the search and the selected chip.
  // Render the table (or any other list) with them.
  children: (filtered: EmployeeCompetency[]) => ReactNode
}

export default function SearchCompetence({
  competencies,
  children,
}: SearchCompetenceProps) {
  const { t } = useTranslation()

  // Stores the current search query and selected competency type.
  const [search, setSearch] = useState('')
  const [typeFilter, setTypeFilter] = useState<TypeFilter>('all')

  // Filters competencies by name or translated competency type.
  // The result is also used to calculate the counts shown on the filter chips.
  const matchingSearch = useMemo(() => {
    const query = search.trim().toLowerCase()

    return competencies.filter(
      (c) =>
        c.name.toLowerCase().includes(query) ||
        t(`competencies.types.${c.type}`).toLowerCase().includes(query)
    )
  }, [competencies, search, t])
  // Calculates how many search results belong to each competency type.
  const counts = useMemo(() => {
    const result: Record<CompetencyType, number> = {
      training: 0,
      license: 0,
      certificate: 0,
      skill: 0,
      other: 0,
    }
    for (const c of matchingSearch) {
      result[c.type]++
    }
    return result
  }, [matchingSearch])

  // If the selected type has no matches after searching,
  // fall back to "all" so the user does not see an empty result list.
  // The original typeFilter state is not changed.
  const activeFilter: TypeFilter =
    typeFilter !== 'all' && counts[typeFilter] === 0 ? 'all' : typeFilter

  const filtered = useMemo(
    () =>
      activeFilter === 'all'
        ? [...matchingSearch]
        : matchingSearch.filter((c) => c.type === activeFilter),
    [matchingSearch, activeFilter]
  )
  // "All" is always shown, while individual types are shown only
  // when the current search has at least one matching competency.
  const chips: { value: TypeFilter; label: string }[] = [
    {
      value: 'all',
      label: `${t('competencies.filters.all')} (${String(matchingSearch.length)})`,
    },
    ...typeOrder
      .filter((type) => counts[type] > 0)
      .map((type) => ({
        value: type,
        label: `${t(`competencies.types.${type}`)} (${String(counts[type])})`,
      })),
  ]

  return (
    <Box sx={{ display: 'flex', flexDirection: 'column', gap: 2 }}>
      <Typography sx={{ fontSize: 13 }}>
        {t('competencies.my.description')}
      </Typography>
      <TextField
        size="small"
        placeholder={t('competencies.my.searchPlaceholder')}
        value={search}
        onChange={(event) => {
          setSearch(event.target.value)
        }}
        slotProps={{
          input: {
            startAdornment: (
              <InputAdornment position="start">
                <SearchIcon fontSize="small" />
              </InputAdornment>
            ),
          },
          htmlInput: { 'aria-label': t('competencies.my.searchAriaLabel') },
        }}
        sx={{ maxWidth: 480, bgcolor: 'action.hover' }}
      />

      {/* Type filter chips with the number of matching competencies. */}
      <Box sx={{ display: 'flex', flexWrap: 'wrap', gap: 1.5 }}>
        {chips.map((chip) => {
          const selected = activeFilter === chip.value

          return (
            <Chip
              key={chip.value}
              label={chip.label}
              clickable
              onClick={() => {
                setTypeFilter(chip.value)
              }}
              aria-pressed={selected}
              sx={{
                fontWeight: 700,
                fontSize: 12,
                bgcolor: selected ? tones.info.main : 'background.paper',
                color: selected ? '#ffffff' : 'text.primary',
                border: `1px solid ${alpha(tones.info.main, 0.3)}`,
                '&:hover': {
                  bgcolor: selected
                    ? tones.info.main
                    : alpha(tones.info.main, 0.08),
                },
              }}
            />
          )
        })}
      </Box>

      <Typography sx={{ fontSize: 13, fontWeight: 700 }}>
        {t('competencies.count', { count: filtered.length })}
      </Typography>

      {children(filtered)}
    </Box>
  )
}
