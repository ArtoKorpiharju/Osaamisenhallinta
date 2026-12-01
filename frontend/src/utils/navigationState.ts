import { isRecord } from './validators'

// Router to open the new competency popup when navingating from quick actions
export interface OpenAddFormState {
  openAddForm: true
}

export const openAddFormState: OpenAddFormState = { openAddForm: true }

export function isOpenAddFormState(value: unknown): value is OpenAddFormState {
  return isRecord(value) && value.openAddForm === true
}
