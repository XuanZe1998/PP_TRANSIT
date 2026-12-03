<template>
  <div class="operations-page">
    <AdminPageToolbar title="运维管理" description="查看服务健康与任务心跳，管理出站代理、公告和备份。">
      <template #actions><el-button :loading="loading" @click="load">刷新</el-button></template>
    </AdminPageToolbar>
    <el-tabs v-model="tab" @tab-change="load">
      <el-tab-pane label="实时运维" name="ops">
        <div v-if="overview" class="ops-grid">
          <article v-for="(value, label) in metrics" :key="label"><span>{{ label }}</span><strong>{{ value }}</strong></article>
        </div>
        <PagedTable :data="overview?.heartbeats" list-id="AdminAgents-8" v-loading="loading">
          <el-table-column prop="task_key" label="任务" min-width="160" />
          <el-table-column prop="status" label="状态" min-width="116" />
          <el-table-column prop="updated_at" label="心跳" min-width="170" />
        </PagedTable>
      </el-tab-pane>
      <el-tab-pane label="出站代理" name="proxies">
        <PagedTable :data="proxies" list-id="AdminAgents-7" v-loading="loading">
          <el-table-column prop="name" label="名称" />
          <el-table-column prop="protocol" label="协议" />
          <el-table-column prop="host" label="主机" min-width="150" />
          <el-table-column prop="health_status" label="健康" />
          <el-table-column prop="latency_ms" label="延迟 ms" />
          <el-table-column label="操作">
            <template #default="{ row }"><el-button size="small" @click="testProxy(row.id)">探测</el-button></template>
          </el-table-column>
        </PagedTable>
      </el-tab-pane>
      <el-tab-pane label="公告与备份" name="platform">
        <form class="announcement" @submit.prevent="publish">
          <el-input v-model="announcement.title" aria-label="公告标题" placeholder="公告标题" maxlength="200" />
          <el-input v-model="announcement.content" aria-label="公告内容" type="textarea" placeholder="公告内容" maxlength="20000" />
          <el-button native-type="submit" type="primary" :loading="publishing" :disabled="!announcement.title.trim() || !announcement.content.trim()">发布公告</el-button>
        </form>
        <div class="backup-header">
          <h2>备份记录</h2>
          <el-button :loading="requestingBackup" @click="requestBackup">登记手工备份</el-button>
        </div>
        <PagedTable :data="backups" list-id="AdminAgents-9" v-loading="loading">
          <el-table-column prop="request_no" label="请求号" min-width="180" />
          <el-table-column prop="status" label="状态" min-width="116" />
          <el-table-column prop="created_at" label="创建时间" min-width="170" />
        </PagedTable>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref, shallowRef } from 'vue'
import { ElMessage } from 'element-plus'
import AdminPageToolbar from '@/components/AdminPageToolbar.vue'
import PagedTable from '@/components/PagedTable.vue'
import http, { getHttpErrorMessage } from '@/utils/http'

type Overview = {
  qps: number; tps: number; p95Ms: number; requests: number; successRate: number
  activeAccounts: number; openAlerts: number; heartbeats: Record<string, unknown>[]
}

const tab = ref('ops')
const overview = shallowRef<Overview>()
const proxies = shallowRef([])
const backups = shallowRef([])
const loading = ref(false)
const publishing = ref(false)
const requestingBackup = ref(false)
const announcement = reactive({ title: '', content: '', audience: 'ALL' })
const metrics = computed(() => {
  const data = overview.value
  if (!data) return {}
  return {
    QPS: data.qps, TPS: data.tps, P95: data.p95Ms + ' ms',
    '成功率': data.requests ? (data.successRate * 100).toFixed(2) + '%' : '—',
    '活跃凭据': data.activeAccounts, '开放告警': data.openAlerts
  }
})
let version = 0

async function load() {
  const current = ++version
  const target = tab.value
  loading.value = true
  try {
    if (target === 'ops') {
      const { data } = await http.get('/api/admin/api/operations/overview')
      if (current === version) overview.value = data
    } else {
      const isProxy = target === 'proxies'
      const { data } = await http.get(isProxy ? '/api/admin/api/upstream-proxies' : '/api/admin/api/backups')
      if (current === version) (isProxy ? proxies : backups).value = data
    }
  } catch (error) {
    if (current === version) ElMessage.error(getHttpErrorMessage(error, '数据加载失败'))
  } finally {
    if (current === version) loading.value = false
  }
}

async function testProxy(id: number) {
  try {
    await http.post('/api/admin/api/upstream-proxies/' + id + '/test')
    await load()
  } catch (error) { ElMessage.error(getHttpErrorMessage(error, '代理探测失败')) }
}

async function publish() {
  publishing.value = true
  try {
    await http.post('/api/admin/api/announcements', announcement)
    ElMessage.success('公告已发布')
    announcement.title = ''
    announcement.content = ''
  } catch (error) { ElMessage.error(getHttpErrorMessage(error, '公告发布失败')) }
  finally { publishing.value = false }
}

async function requestBackup() {
  requestingBackup.value = true
  try {
    await http.post('/api/admin/api/backups')
    ElMessage.success('备份请求已登记')
    await load()
  } catch (error) { ElMessage.error(getHttpErrorMessage(error, '备份登记失败')) }
  finally { requestingBackup.value = false }
}

onMounted(load)
</script>

<style scoped>
.operations-page { display: grid; gap: 18px; min-width: 0; }
.operations-page > .el-tabs { min-width: 0; }
.ops-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 12px; margin-bottom: 18px; }
.ops-grid article { padding: 16px; border: 1px solid var(--lnx-line); border-radius: var(--lnx-radius-card); background: var(--lnx-surface-soft); }
.ops-grid span { display: block; color: var(--lnx-text-muted); font-size: 12px; }
.ops-grid strong { display: block; margin-top: 6px; font-family: var(--lnx-font-mono); font-size: 24px; }
.announcement { display: grid; gap: 12px; max-width: 720px; margin: 12px 0 26px; }
.announcement .el-button { justify-self: start; }
.backup-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 12px; }
.backup-header h2 { margin: 0; font-size: 18px; }
@media (max-width: 760px) {
  .ops-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
</style>
