import { type CompetencyType } from '../../types/overview'
import { isRecord } from '../../utils/validators'
import {
  isCompetencyTypeApiResponse,
  mapCompetencyType,
  type CompetencyTypeApiResponse,
} from '../competencyType'

interface CompetencyApiResponse {
  competencyId: number
  competencyName: string
  competencyType: CompetencyTypeApiResponse
  validityMonths: number | null
}

export interface AdminCompetency {
  id: number
  name: string
  type: CompetencyType
  validityMonths: number | null
}

export interface CreateAdminCompetencyInput {
  name: string
  type: CompetencyType
  validityMonths: number | null
}

export function isCompetencyApiResponse(
  value: unknown
): value is CompetencyApiResponse {
  if (!isRecord(value)) return false

  return (
    typeof value.competencyId === 'number' &&
    Number.isInteger(value.competencyId) &&
    typeof value.competencyName === 'string' &&
    isCompetencyTypeApiResponse(value.competencyType) &&
    (value.validityMonths === null ||
      (typeof value.validityMonths === 'number' &&
        Number.isInteger(value.validityMonths)))
  )
}

export function mapCompetencyTypeToApi(
  type: CreateAdminCompetencyInput['type']
): CompetencyTypeApiResponse {
  switch (type) {
    case 'training':
      return 'TRAINING'
    case 'license':
      return 'LICENSE'
    case 'certificate':
      return 'CERTIFICATION'
    case 'skill':
      return 'SKILL'
    case 'other':
      return 'OTHER'
  }
}

export function mapCompetency(value: CompetencyApiResponse): AdminCompetency {
  return {
    id: value.competencyId,
    name: value.competencyName,
    type: mapCompetencyType(value.competencyType),
    validityMonths: value.validityMonths,
  }
}
