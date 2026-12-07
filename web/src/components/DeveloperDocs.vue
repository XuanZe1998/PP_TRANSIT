<template>
  <section class="developer-docs">
    <header><div><p class="eyebrow">INTEGRATION CENTER</p><h2>多客户端接入中心</h2><p>同一个授权全部模型的 API Key 可调用所有可见模型；每次请求通过 <code>model</code> 选择模型。</p></div></header>
    <div class="docs-config-grid">
      <label><span>客户端</span><el-select v-model="clientId" filterable><el-option v-for="item in clients" :key="item.id" :label="item.name" :value="item.id" /></el-select></label>
      <label><span>操作系统</span><el-select v-model="os"><el-option label="Windows" value="windows"/><el-option label="macOS / Linux" value="unix"/></el-select></label>
      <label><span>API Key</span><el-input v-model="apiKey" show-password placeholder="sk-…" /></label>
      <label><span>模型 ID</span><el-input v-model="model" placeholder="例如 claude-opus-4-8" /></label>
    </div>
    <el-alert :title="selected?.note || '请选择客户端'" type="info" :closable="false" show-icon />
    <div class="docs-endpoints">
      <div v-for="ep in endpointItems" :key="ep.key" class="docs-endpoint-item">
        <div class="docs-endpoint-head">
          <span>{{ ep.label }}</span>
          <button type="button" class="docs-mini-copy" :class="{ copied: copiedKey === ep.key }" @click="copyValue(ep.value, ep.key, ep.label)">
            {{ copiedKey === ep.key ? '已复制' : '复制' }}
          </button>
        </div>
        <code>{{ ep.value }}</code>
      </div>
    </div>
    <div class="docs-code-head">
      <strong>可直接使用的配置</strong>
      <el-button size="small" :type="copiedKey === 'snippet' ? 'success' : 'default'" @click="copy">{{ copiedKey === 'snippet' ? '已复制' : '复制' }}</el-button>
    </div>
    <pre><code>{{ generated }}</code></pre>
    <div class="docs-checklist"><b>连通检查</b><ol><li>先请求 <code>GET {{ baseUrl }}/models</code> 确认 Key 和模型权限。</li><li>再用所选模型发送最小 Chat Completions 请求。</li><li>若客户端要求“完整端点”，填写 <code>{{ baseUrl }}/chat/completions</code>；要求 Base URL 时只填 <code>{{ baseUrl }}</code>。</li></ol></div>
  </section>
