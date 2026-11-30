import { Box, IconButton, Typography } from '@mui/material'
import DeleteOutlineIcon from '@mui/icons-material/DeleteOutlineOutlined'
import { useTranslation } from 'react-i18next'

import { headerBackground, tones } from '../../config/tones'
import { type AdminCompetency } from '../../services/admin/admin'
import DataTable, { type DataTableColumn } from '../DataTable'

interface CompetenciesTableProps {
  items: AdminCompetency[]
  onEdit?: (item: AdminCompetency) => void
  onDelete?: (item: AdminCompetency) => void
  deleting?: boolean
}

function CompetenciesTable({
  items,
  onEdit,
  onDelete,
  deleting = false,
}: CompetenciesTableProps) {
  const { t } = useTranslation()

  const formatValidity = (validityMonths: number | null) => {
    if (validityMonths === null) {
      return t('adminCompetencies.table.noExpiry')
    }

    return t('adminCompetencies.table.month', {
      count: validityMonths,
    })
  }

  const columns: DataTableColumn<AdminCompetency>[] = [
    {
      id: 'name',
      label: t('adminCompetencies.table.competency'),
      minWidth: 260,
      render: (item) => (
        <Typography
          component="span"
          variant="subtitle2"
          sx={{
            fontWeight: 700,
          }}
        >
          {item.name}
        </Typography>
      ),
    },
    {
      id: 'type',
      label: t('adminCompetencies.table.type'),
      minWidth: 120,
      render: (item) => (
        <Typography
          component="span"
          variant="subtitle2"
          sx={{ fontWeight: 600 }}
        >
          {t(`competencies.types.${item.type.toLowerCase()}`, {
            defaultValue: item.type,
          })}
        </Typography>
      ),
    },
    {
      id: 'validityMonths',
      label: t('adminCompetencies.table.validity'),
      minWidth: 120,
      render: (item) => (
        <Box
          sx={{
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            width: '100%',
            height: '100%',
          }}
        >
          <Typography
            component="span"
            variant="subtitle2"
            sx={{ fontWeight: 600 }}
          >
            {formatValidity(item.validityMonths)}
          </Typography>
          <IconButton
            size="small"
            disabled={deleting}
            aria-label={t('adminCompetencies.deleteButton', {
              name: item.name,
            })}
            onClick={(event) => {
              event.stopPropagation()
              onDelete?.(item)
            }}
          >
            <DeleteOutlineIcon fontSize="small" />
          </IconButton>
        </Box>
      ),
    },
  ]

  return (
    <Box
      // To make the datatable headers and titles the right color
      // Not sure if this is the best way to do it, but it works for now
      sx={{
        '& .MuiDataGrid-columnHeaderTitle': {
          color: tones.info.main,
        },

        // Keep the header and filler backgrounds consistent in all states
        '& .MuiDataGrid-filler--horizontal, & .MuiDataGrid-scrollbarFiller, & .MuiDataGrid-columnHeader, & .MuiDataGrid-columnHeader:hover, & .MuiDataGrid-columnHeader--sorted, & .MuiDataGrid-columnHeader--sorted:hover':
          {
            backgroundColor: `${headerBackground} !important`,
          },

        // Keep the sort button background consistent with the header
        '& .MuiDataGrid-columnHeader .MuiDataGrid-sortButton, & .MuiDataGrid-columnHeader:hover .MuiDataGrid-sortButton, & .MuiDataGrid-columnHeader--sorted .MuiDataGrid-sortButton':
          {
            backgroundColor: `${headerBackground} !important`,
          },

        // Keep the icon container background when hovering over the header
        '& .MuiDataGrid-columnHeader:hover .MuiDataGrid-iconButtonContainer': {
          backgroundColor: headerBackground,
        },
      }}
    >
      <DataTable
        ariaLabel={t('adminCompetencies.table.ariaLabel')}
        columns={columns}
        rows={items}
        getRowId={(item) => item.id}
        onRowClick={onEdit}
      />
    </Box>
  )
}

export default CompetenciesTable
