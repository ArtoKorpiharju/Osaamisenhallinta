import Typography from '@mui/material/Typography'
import Box from '@mui/material/Box'
import type { SvgIconComponent } from '@mui/icons-material'

interface CardProps {
  item: string
  icon: SvgIconComponent
  value: number | null
}

function Card({ item, icon: Icon, value }: CardProps) {
  return (
    <Box
      role="group"
      aria-label={item}
      sx={{
        backgroundColor: 'white',
        display: 'inline-block',
        padding: '10px 15px 20px',
        borderLeft: '3px solid ${tones.info.main}',
        borderRadius: '4px',
        minWidth: '160px',
        maxWidth: '200px',
        flex: '1 1 0px',
      }}
    >
      <Box
        sx={{
          display: 'flex',
          justifyContent: 'space-between',
          marginBottom: '10px',
        }}
      >
        <Typography sx={{ fontWeight: 700 }}>{item}</Typography>
        <Icon />
      </Box>

      <Typography sx={{ fontSize: 21 }}>{value ?? '–'}</Typography>
    </Box>
  )
}

export default Card