</template>
<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import http from '@/utils/http'
type Client={id:string;name:string;protocol:string;note:string}
const fallbackClients:Client[]=[
  {id:'curl',name:'curl / HTTP',protocol:'OPENAI',note:'使用完整 /v1/chat/completions 端点。'},
  {id:'python',name:'Python OpenAI SDK',protocol:'OPENAI',note:'base_url 填写以 /v1 结尾的地址。'},
  {id:'javascript',name:'JavaScript OpenAI SDK',protocol:'OPENAI',note:'baseURL 填写以 /v1 结尾的地址。'},
  {id:'workbuddy',name:'WorkBuddy',protocol:'OPENAI',note:'选择 OpenAI 兼容服务，填写 Base URL、Key 和模型 ID。'},
  {id:'teleagent',name:'TeleAgent',protocol:'OPENAI',note:'配置自定义 OpenAI 兼容模型服务。'},
  {id:'qclaw',name:'QClaw 小龙虾',protocol:'OPENAI',note:'Provider 选择 OpenAI 兼容。'},
  {id:'openclaw',name:'OpenClaw',protocol:'OPENAI',note:'Provider 选择 OpenAI 兼容。'},
  {id:'ccswitch',name:'CC Switch',protocol:'OPENAI_OR_ANTHROPIC',note:'按目标客户端协议配置统一网关。'},
  {id:'trae',name:'TRAE',protocol:'OPENAI',note:'添加自定义 OpenAI 兼容模型。'},
  {id:'opencode',name:'OpenCode',protocol:'OPENAI',note:'provider.baseURL 填写以 /v1 结尾的地址。'},
  {id:'cherry-studio',name:'Cherry Studio',protocol:'OPENAI',note:'API 主机地址填写以 /v1 结尾的地址。'},
  {id:'claude-code',name:'Claude Code',protocol:'ANTHROPIC',note:'仅在模型开放 Anthropic 兼容协议时使用。'},
  {id:'codex',name:'Codex',protocol:'OPENAI',note:'配置 OpenAI 兼容 Base URL、API Key 和模型 ID。'}
]
const configured=String(import.meta.env.VITE_API_BASE_URL||'').replace(/\/$/,'')
const baseUrl=ref(`${configured||window.location.origin}/v1`),clients=ref<Client[]>([]),clientId=ref('curl'),os=ref('windows'),apiKey=ref('YOUR_API_KEY'),model=ref('YOUR_MODEL_ID')
const copiedKey=ref('')
let copiedTimer:number|undefined
const selected=computed(()=>clients.value.find(item=>item.id===clientId.value))
const anthropicBase=computed(()=>baseUrl.value.replace(/\/v1$/,''))
const endpointItems=computed(()=>[
  {key:'openai-base',label:'OpenAI SDK Base URL',value:baseUrl.value},
  {key:'anthropic-base',label:'Anthropic SDK Base URL',value:anthropicBase.value},
  {key:'openai-chat',label:'OpenAI Chat Completions',value:`${baseUrl.value}/chat/completions`},
  {key:'anthropic-messages',label:'Anthropic Messages',value:`${anthropicBase.value}/v1/messages`}
])
const generated=computed(()=>{
  if(selected.value?.protocol==='ANTHROPIC'||clientId.value==='claude-code')return `from anthropic import Anthropic\n\nclient = Anthropic(api_key="${apiKey.value}", base_url="${anthropicBase.value}")\nmessage = client.messages.create(model="${model.value}", max_tokens=1024, messages=[{"role":"user","content":"Hello"}])`
  if(clientId.value==='python')return `from openai import OpenAI\n\nclient = OpenAI(api_key="${apiKey.value}", base_url="${baseUrl.value}")\nresponse = client.chat.completions.create(model="${model.value}", messages=[{"role":"user","content":"Hello"}])`
  if(clientId.value==='javascript')return `import OpenAI from "openai";\n\nconst client = new OpenAI({ apiKey: "${apiKey.value}", baseURL: "${baseUrl.value}" });\nawait client.chat.completions.create({ model: "${model.value}", messages: [{ role: "user", content: "Hello" }] });`
  if(clientId.value==='curl')return `curl ${os.value==='windows'?'^':'\\'}\n  -H "Authorization: Bearer ${apiKey.value}" ${os.value==='windows'?'^':'\\'}\n  -H "Content-Type: application/json" ${os.value==='windows'?'^':'\\'}\n  -d '${JSON.stringify({model:model.value,messages:[{role:'user',content:'Hello'}]})}' ${baseUrl.value}/chat/completions`
  return `Client: ${selected.value?.name||clientId.value}\nProtocol: ${selected.value?.protocol||'OPENAI'}\nBase URL: ${baseUrl.value}\nAPI Key: ${apiKey.value}\nModel: ${model.value}\n\n${selected.value?.note||''}`
})
async function load(){clients.value=fallbackClients;try{const r=await http.get('/api/platform/user/docs');baseUrl.value=r.data?.baseUrl||baseUrl.value;clients.value=r.data?.clients?.length?r.data.clients:fallbackClients}catch{clients.value=fallbackClients}}
async function copyValue(text:string,key:string,label?:string) {
  try {
    await navigator.clipboard.writeText(text)
    copiedKey.value=key
    if(copiedTimer)window.clearTimeout(copiedTimer)
    copiedTimer=window.setTimeout(()=>{if(copiedKey.value===key)copiedKey.value=''},1800)
    ElMessage.success(label?`${label} 已复制`:'配置已复制')
  } catch {
    ElMessage.error('复制失败')
  }
}
async function copy() { await copyValue(generated.value,'snippet') }
onMounted(load)
</script>
<style scoped>
.developer-docs {
  position: relative;
  overflow: hidden;
  display: grid;
  min-width: 0;
  gap: 20px;
  margin-bottom: 48px;
  padding: 28px;
  border: 1px solid var(--sp-border, var(--lnx-line));
  border-radius: var(--sp-radius-card, 14px);
  background: var(--sp-glass, var(--lnx-surface));
  backdrop-filter: blur(16px);
  box-shadow: var(--sp-shadow, var(--lnx-shadow-card));
}

