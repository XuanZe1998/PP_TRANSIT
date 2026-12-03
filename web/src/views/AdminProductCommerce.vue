<template>
  <section class="commerce-admin">
    <div class="panel-title"><h3>商品与履约配置</h3><el-select v-model="selectedId" placeholder="选择当前页服务" style="width:320px" @change="selectService"><el-option v-for="item in services" :key="item.id" :label="item.name" :value="item.id" /></el-select></div>
    <ListPagination v-model:page="servicePage" v-model:size="serviceSize" :total="serviceTotal" :allow-all="false" @change="loadServices" />
    <el-form v-if="form" label-position="top" class="panel">
      <el-form-item label="发货形式"><el-radio-group v-model="form.fulfillmentMode" :disabled="form.productType === 'CARD_KEY'"><el-radio value="AUTOMATIC_DELIVERY">自动发货</el-radio><el-radio value="MANUAL_PROCESSING">人工处理</el-radio></el-radio-group><span v-if="form.productType === 'CARD_KEY'" class="security-hint">卡密服务强制使用自动发货。</span></el-form-item>
      <el-form-item label="单次限购"><el-input-number v-model="form.maxPurchaseQuantity" :min="1" :max="1000" /></el-form-item>
      <el-form-item v-if="form.fulfillmentMode === 'MANUAL_PROCESSING'" label="人工库存（留空为不限库存）"><el-input-number v-model="form.manualStock" :min="0" clearable /></el-form-item>
      <el-form-item label="购买提示"><el-input v-model="form.purchasePrompt" type="textarea" :rows="2" maxlength="1000" /></el-form-item>
      <el-form-item label="阶梯单价"><el-input v-model="form.wholesaleTiersJson" type="textarea" :rows="3" placeholder='[{"minQuantity":5,"unitPriceCents":900}]' /></el-form-item>
      <el-form-item label="自定义下单字段"><el-input v-model="form.inputSchemaJson" type="textarea" :rows="3" placeholder='[{"key":"account","label":"账号","required":true,"maxLength":200}]' /></el-form-item>
      <el-button type="primary" :loading="saving" @click="saveConfig">保存商品配置</el-button>
    </el-form>
    <ServiceInventoryManager v-if="form?.fulfillmentMode === 'AUTOMATIC_DELIVERY'" :service="form" @order="viewOrder" @orders="viewOrders" />
    <section class="panel"><div class="panel-title"><h3>优惠码</h3><el-button type="primary" @click="openCoupon()">新增</el-button></div>
      <PagedTable :data="coupons" list-id="AdminProductCommerce-2" pagination="external"><el-table-column prop="code" label="代码" /><el-table-column label="固定优惠"><template #default="{ row }">{{ (row.discountCents / 100).toFixed(2) }}</template></el-table-column><el-table-column prop="remainingUses" label="剩余次数" /><el-table-column label="状态"><template #default="{ row }">{{ row.enabled ? '启用' : '停用' }}</template></el-table-column><el-table-column label="操作"><template #default="{ row }"><el-button link @click="openCoupon(row)">编辑</el-button><el-button link type="danger" :disabled="!row.enabled || disablingCoupon !== null" :loading="disablingCoupon === row.id" @click="disableCoupon(row)">停用</el-button></template></el-table-column></PagedTable>
      <ListPagination v-if="couponTotal > 0" v-model:page="couponPage" v-model:size="couponSize" :total="couponTotal" :allow-all="false" @change="loadCoupons" />
    </section>
    <el-dialog v-model="couponVisible" title="优惠码" width="560px"><el-form label-position="top"><el-form-item label="代码"><el-input v-model="couponForm.code" /></el-form-item><el-form-item label="固定优惠金额"><el-input-number v-model="couponForm.discount" :min="0" :precision="2" /></el-form-item><el-form-item label="剩余次数"><el-input-number v-model="couponForm.remainingUses" :min="0" /></el-form-item><el-form-item label="适用服务"><el-select v-model="couponForm.serviceIds" multiple style="width:100%"><el-option v-for="item in services" :key="item.id" :label="item.name" :value="item.id" /></el-select></el-form-item><el-form-item label="启用"><el-switch v-model="couponForm.enabled" /></el-form-item></el-form><template #footer><el-button @click="couponVisible=false">取消</el-button><el-button type="primary" @click="saveCoupon">保存</el-button></template></el-dialog>
  </section>
