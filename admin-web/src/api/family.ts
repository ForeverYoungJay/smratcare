import request, { fetchPage } from '../utils/request'
import type { FamilyElderItem, FamilyRelationItem, FamilyUserItem, Id } from '../types'

export function getFamilyUserPage(params: any) {
  return fetchPage<FamilyUserItem>('/api/admin/family/users/page', params)
}

export function upsertFamilyUser(data: {
  realName: string
  phone: string
  idCardNo: string
  status?: number
}) {
  return request.post<FamilyUserItem>('/api/admin/family/users/upsert', data)
}

export function getFamilyRelations(elderId: Id) {
  return request.get<FamilyRelationItem[]>('/api/admin/family/relations', { params: { elderId } })
}

export function getFamilyLinkedElders(familyUserId: Id) {
  return request.get<FamilyElderItem[]>(`/api/admin/family/users/${familyUserId}/elders`)
}

export function removeFamilyRelation(relationId: Id, reason?: string) {
  return request.delete<void>(`/api/admin/family/relations/${relationId}`, { params: { reason } })
}

export function authorizeFamilyRelation(relationId: Id, data: { scopes: string[]; validUntil?: string | null }) {
  return request.put<void>(`/api/admin/family/relations/${relationId}/authorization`, data)
}

/** 家属端自助提交、待核验的绑定申请；通过=authorizeFamilyRelation，驳回=removeFamilyRelation(reason) */
export function getPendingFamilyRelations() {
  return request.get<FamilyRelationItem[]>('/api/admin/family/relations/pending')
}