.developer-docs.site-section {
  width: min(1400px, calc(100% - 48px));
}

.developer-docs::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 3px;
  background: var(--sp-accent-gradient, linear-gradient(90deg, #06b6d4, #2563eb));
}

.developer-docs > * {
  min-width: 0;
}

.developer-docs .eyebrow {
  margin: 0 0 6px;
  color: var(--lnx-brand-600);
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.12em;
}

.developer-docs header h2 {
  margin: 0 0 8px;
  font-size: 22px;
  font-weight: 700;
  letter-spacing: -0.02em;
  color: var(--lnx-text);
}

.developer-docs header p {
  margin: 0;
  color: var(--lnx-text-muted);
  font-size: 14px;
  line-height: 1.65;
}

.developer-docs header code,
.docs-checklist code {
  padding: 1px 6px;
  border: 1px solid var(--lnx-line);
  border-radius: 4px;
  background: var(--lnx-surface-soft);
  color: var(--lnx-text);
  font-size: 12px;
}

.docs-config-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}

.docs-config-grid label {
  display: grid;
  min-width: 0;
  gap: 6px;
}

.docs-config-grid label > span,
.docs-endpoints span {
  color: var(--lnx-text-muted);
  font-size: 12px;
  font-weight: 600;
}

.docs-endpoints {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.docs-endpoint-item {
  display: grid;
  min-width: 0;
  gap: 6px;
  padding: 12px 14px;
  border: 1px solid var(--lnx-line);
  border-radius: var(--lnx-radius-card);
  background: var(--lnx-surface-soft);
}

.docs-endpoint-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.docs-mini-copy {
  padding: 2px 9px;
  border: 1px solid var(--lnx-line);
  border-radius: var(--lnx-radius-control);
  background: var(--lnx-surface);
  color: var(--lnx-text-regular);
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
}

.docs-mini-copy:hover {
  border-color: var(--lnx-line-strong);
  color: var(--lnx-text);
}

.docs-mini-copy.copied {
  border-color: var(--lnx-success);
  background: var(--lnx-success-surface);
  color: var(--lnx-success);
}

.docs-endpoints code {
  overflow: auto;
  color: var(--lnx-brand-700);
  font-size: 13px;
  white-space: nowrap;
}

.docs-code-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.docs-code-head strong {
  color: var(--lnx-text);
  font-size: 14px;
}

.developer-docs > pre {
  max-width: 100%;
  overflow: auto;
  margin: 0;
  padding: 18px 20px;
  border: 1px solid var(--lnx-code-line);
  border-radius: var(--lnx-radius-card);
  background: var(--lnx-code-bg);
  color: var(--lnx-code-text);
  font-size: 13px;
  line-height: 1.7;
}

.developer-docs > pre code {
  color: var(--lnx-code-text);
  background: transparent;
}

.docs-checklist {
  min-width: 0;
  padding: 16px 18px;
  border: 1px solid var(--lnx-line);
  border-radius: var(--lnx-radius-card);
  background: var(--lnx-surface-soft);
  color: var(--lnx-text-regular);
  font-size: 13px;
  line-height: 1.75;
}

.docs-checklist b {
  color: var(--lnx-text);
  font-size: 13px;
}

.docs-checklist ol,
.docs-checklist li {
  min-width: 0;
}

.docs-checklist ol {
  margin: 8px 0 0;
  padding-left: 20px;
}

.docs-checklist code {
  overflow-wrap: anywhere;
  word-break: break-all;
}

@media (max-width: 680px) {
  .docs-config-grid,
  .docs-endpoints {
    grid-template-columns: 1fr;
  }

  .developer-docs {
    padding: 18px;
  }
}
</style>
