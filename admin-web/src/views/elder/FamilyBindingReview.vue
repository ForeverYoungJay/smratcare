<template>
  <PageContainer title="家属绑定审核" subTitle="核验家属在小程序提交的绑定申请；通过时逐项授权，驳回需写明原因">
    <template #extra>
      <a-button :loading="loading" @click="load">刷新</a-button>
    </template>

    <a-alert type="warning" show-icon style="margin-bottom: 12px"
      message="请先核验亲属关系与证明材料；手机号相同不能代替关系核验，亲属关系也不自动等于健康、费用查看权。" />

    <a-table :data-source="rows" :columns="columns" :loading="loading" row-key="id" :pagination="false"
      :locale="{ emptyText: '暂无待审核的绑定申请' }">
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'family'">
          <div>{{ record.realName || '未填写姓名' }}</div>
          <div class="muted">{{ record.phone || '—' }}</div>
        </template>
        <template v-else-if="column.key === 'relation'">
          {{ record.relation || '家属' }}<a-tag v-if="record.isPrimary" color="blue" style="margin-left: 6px">申请主要联系人</a-tag>
        </template>
        <template v-else-if="column.key === 'createTime'">{{ formatTime(record.createTime) }}</template>
        <template v-else-if="column.key === 'action'">
          <a-space>
            <a-button type="primary" size="small" @click="openApprove(record)">通过并授权</a-button>
            <a-button danger size="small" @click="openReject(record)">驳回</a-button>
          </a-space>
        </template>
      </template>
    </a-table>

    <a-modal v-model:open="approveOpen" :title="`通过并授权 · ${target?.elderName || ''}`" :confirm-loading="saving" @ok="submitApprove">
      <a-form layout="vertical">
        <a-form-item label="授权项（未勾选的信息家属看不到）">
          <a-checkbox-group v-model:value="form.scopes" :options="FAMILY_SCOPES" />
        </a-form-item>
        <a-form-item label="有效期至（不填为长期）">
          <a-date-picker v-model:value="form.validUntil" value-format="YYYY-MM-DD" style="width: 200px" />
        </a-form-item>
      </a-form>
    </a-modal>

    <a-modal v-model:open="rejectOpen" title="驳回绑定申请" ok-text="确认驳回" :ok-button-props="{ danger: true }"
      :confirm-loading="saving" @ok="submitReject">
      <p>驳回原因会展示给家属，请写明需要补充的材料或联系方式。</p>
      <a-textarea v-model:value="rejectReason" :maxlength="100" show-count :rows="3" placeholder="例如：请携带户口本到前台核验亲属关系" />
    </a-modal>
  </PageContainer>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { message } from 'ant-design-vue'
import PageContainer from '../../components/PageContainer.vue'
import { authorizeFamilyRelation, getPendingFamilyRelations, removeFamilyRelation } from '../../api/family'
import type { FamilyRelationItem } from '../../types'
import { FAMILY_SCOPES } from '../oa/center/adminTabs'

const columns = [
  { title: '申请家属', key: 'family' },
  { title: '长者', dataIndex: 'elderName', key: 'elderName' },
  { title: '关系', key: 'relation' },
  { title: '申请备注', dataIndex: 'remark', key: 'remark', ellipsis: true },
  { title: '提交时间', key: 'createTime', width: 170 },
  { title: '操作', key: 'action', width: 200 }
]

const rows = ref<FamilyRelationItem[]>([])
const loading = ref(false)
const saving = ref(false)
const target = ref<FamilyRelationItem | null>(null)
const approveOpen = ref(false)
const rejectOpen = ref(false)
const rejectReason = ref('')
// 默认只勾选紧急联系人，健康/费用/照片需审核人逐项确认后再勾
const form = reactive({ scopes: ['EMERGENCY'] as string[], validUntil: undefined as string | undefined })

function formatTime(value?: string) {
  return value ? value.replace('T', ' ').slice(0, 16) : '—'
}

async function load() {
  loading.value = true
  try {
    rows.value = await getPendingFamilyRelations()
  } finally {
    loading.value = false
  }
}

function openApprove(record: FamilyRelationItem) {
  target.value = record
  form.scopes = ['EMERGENCY']
  form.validUntil = undefined
  approveOpen.value = true
}

function openReject(record: FamilyRelationItem) {
  target.value = record
  rejectReason.value = ''
  rejectOpen.value = true
}

async function submitApprove() {
  if (!target.value) return
  saving.value = true
  try {
    await authorizeFamilyRelation(target.value.id, { scopes: form.scopes, validUntil: form.validUntil || null })
    message.success('已通过并授权')
    approveOpen.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function submitReject() {
  if (!target.value) return
  if (!rejectReason.value.trim()) {
    message.warning('请填写驳回原因')
    return
  }
  saving.value = true
  try {
    await removeFamilyRelation(target.value.id, rejectReason.value.trim())
    message.success('已驳回')
    rejectOpen.value = false
    await load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.muted {
  color: var(--ant-color-text-tertiary, #8c8c8c);
  font-size: 12px;
}
</style>
