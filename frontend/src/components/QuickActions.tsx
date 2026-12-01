import Typography from '@mui/material/Typography'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import AddIcon from '@mui/icons-material/Add'
import { useTranslation } from 'react-i18next'
import { useNavigate } from 'react-router'
import { openAddFormState } from '../utils/navigationState'

function Actions() {
  const { t } = useTranslation()
  const navigate = useNavigate()

  const addButtons = [
    {
      id: 'competence',
      label: t('adminOverview.quickActions.addCompetence'),
      onClick: () =>
        navigate('/admin/competencies', { state: openAddFormState }),
    },
    {
      id: 'qualification',
      label: t('adminOverview.quickActions.addQualification'),
      onClick: () => navigate('/admin/qualifications/new'),
    },
  ]
  const buttonComponents = addButtons.map((button) => (
    <Button
      key={button.id}
      onClick={() => {
        void button.onClick()
      }}
      sx={{
        textTransform: 'none',
        color: 'black',
        backgroundColor: 'white',
        padding: '10px 40px 10px 15px',
        maxWidth: '250px',
        borderRadius: '4px',
        display: 'flex',
        gap: '10px',
        '&:hover': {
          backgroundColor: '#C9CFD5',
        },
      }}
    >
      <AddIcon />
      <Typography sx={{ fontWeight: 700 }}>{button.label}</Typography>
    </Button>
  ))

  return (
    <Box
      sx={{
        backgroundColor: '#E4ECF3',
        border: '1px solid #C9CFD5',
        display: 'inline-flex',
        flexDirection: 'column',
        padding: '10px 30px 20px 15px',
        borderRadius: '4px',
      }}
    >
      <Typography
        sx={{
          fontSize: 21,
          fontWeight: 700,
        }}
      >
        {t('adminOverview.quickActions.title')}
      </Typography>
      <Box
        sx={{
          display: 'flex',
          flexWrap: 'wrap',
          flexDirection: 'row',
          marginTop: '10px',
          gap: '20px',
        }}
      >
        {buttonComponents}
      </Box>
    </Box>
  )
}

export default Actions
