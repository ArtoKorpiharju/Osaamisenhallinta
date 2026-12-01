import { type CompetencyType } from '../types/overview'

export type CompetencyTypeApiResponse =
  'TRAINING' | 'LICENSE' | 'CERTIFICATION' | 'SKILL' | 'OTHER'

export function isCompetencyTypeApiResponse(
  value: unknown
): value is CompetencyTypeApiResponse {
  return (
    value === 'TRAINING' ||
    value === 'LICENSE' ||
    value === 'CERTIFICATION' ||
    value === 'SKILL' ||
    value === 'OTHER'
  )
}

export function mapCompetencyType(
  type: CompetencyTypeApiResponse
): CompetencyType {
  switch (type) {
    case 'TRAINING':
      return 'training'
    case 'LICENSE':
      return 'license'
    case 'CERTIFICATION':
      return 'certificate'
    case 'SKILL':
      return 'skill'
    case 'OTHER':
      return 'other'
  }
}
