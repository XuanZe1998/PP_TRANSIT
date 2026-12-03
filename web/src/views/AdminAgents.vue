<template>
  <div class="admin-agents-page">
    <AdminPageToolbar title="代理管理" description="审核代理资料、设置订阅底价并处理提现申请。">
      <template #actions><el-button :loading="loading" @click="load">刷新</el-button></template>
    </AdminPageToolbar>
    <section class="admin-evolution" v-loading="loading">
      <h2>代理资料</h2>
      <PagedTable :data="agents" list-id="AdminAgents-1" pagination="external">
        <el-table-column prop="username" label="用户" />
        <el-table-column prop="tier_code" label="等级" />
        <el-table-column prop="status" label="状态" />
        <el-table-column prop="customer_count" label="客户" />
        <el-table-column label="操作" min-width="260">
          <template #default="{ row }">
            <el-button size="small" type="success" @click="review(row.id, 'ACTIVE')">通过</el-button>
            <el-button v-if="row.status === 'ACTIVE'" size="small" @click="pricingAgent = row">订阅底价</el-button>
            <el-button size="small" @click="review(row.id, 'SUSPENDED')">暂停</el-button>
            <el-button size="small" type="danger" @click="review(row.id, 'REJECTED')">拒绝</el-button>
          </template>
        </el-table-column>
      </PagedTable>
      <ListPagination v-model:page="agentPage.page" v-model:size="agentPage.size" :total="agentPage.total" :allow-all="false" @change="load" />
      <h2>提现审核</h2>
      <PagedTable :data="withdrawals" list-id="AdminAgents-2" pagination="external">
        <el-table-column prop="request_no" label="请求号" min-width="180" />
        <el-table-column prop="username" label="代理" />
        <el-table-column prop="amount" label="金额（账务单位）" min-width="150" />
        <el-table-column prop="destination_type" label="方式" />
        <el-table-column prop="status" label="状态" />
        <el-table-column label="操作" min-width="240">
          <template #default="{ row }">
            <el-button size="small" type="success" @click="reviewWithdrawal(row.id, 'APPROVED')">批准</el-button>
            <el-button size="small" @click="reviewWithdrawal(row.id, 'PAID')">已结算</el-button>
            <el-button size="small" type="danger" @click="reviewWithdrawal(row.id, 'REJECTED')">驳回</el-button>
          </template>
        </el-table-column>
      </PagedTable>
      <ListPagination v-model:page="withdrawalPage.page" v-model:size="withdrawalPage.size" :total="withdrawalPage.total" :allow-all="false" @change="load" />
    </section>
    <el-dialog :model-value="!!pricingAgent" :title="`代理订阅底价 · ${pricingAgent?.username || ''}`" width="min(860px, 95vw)" destroy-on-close @close="pricingAgent = null">
      <AgentSubscriptionPrices v-if="pricingAgent" :key="pricingAgent.user_id" admin :endpoint="`/api/admin/api/agents/${pricingAgent.user_id}/subscription-prices`" />
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import AdminPageToolbar from '@/components/AdminPageToolbar.vue'
import AgentSubscriptionPrices from '@/components/AgentSubscriptionPrices.vue'
import PagedTable from '@/components/PagedTable.vue'
import ListPagination from '@/components/ListPagination.vue'
import { useListPage } from '@/utils/listPage'
import http, { getHttpErrorMessage } from '@/utils/http'

const agents = ref([])
const withdrawals = ref([])
const pricingAgent = ref<{ user_id: number; username: string } | null>(null)
const agentPage = useListPage('AdminAgents-1')
const withdrawalPage = useListPage('AdminAgents-2')
const loading = ref(false)
let version = 0

async function load() {
  const current = ++version
  loading.value = true
  try {
    const [profiles, requests] = await Promise.all([
      http.get('/api/admin/api/agents', { params: { listPage: true, page: agentPage.page, size: agentPage.size } }),
      http.get('/api/admin/api/agents/withdrawals', { params: { listPage: true, page: withdrawalPage.page, size: withdrawalPage.size } })
    ])
    if (current !== version) return
    agents.value = profiles.data.items
    agentPage.total = profiles.data.total
    withdrawals.value = requests.data.items
    withdrawalPage.total = requests.data.total
  } catch (error) {
    if (current === version) ElMessage.error(getHttpErrorMessage(error, '数据加载失败'))
  } finally {
    if (current === version) loading.value = false
  }
}

async function review(id: number, status: string) {
  try {
    await http.post('/api/admin/api/agents/' + id + '/review', { status, tierCode: 'BASIC' })
    ElMessage.success('代理状态已更新')
    await load()
  } catch (error) { ElMessage.error(getHttpErrorMessage(error, '代理审核失败')) }
}

async function reviewWithdrawal(id: number, status: string) {
  try {
    await http.post('/api/admin/api/agents/withdrawals/' + id + '/review', { status, note: '后台人工审核' })
    ElMessage.success('提现状态已更新')
    await load()
  } catch (error) { ElMessage.error(getHttpErrorMessage(error, '提现审核失败')) }
}

onMounted(load)
</script>

<style scoped>
.admin-agents-page { display: grid; gap: 18px; min-width: 0; }
.admin-evolution { min-width: 0; }
h2 { font-size: 18px; margin: 20px 0 12px; }
h2:first-child { margin-top: 0; }
</style>