</template>
<script setup lang="ts">
import PagedTable from '@/components/PagedTable.vue'
import ListPagination from '@/components/ListPagination.vue'
import ServiceInventoryManager from '@/components/ServiceInventoryManager.vue'
import { useRouter } from 'vue-router'
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http, { getHttpErrorMessage } from '@/utils/http'
type ProductService = Record<string, any> & { id:number; name:string }
type Coupon = { id?:number; code:string; discountCents:number; remainingUses:number; enabled:boolean; serviceIds:number[] }
const services=ref<ProductService[]>([]), form=ref<ProductService|null>(null), coupons=ref<Coupon[]>([])
const selectedId=ref<number>(), saving=ref(false), couponVisible=ref(false)
const servicePage=ref(1),serviceSize=ref(10),serviceTotal=ref(0)
const couponPage=ref(1),couponSize=ref(10),couponTotal=ref(0)
const couponForm=reactive({id:undefined as number|undefined,code:'',discount:0,remainingUses:1,enabled:true,serviceIds:[] as number[]})
async function load(){await Promise.all([loadServices(),loadCoupons()])}
async function loadServices(){const s=await http.get('/api/admin/api/other-services',{params:{listPage:true,page:servicePage.value,size:serviceSize.value}});services.value=s.data?.items||[];serviceTotal.value=Number(s.data?.total||0);if(selectedId.value&&!services.value.some(item=>item.id===selectedId.value)){selectedId.value=undefined;form.value=null}}
async function loadCoupons(){const c=await http.get('/api/service-orders/admin/coupons',{params:{listPage:true,page:couponPage.value,size:couponSize.value}});coupons.value=c.data?.items||[];couponTotal.value=Number(c.data?.total||0)}
async function selectService(){const source=services.value.find(x=>x.id===selectedId.value);form.value=source?{...source,fulfillmentMode:source.fulfillmentMode||'MANUAL_PROCESSING',maxPurchaseQuantity:source.maxPurchaseQuantity||1,wholesaleTiersJson:source.wholesaleTiersJson||'[]',inputSchemaJson:source.inputSchemaJson||'[]'}:null}
async function saveConfig(){if(!form.value)return;saving.value=true;try{await http.put(`/api/admin/api/other-services/${form.value.id}`,form.value);ElMessage.success('商品配置已保存');await load();await selectService()}catch(e){ElMessage.error(getHttpErrorMessage(e,'保存失败'))}finally{saving.value=false}}
const router = useRouter()
function viewOrder(id: number) { router.replace({ query: { tab: 'orders', orderId: String(id) } }) }
function viewOrders(id: number) { router.replace({ query: { tab: 'orders', serviceId: String(id) } }) }
function openCoupon(c?:Coupon){Object.assign(couponForm,c?{...c,discount:c.discountCents/100}:{id:undefined,code:'',discount:0,remainingUses:1,enabled:true,serviceIds:[]});couponVisible.value=true}
async function saveCoupon(){const p={code:couponForm.code,discountCents:Math.round(couponForm.discount*100),remainingUses:couponForm.remainingUses,enabled:couponForm.enabled,serviceIds:couponForm.serviceIds};if(couponForm.id)await http.put(`/api/service-orders/admin/coupons/${couponForm.id}`,p);else await http.post('/api/service-orders/admin/coupons',p);couponVisible.value=false;await loadCoupons()}
const disablingCoupon = ref<number | null>(null)
async function disableCoupon(coupon: {id: number; code: string}) {
  if (disablingCoupon.value !== null) return
  disablingCoupon.value = coupon.id
  try {
    await ElMessageBox.confirm(coupon.code, '确认停用优惠券', { type: 'warning' })
    await http.delete('/api/service-orders/admin/coupons/' + coupon.id)
    ElMessage.success('优惠券已停用')
    await loadCoupons()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(getHttpErrorMessage(error))
  } finally {
    disablingCoupon.value = null
  }
}
onMounted(()=>load().catch(e=>ElMessage.error(getHttpErrorMessage(e,'商品能力加载失败'))))
</script>
<style scoped>.commerce-admin{display:grid;gap:18px;margin-top:24px}.panel{padding:18px;border:1px solid var(--lnx-line);border-radius:10px}.inventory-panel{display:grid;gap:12px}.panel-title,.inventory-import-actions{display:flex;align-items:center;justify-content:space-between;gap:16px}.inventory-import-actions span,.security-hint{color:var(--lnx-text-muted);font-size:12px}.security-hint{display:block;margin-top:6px}</style>
