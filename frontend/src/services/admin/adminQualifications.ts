import { fetchApiData, sendApiRequest } from '../api'

export interface RequiredCompetency {
  competencyId: number
  competencyName: string
}

export interface AdminQualification {
  qualificationId: number
  qualificationName: string
  requiredCompetencies: RequiredCompetency[]
}

// Create and update requests use competency IDs, not full competency objects.
export interface AdminQualificationInput {
  name: string
  requiredCompetenciesIds: number[]
}

function isRequiredCompetency(value: unknown): value is RequiredCompetency {
  if (typeof value !== 'object' || value === null) {
    return false
  }

  const competency = value as Record<string, unknown>

  return (
    typeof competency.competencyId === 'number' &&
    Number.isInteger(competency.competencyId) &&
    typeof competency.competencyName === 'string'
  )
}

function isAdminQualification(value: unknown): value is AdminQualification {
  if (typeof value !== 'object' || value === null) {
    return false
  }

  const qualification = value as Record<string, unknown>

  return (
    typeof qualification.qualificationId === 'number' &&
    Number.isInteger(qualification.qualificationId) &&
    typeof qualification.qualificationName === 'string' &&
    Array.isArray(qualification.requiredCompetencies) &&
    qualification.requiredCompetencies.every(isRequiredCompetency)
  )
}

function parseQualification(data: unknown): AdminQualification {
  if (!isAdminQualification(data)) {
    throw new Error('Invalid qualification data')
  }

  return data
}

function qualificationPath(qualificationId: string | number): string {
  return `/api/qualifications/${encodeURIComponent(String(qualificationId))}`
}

export async function fetchAdminQualifications(): Promise<
  AdminQualification[]
> {
  const data = await fetchApiData('/api/qualifications')

  if (!Array.isArray(data) || !data.every(isAdminQualification)) {
    throw new Error('Invalid qualifications data')
  }

  return data
}

export async function fetchAdminQualification(
  qualificationId: string | number
): Promise<AdminQualification> {
  const data = await fetchApiData(qualificationPath(qualificationId))

  return parseQualification(data)
}

export async function fetchQualificationCompetencies(): Promise<
  RequiredCompetency[]
> {
  const data = await fetchApiData('/api/competencies')

  if (!Array.isArray(data) || !data.every(isRequiredCompetency)) {
    throw new Error('Invalid competencies data')
  }

  return data
}

export async function createAdminQualification(
  input: AdminQualificationInput
): Promise<AdminQualification> {
  const data = await sendApiRequest('/api/qualifications', 'POST', input)

  return parseQualification(data)
}

export async function updateAdminQualification(
  qualificationId: string | number,
  input: AdminQualificationInput
): Promise<AdminQualification> {
  const data = await sendApiRequest(
    qualificationPath(qualificationId),
    'PUT',
    input
  )

  return parseQualification(data)
}

export async function deleteAdminQualification(
  qualificationId: string | number
): Promise<void> {
  // Successful deletion returns HTTP 204 without a JSON response body.
  await sendApiRequest(qualificationPath(qualificationId), 'DELETE')
}
