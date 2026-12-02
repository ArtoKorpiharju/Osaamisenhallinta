import { Fragment, type KeyboardEvent, type ReactNode, useState } from 'react'

import {
  Box,
  Collapse,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableRow,
  TableSortLabel,
  Typography,
} from '@mui/material'
import { useTranslation } from 'react-i18next'

export interface ExpandableTableColumn<T> {
  id: string
  label: ReactNode
  align?: 'left' | 'center' | 'right'
  /** Column width, e.g. '20%'. Give every column one so separate tables line up */
  width?: string
  render: (row: T, state: { expanded: boolean }) => ReactNode
  sortValue?: (row: T) => string | number | null | undefined
}

export interface SortState {
  by: string | null
  direction: 'asc' | 'desc'
}

interface ExpandableTableProps<T> {
  rows: readonly T[]
  columns: readonly ExpandableTableColumn<T>[]
  getRowId: (row: T) => string
  /** When given, rows expand on click and this renders the content under the row */
  renderExpanded?: (row: T) => ReactNode
  onRowClick?: (row: T) => void
  hideHeader?: boolean
  /** Shown when there are no rows. Defaults to the translated "No data" */
  emptyMessage?: ReactNode
  ariaLabel?: string
  /** Controlled sorting. When given, the parent sorts `rows` itself */
  sort?: SortState
  onSortChange?: (sort: SortState) => void
  defaultExpandedIds?: readonly string[]
  /** Minimum table width in px. On narrower screens the table scrolls sideways */
  minWidth?: number
  /** Keeps the first column in view while the table is scrolled sideways */
  stickyFirstColumn?: boolean
}

// The sticky cell needs an opaque background, otherwise the scrolled
// columns show through it. Body cells inherit the (hoverable) row colour.
const stickyCellSx = {
  position: 'sticky',
  left: 0,
  zIndex: 1,
  boxShadow: '1px 0 0 #d5dee7',
} as const

function sortRows<T>(
  rows: readonly T[],
  columns: readonly ExpandableTableColumn<T>[],
  { by, direction }: SortState
): T[] {
  const column = columns.find((item) => item.id === by)
  if (!column?.sortValue) return [...rows]

  const getValue = column.sortValue

  return [...rows].sort((a, b) => {
    const aValue = getValue(a)
    const bValue = getValue(b)

    // Keep missing values at the end in either sort direction.
    if (aValue == null) return bValue == null ? 0 : 1
    if (bValue == null) return -1

    let result: number

    if (typeof aValue === 'number' && typeof bValue === 'number') {
      result = aValue - bValue
    } else {
      result = String(aValue).localeCompare(String(bValue), 'fi', {
        numeric: true,
        sensitivity: 'base',
      })
    }

    return direction === 'asc' ? result : -result
  })
}

/**
 * Generic table with optional expandable rows.
 * MUI X DataGrid cannot expand rows in its free version (it is a Pro feature),
 * so this is built on the plain MUI Table.
 */
