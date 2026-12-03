import { Alert, Box, useMediaQuery, useTheme } from '@mui/material'
import { Outlet, useLocation, useNavigate } from 'react-router'
import { useState, useEffect } from 'react'
import { useTranslation } from 'react-i18next'

import Navigation from '../components/Navigation'
import TopBar from '../components/TopBar'

import { type Role, roles, pagesPerRole } from '../config/roles'
import { fetchSeedUsers, type SeedUser } from '../services/seedUsers'
import { getApiErrorMessage } from '../services/api'

// Get the role from the current path.
// If the path doesn't match any role, default to employee.
function getRoleFromPath(pathname: string): Role {
  if (pathname.startsWith('/supervisor')) {
    return 'supervisor'
  }

  if (pathname.startsWith('/admin')) {
    return 'admin'
  }

  return 'employee'
}

// Get the path for a given role based on the current path.
// Keep the current section if available to the new role. Otherwise use overview.
function getRolePath(role: Role, pathname: string): string {
  const section = pathname.split('/')[2] || 'overview'
  const destinationSection = pagesPerRole[role].some((page) =>
    page.path.endsWith(`/${section}`)
  )
    ? section
    : 'overview'

  return `/${role}/${destinationSection}`
}

// Get the seed user for a given role from the list of seed users.
function getUserForRole(
  seedUsers: SeedUser[],
  role: Role
): SeedUser | undefined {
  const apiRole = roles.find((r) => r.value === role)?.apiRole
  const user = seedUsers.find((user) => user.role === apiRole)

  return user
}

// Get the user name for a given role from the seed users.
function getUserNameForRole(
  seedUsers: SeedUser[],
  role: Role
): string | undefined {
  const user = getUserForRole(seedUsers, role)

  if (!user) return undefined

  return `${user.firstName} ${user.lastName}`
}

// The root layout component that wraps the entire application.
export default function RootLayout() {
  const { t } = useTranslation()
  const location = useLocation()
  const navigate = useNavigate()
  const theme = useTheme()
  const isMobile = useMediaQuery(theme.breakpoints.down('sm'))

  const role = getRoleFromPath(location.pathname)

  const [desktopNavigationOpen, setDesktopNavigationOpen] = useState(true)
  const [mobileNavigationOpen, setMobileNavigationOpen] = useState(false)
  const navigationOpen = isMobile ? mobileNavigationOpen : desktopNavigationOpen
  const [seedUsers, setSeedUsers] = useState<SeedUser[]>([])
  const currentUser = getUserForRole(seedUsers, role)
  const [usersError, setUsersError] = useState<string | null>(null)
  const [usersLoading, setUsersLoading] = useState(true)

  // Fetch seed users on component mount.
  useEffect(() => {
    fetchSeedUsers()
      .then(setSeedUsers)
      .catch((err: unknown) => {
        setUsersError(
          getApiErrorMessage(err, t('common.errors.loadSeedUsers'), {
            404: t('common.errors.seedUsersNotFound'),
          })
        )
      })
      .finally(() => {
        setUsersLoading(false)
      })
  }, [t])

  // Handle role change by navigating to the corresponding path for the new role.
  const handleRoleChange = (newRole: Role) => {
    if (usersLoading || usersError) {
      return
    }

    const user = getUserForRole(seedUsers, newRole)

    if (!user) {
      setUsersError(t('common.errors.roleUserNotFound'))
      return
    }

    setUsersError(null)
    void navigate(getRolePath(newRole, location.pathname))
  }

  // Render the layout with TopBar, Navigation, and main content area.
  return (
    <Box
      sx={{
        display: 'flex',
        flexDirection: 'column',
        height: '100vh',
        bgcolor: '#f5f5f5',
      }}
    >
      <TopBar
        role={role}
        onRoleChange={handleRoleChange}
        navigationOpen={navigationOpen}

        // Start expanded on desktop and collapsed on mobile.
        // User interactions keep both states in sync.
        onToggleNavigation={() => {
          const nextOpen = !navigationOpen
          setMobileNavigationOpen(nextOpen)
          setDesktopNavigationOpen(nextOpen)
        }}

        userName={getUserNameForRole(seedUsers, role)}
      />

      <Box sx={{ flex: 1, display: 'flex', minHeight: 0 }}>
        {isMobile ? (
          <Navigation
            key="mobile-navigation"
            role={role}
            variant="temporary"
            open={mobileNavigationOpen}
            onClose={() => {
              setMobileNavigationOpen(false)
              setDesktopNavigationOpen(false)
            }}
          />
        ) : (
          navigationOpen && (
            <Navigation
              key="desktop-navigation"
              role={role}
              variant="permanent"
              open
              onClose={() => {
                setDesktopNavigationOpen(false)
                setMobileNavigationOpen(false)
              }}
            />
          )
        )}

        <Box
          component="main"
          sx={{
            flex: 1,
            minHeight: 0,
            p: { xs: 0.5, sm: 3 },
            overflow: 'auto',
            WebkitOverflowScrolling: 'touch',
          }}
          // Taps through the mobile backdrop close the navigation.
          onClickCapture={(event) => {
            if (isMobile && mobileNavigationOpen) {
              event.preventDefault()
              event.stopPropagation()
              setMobileNavigationOpen(false)
              setDesktopNavigationOpen(false)
            }
          }}
        >
          {/** Display an error alert if there was an error fetching seed users. */}
          {usersError && <Alert severity="error">{usersError}</Alert>}

          {/** Display an info alert while seed users are being fetched. */}
          {usersLoading && (
            <Alert severity="info">{t('common.loadingSeedUsers')}</Alert>
          )}
          <Outlet
            context={{
              userId: currentUser?.id,
              unitId: currentUser?.supervisedUnit ?? undefined,
            }}
          />
        </Box>
      </Box>
    </Box>
  )
}
