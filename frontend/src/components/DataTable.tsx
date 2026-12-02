import type { ComponentType, ReactNode } from 'react'
import { Paper, Typography } from '@mui/material'
import {
  DataGrid,
  type GridColDef,
  type GridRowParams,
  type GridValidRowModel,
} from '@mui/x-data-grid'
import { tones } from '../config/tones'

export interface DataTableColumn<T extends GridValidRowModel> {
  id: string
  label: string
  align?: 'left' | 'center' | 'right'
  minWidth?: number
  render: (row: T) => ReactNode
}

interface DataTableProps<T extends GridValidRowModel> {
  title?: string
  ariaLabel?: string
  columns: DataTableColumn<T>[]
  rows: T[]
  getRowId: (row: T) => string | number
  onRowClick?: (row: T) => void
  noRowsOverlay?: ComponentType
}

function DataTable<T extends GridValidRowModel>({
  title,
  ariaLabel,
  columns,
  rows,
  getRowId,
  onRowClick,
  noRowsOverlay,
}: DataTableProps<T>) {
  const gridColumns: GridColDef<T>[] = columns.map((column) => ({
    field: column.id,
    headerName: column.label,
    minWidth: column.minWidth,
    flex: 1,
    align: column.align ?? 'left',
    headerAlign: column.align ?? 'left',
    renderCell: (params) => column.render(params.row),
  }))

  return (
    <Paper
      variant="outlined"
      sx={{
        borderRadius: 2,
        overflow: 'hidden',
      }}
    >
      {title && (
        <Typography
          component="h2"
          variant="h6"
          sx={{
            backgroundColor: tones.info.background,
            color: tones.info.main,
            fontWeight: 700,
            paddingX: 3,
            paddingY: 2,
            textAlign: 'left',
          }}
        >
          {title}
        </Typography>
      )}

      <DataGrid
        aria-label={ariaLabel}
        rows={rows}
        slots={noRowsOverlay ? { noRowsOverlay } : undefined}
        columns={gridColumns}
        getRowId={getRowId}
        hideFooter
        disableRowSelectionOnClick
        rowHeight={52}
        columnHeaderHeight={56}
        onRowClick={
          onRowClick
            ? (params: GridRowParams<T>) => {
                onRowClick(params.row)
              }
            : undefined
        }
        sx={{
          border: 0,
          height: 420,
          cursor: onRowClick ? 'pointer' : 'default',
          '& .MuiDataGrid-columnHeaderTitle': {
            fontWeight: 600,
          },
          '& .MuiDataGrid-row:hover': {
            backgroundColor: '#dbeafe',
          },
          ...(onRowClick && {
            '& .MuiDataGrid-cell:focus, & .MuiDataGrid-cell:focus-within': {
              outline: 'none',
            },
            '& .MuiDataGrid-row:has(:focus-visible)': {
              outline: `2px solid ${tones.info.main}`,
              outlineOffset: -2,
            },
          }),
        }}
      />
    </Paper>
  )
}

export default DataTable