export default function ExpandableTable<T>({
  rows,
  columns,
  getRowId,
  renderExpanded,
  onRowClick,
  hideHeader = false,
  emptyMessage,
  ariaLabel,
  sort,
  onSortChange,
  defaultExpandedIds,
  minWidth,
  stickyFirstColumn = false,
}: ExpandableTableProps<T>) {
  const { t } = useTranslation()

  const [expandedIds, setExpandedIds] = useState<ReadonlySet<string>>(
    () => new Set(defaultExpandedIds)
  )
  const [internalSort, setInternalSort] = useState<SortState>({
    by: null,
    direction: 'asc',
  })

  // Sorting is controlled when `sort` is given, otherwise the table sorts itself.
  const { by: sortBy, direction: sortDirection } = sort ?? internalSort

  const interactive = renderExpanded !== undefined || onRowClick !== undefined

  const sortedRows =
    sort === undefined ? sortRows(rows, columns, internalSort) : rows

  const handleSort = (column: ExpandableTableColumn<T>) => {
    if (!column.sortValue) return

    let next: SortState

    if (sortBy !== column.id) {
      next = { by: column.id, direction: 'asc' }
    } else if (sortDirection === 'asc') {
      next = { by: column.id, direction: 'desc' }
    } else if (sort === undefined) {
      // Third click on a self-sorted table: back to the order of `rows`.
      next = { by: null, direction: 'asc' }
    } else {
      next = { by: column.id, direction: 'asc' }
    }

    if (sort === undefined) {
      setInternalSort(next)
    }
    onSortChange?.(next)
  }

  const toggle = (id: string) => {
    setExpandedIds((current) => {
      const next = new Set(current)
      if (next.has(id)) {
        next.delete(id)
      } else {
        next.add(id)
      }
      return next
    })
  }

  const activate = (row: T) => {
    if (renderExpanded !== undefined) {
      toggle(getRowId(row))
    }
    onRowClick?.(row)
  }

  const handleKeyDown = (event: KeyboardEvent<HTMLTableRowElement>, row: T) => {
    // Ignore keys pressed on buttons inside the row (e.g. the favorite star)
    if (event.target !== event.currentTarget) {
      return
    }
    if (event.key === 'Enter' || event.key === ' ') {
      event.preventDefault()
      activate(row)
    }
  }

  const isSticky = (index: number) => stickyFirstColumn && index === 0

  return (
    // Scrolls sideways when the table is wider than its container.
    <Box sx={{ overflowX: 'auto' }}>
      <Table
        size="small"
        aria-label={ariaLabel}
        sx={{
          tableLayout: 'fixed',
          backgroundColor: '#ffffff',
          minWidth,
        }}
      >
        <colgroup>
          {columns.map((column) => (
            <col key={column.id} style={{ width: column.width }} />
          ))}
        </colgroup>

        {!hideHeader && (
          <TableHead>
            <TableRow>
              {columns.map((column, index) => (
                <TableCell
                  key={column.id}
                  align={column.align}
                  sortDirection={sortBy === column.id ? sortDirection : false}
                  sx={{
                    py: 1.5,
                    bgcolor: '#e4edf5',
                    color: '#174f83',
                    typography: 'subtitle2',
                    borderBottom: '1px solid #e0e3e8',
                    '& .MuiTableSortLabel-root': {
                      color: '#174f83',
                    },
                    '& .MuiTableSortLabel-root:hover': {
                      color: '#174f83',
                    },
                    '& .MuiTableSortLabel-root.Mui-active': {
                      color: '#174f83',
                    },
                    ...(isSticky(index) && stickyCellSx),
                  }}
                >
                  {column.sortValue ? (
                    <TableSortLabel
                      active={sortBy === column.id}
                      direction={sortBy === column.id ? sortDirection : 'asc'}
                      onClick={() => {
                        handleSort(column)
                      }}
                    >
                      {column.label}
                    </TableSortLabel>
                  ) : (
                    column.label
                  )}
                </TableCell>
              ))}
            </TableRow>
          </TableHead>
        )}

        <TableBody>
          {rows.length === 0 ? (
            <TableRow>
              <TableCell
                colSpan={columns.length}
                align="center"
                sx={{ py: 3, borderBottom: 'none' }}
              >
                <Typography variant="body2" sx={{ color: 'text.secondary' }}>
                  {emptyMessage ?? t('common.noData')}
                </Typography>
              </TableCell>
            </TableRow>
          ) : (
            sortedRows.map((row) => {
              const id = getRowId(row)
              const expanded = expandedIds.has(id)

              return (
                <Fragment key={id}>
                  <TableRow
                    tabIndex={interactive ? 0 : undefined}
                    onClick={
                      interactive
                        ? () => {
                            activate(row)
                          }
                        : undefined
                    }
                    onKeyDown={
                      interactive
                        ? (event) => {
                            handleKeyDown(event, row)
                          }
                        : undefined
                    }
                    sx={{
                      cursor: 'pointer',
                      backgroundColor: '#ffffff',
                      '& > .MuiTableCell-root': {
                        borderBottom: '1px solid #d5dee7',
                      },
                      '&:hover': {
                        backgroundColor: '#d6e5f1',
                      },
                      '&:focus-visible': {
                        outline: '2px solid #174f83',
                        outlineOffset: -2,
                      },
                    }}
                  >
                    {columns.map((column, index) => (
                      <TableCell
                        key={column.id}
                        align={column.align}
                        sx={{
                          py: 1.25,
                          typography: 'subtitle2',
                          borderBottom: '1px solid #d5dee7',
                          ...(isSticky(index) && {
                            ...stickyCellSx,
                            backgroundColor: 'inherit',
                          }),
                        }}
                      >
                        {column.render(row, { expanded })}
                      </TableCell>
                    ))}
                  </TableRow>

                  {renderExpanded !== undefined && (
                    <TableRow>
                      <TableCell
                        colSpan={columns.length}
                        sx={{ p: 0, borderBottom: 'none' }}
                      >
                        <Collapse in={expanded} timeout="auto" unmountOnExit>
                          {renderExpanded(row)}
                        </Collapse>
                      </TableCell>
                    </TableRow>
                  )}
                </Fragment>
              )
            })
          )}
        </TableBody>
      </Table>
    </Box>
  )
}
