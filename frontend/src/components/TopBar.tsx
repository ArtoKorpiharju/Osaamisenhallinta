import { useState } from 'react'
import { useTranslation } from 'react-i18next'

import {
  AppBar,
  Avatar,
  Box,
  Button,
  Divider,
  IconButton,
  ListItemIcon,
  ListItemText,
  Menu,
  MenuItem,
  Toolbar,
  Typography,
} from '@mui/material'

import CloseIcon from '@mui/icons-material/Close'
import AccountCircleIcon from '@mui/icons-material/AccountCircle'
import ExpandMoreIcon from '@mui/icons-material/ExpandMore'
import LanguageIcon from '@mui/icons-material/Language'
import LogoutIcon from '@mui/icons-material/Logout'
import MenuIcon from '@mui/icons-material/Menu'

import { type Role, roles } from '../config/roles'
import { languages } from '../config/languages'

interface TopBarProps {
  role: Role
  onRoleChange: (role: Role) => void
  navigationOpen: boolean
  onToggleNavigation: () => void
  userName?: string
}

export default function TopBar({
  role,
  onRoleChange,
  navigationOpen,
  onToggleNavigation,
  userName,
}: TopBarProps) {
  const { t, i18n } = useTranslation()

  const currentRoleLabel = t(`roles.${role}`)
  const currentLanguage = i18n.resolvedLanguage ?? 'en'
  const [languageAnchor, setLanguageAnchor] = useState<HTMLElement | null>(null)
  const [profileAnchor, setProfileAnchor] = useState<HTMLElement | null>(null)
  const [switchRoleAnchor, setSwitchRoleAnchor] = useState<HTMLElement | null>(
    null
  )

  return (
    <AppBar
      position="sticky"
      color="inherit"
      elevation={0}
      sx={{
        zIndex: (theme) => theme.zIndex.modal + 1,
        borderBottom: '1px solid #e0e3e8',
      }}
    >
      <Toolbar sx={{ minHeight: '48px !important' }}>
        <IconButton
          onClick={onToggleNavigation}
          sx={{
            ml: -1.25,
            mr: 1.25,
            color: 'text.secondary',
          }}
        >
          {navigationOpen ? (
            <CloseIcon fontSize="medium" />
          ) : (
            <MenuIcon fontSize="medium" />
          )}
        </IconButton>

        <Typography
          sx={{
            flex: 1,
            color: '#174f83',
            fontWeight: 700,
            fontSize: 16,
          }}
        >
          {t('appName')}
        </Typography>

        <Button
          onClick={(event) => {
            setLanguageAnchor(event.currentTarget)
          }}
          sx={{
            minWidth: 64,
            color: 'text.secondary',
            textTransform: 'none',
            gap: 0.5,
          }}
        >
          <LanguageIcon fontSize="small" /> {currentLanguage.toUpperCase()}
        </Button>
        <Menu
          anchorEl={languageAnchor}
          open={Boolean(languageAnchor)}
          onClose={() => {
            setLanguageAnchor(null)
          }}
        >
          {languages.map((lang) => (
            <MenuItem
              key={lang.value}
              selected={currentLanguage === lang.value}
              onClick={() => {
                void i18n.changeLanguage(lang.value)
                setLanguageAnchor(null)
              }}
            >
              <ListItemText primary={t(lang.labelKey)} />
            </MenuItem>
          ))}
        </Menu>

        <Divider orientation="vertical" flexItem sx={{ mx: 1 }} />

        <Button
          onClick={(event) => {
            setProfileAnchor(event.currentTarget)
          }}
          sx={{ color: '#174f83', textTransform: 'none', gap: 1 }}
        >
          <Avatar
            sx={{
              width: 26,
              height: 26,
              bgcolor: '#d8e6f3',
              color: '#174f83',
              fontSize: 13,
            }}
          ></Avatar>
          <Box sx={{ textAlign: 'left' }}>
            <Typography sx={{ fontSize: 12, fontWeight: 700, lineHeight: 1.2 }}>
              {userName ?? t('common.unknownUser')}
            </Typography>
            <Typography
              sx={{ fontSize: 10, color: 'text.secondary', lineHeight: 1.2 }}
            >
              {currentRoleLabel}
            </Typography>
          </Box>
          <ExpandMoreIcon sx={{ color: 'text.secondary' }} />
        </Button>

        <Menu
          anchorEl={profileAnchor}
          open={Boolean(profileAnchor)}
          onClose={() => {
            setProfileAnchor(null)
          }}
        >
          <MenuItem
            onClick={() => {
              setProfileAnchor(null)
            }}
          >
            <ListItemIcon>
              <AccountCircleIcon />
            </ListItemIcon>
            <ListItemText primary={t('profile.showProfile')} />
          </MenuItem>
          <MenuItem
            onClick={() => {
              setProfileAnchor(null)
            }}
          >
            <ListItemIcon>
              <LogoutIcon />
            </ListItemIcon>
            <ListItemText primary={t('profile.signOut')} />
          </MenuItem>

          <Divider />

          <MenuItem
            onClick={(event) => {
              setSwitchRoleAnchor(event.currentTarget)
            }}
          >
            <ListItemIcon>
              <MenuIcon />
            </ListItemIcon>
            <ListItemText primary={t('profile.switchRole')} />
          </MenuItem>
        </Menu>
        {/* Keep role choices in a separate popup anchored to the switch-role item. */}
        <Menu
          anchorEl={switchRoleAnchor}
          open={Boolean(switchRoleAnchor)}
          onClose={() => {
            setSwitchRoleAnchor(null)
          }}
        >
          {roles.map((item) => (
            <MenuItem
              key={item.value}
              selected={role === item.value}
              onClick={() => {
                onRoleChange(item.value)
                setSwitchRoleAnchor(null)
                setProfileAnchor(null)
              }}
            >
              <ListItemText primary={t(`roles.${item.value}`)} />
            </MenuItem>
          ))}
        </Menu>
      </Toolbar>
    </AppBar>
  )
}
