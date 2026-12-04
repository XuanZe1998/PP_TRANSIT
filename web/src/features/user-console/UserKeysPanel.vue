<template>
        <section class="console-panel user-keys-panel">
          <div class="panel-head">
            <div>
              <h2>Key 列表</h2>
              <p>按环境拆分 Key，控制额度、模型范围和启停状态。</p>
            </div>
            <el-button type="primary" @click="openCreateKey">新建 Key</el-button>
          </div>

          <div v-if="baseUrl" class="keys-endpoint-strip">
            <div class="keys-endpoint-copy">
              <span>统一接入地址</span>
              <code>{{ baseUrl }}</code>
            </div>
            <el-button size="small" :type="endpointCopied ? 'success' : 'default'" @click="copyEndpoint">
              {{ endpointCopied ? '已复制' : '复制' }}
            </el-button>
          </div>

          <div class="keys-toolbar">
            <el-input v-model="keyword" clearable placeholder="搜索 Key 名称或模型" class="keys-search" />
            <el-radio-group v-model="statusFilter" size="small">
              <el-radio-button value="all">全部</el-radio-button>
              <el-radio-button value="启用">启用</el-radio-button>
              <el-radio-button value="停用">停用</el-radio-button>
            </el-radio-group>
          </div>

          <PagedTable :data="filteredKeys" border list-id="UserConsole-1">
            <el-table-column show-overflow-tooltip prop="name" label="名称" min-width="150" />
            <el-table-column class-name="numeric-cell" prop="key" label="Key" min-width="200" />
            <el-table-column class-name="numeric-cell" prop="quota" label="额度" min-width="135" />
            <el-table-column show-overflow-tooltip prop="models" label="模型范围" min-width="170" />
            <el-table-column prop="lastUsed" label="最近调用" min-width="145" />
            <el-table-column prop="status" label="状态" width="96">
              <template #default="{ row }">
                <el-tag :type="row.status === '启用' ? 'success' : 'info'">{{ row.status }}</el-tag>
              </template>
            </el-table-column>
          </PagedTable>
        </section>
</template>
<script setup lang="ts">
import { computed, ref } from 'vue';
import PagedTable from '@/components/PagedTable.vue';
import { copyText } from './format';

import type { useUserKeys } from './useUserKeys';
const props = defineProps<{ state: ReturnType<typeof useUserKeys>; baseUrl?: string }>()
const {
  keys,
  openCreateKey,
} = props.state
const keyword = ref('')
const statusFilter = ref<'all' | '启用' | '停用'>('all')
const endpointCopied = ref(false)

const filteredKeys = computed(() => {
  const q = keyword.value.trim().toLowerCase()
  return keys.value.filter((item: any) => {
    if (statusFilter.value !== 'all' && item.status !== statusFilter.value) return false
    if (!q) return true
    return `${item.name} ${item.models} ${item.key}`.toLowerCase().includes(q)
  })
})

const copyEndpoint = async () => {
  if (!props.baseUrl) return
  await copyText(props.baseUrl, '接入 URL 已复制')
  endpointCopied.value = true
  window.setTimeout(() => { endpointCopied.value = false }, 1800)
}
</script>
<style scoped>
.user-keys-panel { display: grid; grid-template-columns: minmax(0, 1fr); gap: 14px; min-width: 0; }
.keys-endpoint-strip {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 14px;
  border: 1px solid var(--lnx-line);
  border-radius: var(--lnx-radius-card);
  background: var(--lnx-surface-soft);
}
.keys-endpoint-copy { display: flex; align-items: center; gap: 10px; min-width: 0; flex-wrap: wrap; }
.keys-endpoint-copy span { color: var(--lnx-text-muted); font-size: 12px; font-weight: 700; white-space: nowrap; }
.keys-endpoint-copy code { color: var(--lnx-brand-700); font-size: 13px; overflow-wrap: anywhere; }
.keys-toolbar { display: flex; align-items: center; justify-content: space-between; gap: 12px; flex-wrap: wrap; }
.keys-search { width: min(300px, 100%); }
@media (max-width: 680px) {
  .keys-endpoint-strip { flex-direction: column; align-items: stretch; }
  .keys-search { width: 100%; }
}
</style>
