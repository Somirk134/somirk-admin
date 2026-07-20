import { writeFileSync } from 'fs'
const root = 'E:/code/Somirk-Admin/platform-web/src/views'

writeFileSync(`${root}/system/FileConfigView.vue`, `<script setup lang="ts">
import { h, onMounted, ref } from 'vue'
import { NButton, NCard, NDataTable, NForm, NFormItem, NInput, NModal, NSelect, NSpace, NTag, useMessage } from 'naive-ui'
import type { DataTableColumns } from 'naive-ui'
import PageShell from '@/components/PageShell.vue'
import { fileConfigApi, type FileConfigItem } from '@/api/integration'
import { usePermissionStore } from '@/stores/permission'

const message = useMessage()
const permission = usePermissionStore()
const rows = ref<FileConfigItem[]>([])
const showModal = ref(false)
const editingId = ref<string | null>(null)
const form = ref({ name: '', storageType: 'local', endpoint: '', bucket: '', accessKey: '', secretKey: '', region: '', domain: '', remark: '' })
const storageOptions = [
  { label: '本地', value: 'local' }, { label: 'MinIO', value: 'minio' }, { label: '阿里云 OSS', value: 'aliyun' }, { label: '腾讯云 COS', value: 'tencent' }
]
const columns: DataTableColumns<FileConfigItem> = [
  { title: '名称', key: 'name' },
  { title: '类型', key: 'storageType' },
  { title: '主配置', key: 'master', render: row => h(NTag, { size: 'small', type: row.master ? 'success' : 'default' }, { default: () => row.master ? '是' : '否' }) },
  { title: '操作', key: 'actions', render: row => h(NSpace, null, { default: () => [
    permission.can('system:fileconfig:edit') ? h(NButton, { size: 'small', onClick: () => setMaster(row.id) }, { default: () => '设为主配置' }) : null,
    h(NButton, { size: 'small', onClick: () => test(row.id) }, { default: () => '测试' })
  ].filter(Boolean) }) }
]
async function load() { rows.value = await fileConfigApi.list() }
function openCreate() { editingId.value = null; form.value = { name: '', storageType: 'local', endpoint: '', bucket: '', accessKey: '', secretKey: '', region: '', domain: '', remark: '' }; showModal.value = true }
async function save() {
  if (editingId.value) await fileConfigApi.update(editingId.value, form.value)
  else await fileConfigApi.create(form.value)
  message.success('保存成功'); showModal.value = false; await load()
}
async function setMaster(id: string) { await fileConfigApi.setMaster(id); message.success('已设为主配置'); await load() }
async function test(id: string) { const res = await fileConfigApi.test(id); message.success(res.message) }
onMounted(load)
</script>
<template>
  <PageShell title="存储配置" subtitle="管理多套对象存储配置并设置主配置。">
    <template #extra><NButton v-if="permission.can('system:fileconfig:edit')" type="primary" @click="openCreate">新增配置</NButton></template>
    <NCard :bordered="false"><NDataTable :columns="columns" :data="rows" /></NCard>
    <NModal v-model:show="showModal" preset="card" title="存储配置" style="width: 560px">
      <NForm label-placement="left" label-width="100">
        <NFormItem label="名称"><NInput v-model:value="form.name" /></NFormItem>
        <NFormItem label="类型"><NSelect v-model:value="form.storageType" :options="storageOptions" /></NFormItem>
        <NFormItem label="Endpoint"><NInput v-model:value="form.endpoint" /></NFormItem>
        <NFormItem label="Bucket"><NInput v-model:value="form.bucket" /></NFormItem>
        <NFormItem label="AccessKey"><NInput v-model:value="form.accessKey" /></NFormItem>
        <NFormItem label="SecretKey"><NInput v-model:value="form.secretKey" type="password" show-password-on="click" /></NFormItem>
      </NForm>
      <template #footer><NSpace justify="end"><NButton @click="showModal = false">取消</NButton><NButton type="primary" @click="save">保存</NButton></NSpace></template>
    </NModal>
  </PageShell>
</template>`)

writeFileSync(`${root}/system/SettingsView.vue`, `<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { NButton, NCard, NForm, NFormItem, NInput, NInputNumber, NSelect, NSpace, NSwitch, NTabPane, NTabs, useMessage } from 'naive-ui'
import PageShell from '@/components/PageShell.vue'
import { configGroupApi } from '@/api/integration'
import { useSiteStore } from '@/stores/site'

const message = useMessage()
const site = useSiteStore()
const groups = ref<Array<{ groupCode: string; groupName: string }>>([])
const activeTab = ref('system')
const saving = ref(false)
const configs = reactive<Record<string, any>>({
  system: { siteName: '', siteDescription: '', siteLogo: '', copyright: '', icp: '', watermarkEnabled: false },
  register: { enabled: true, verifyEmail: false, verifyPhone: false, defaultRole: 'user', needAudit: false },
  login: { captchaEnabled: true, captchaType: 'image', maxRetryCount: 5, lockTime: 30, rememberMe: true },
  password: { minLength: 6, maxLength: 20, requireNumber: true, requireSpecial: false, expireDays: 0 },
  email: { enabled: false, host: '', port: 465, username: '', password: '', fromName: '', ssl: true },
  sms: { enabled: false, provider: 'aliyun', accessKeyId: '', accessKeySecret: '', signName: '', templateVerifyCode: '' },
  storage: { provider: 'local', maxSize: 10, allowTypes: 'jpg,png,pdf', minioEndpoint: '', minioBucket: '' },
  push: { dingtalk: { tokenId: '' }, feishu: { tokenId: '' }, wechat_work: { tokenId: '' } },
  thirdParty: { wechat: { enabled: false, appId: '' }, alipay: { enabled: false, appId: '' }, github: { enabled: false, clientId: '' } },
  payment: { wechatPay: { enabled: false, mchId: '' }, alipay: { enabled: false, appId: '' } },
  security: { encryptEnabled: false, encryptScope: 'partial', encryptPublicKey: '', encryptPrivateKey: '', sessionTimeout: 86400, concurrentLogin: true }
})
const testEmail = ref('')
const testPhone = ref('')

async function loadGroups() {
  groups.value = await configGroupApi.list()
  if (groups.value.length) activeTab.value = groups.value[0].groupCode
  await loadTab(activeTab.value)
}

async function loadTab(code: string) {
  const group = await configGroupApi.get(code)
  configs[code] = { ...configs[code], ...JSON.parse(group.configValue || '{}') }
}

async function handleTabChange(code: string) { await loadTab(code) }

async function handleSave() {
  saving.value = true
  try {
    await configGroupApi.save(activeTab.value, configs[activeTab.value])
    if (activeTab.value === 'system') site.applySystemConfig(configs.system)
    message.success('保存成功')
  } finally { saving.value = false }
}

async function handleRefresh() {
  await configGroupApi.refresh()
  await loadTab(activeTab.value)
  message.success('缓存已刷新')
}

async function handleTestEmail() {
  if (!testEmail.value) return message.warning('请输入邮箱')
  await configGroupApi.testEmail(testEmail.value)
  message.success('测试邮件已发送（Mock）')
}

async function handleTestSms() {
  if (!testPhone.value) return message.warning('请输入手机号')
  await configGroupApi.testSms(testPhone.value)
  message.success('测试短信已发送（Mock）')
}

async function handleGenerateKeys() {
  const keys = await configGroupApi.generateKeys()
  configs.security.encryptPublicKey = keys.publicKey
  configs.security.encryptPrivateKey = keys.privateKey
  message.success('密钥已生成')
}

onMounted(loadGroups)
</script>
<template>
  <PageShell title="系统设置" subtitle="站点、登录注册、存储、短信、邮件、支付与安全策略统一配置。">
    <NCard :bordered="false">
      <NSpace style="margin-bottom: 16px">
        <NButton type="primary" :loading="saving" @click="handleSave">保存配置</NButton>
        <NButton @click="handleRefresh">刷新缓存</NButton>
      </NSpace>
      <NTabs v-model:value="activeTab" type="line" @update:value="handleTabChange">
        <NTabPane v-for="group in groups" :key="group.groupCode" :name="group.groupCode" :tab="group.groupName">
          <div class="settings-panel">
            <template v-if="group.groupCode === 'system'">
              <NForm label-placement="left" label-width="120">
                <NFormItem label="站点名称"><NInput v-model:value="configs.system.siteName" /></NFormItem>
                <NFormItem label="站点描述"><NInput v-model:value="configs.system.siteDescription" type="textarea" /></NFormItem>
                <NFormItem label="Logo URL"><NInput v-model:value="configs.system.siteLogo" /></NFormItem>
                <NFormItem label="版权信息"><NInput v-model:value="configs.system.copyright" /></NFormItem>
                <NFormItem label="ICP备案"><NInput v-model:value="configs.system.icp" /></NFormItem>
                <NFormItem label="启用水印"><NSwitch v-model:value="configs.system.watermarkEnabled" /></NFormItem>
              </NForm>
            </template>
            <template v-else-if="group.groupCode === 'register'">
              <NForm label-placement="left" label-width="120">
                <NFormItem label="开放注册"><NSwitch v-model:value="configs.register.enabled" /></NFormItem>
                <NFormItem label="邮箱验证"><NSwitch v-model:value="configs.register.verifyEmail" /></NFormItem>
                <NFormItem label="默认角色"><NInput v-model:value="configs.register.defaultRole" /></NFormItem>
              </NForm>
            </template>
            <template v-else-if="group.groupCode === 'login'">
              <NForm label-placement="left" label-width="120">
                <NFormItem label="验证码"><NSwitch v-model:value="configs.login.captchaEnabled" /></NFormItem>
                <NFormItem label="最大重试"><NInputNumber v-model:value="configs.login.maxRetryCount" :min="1" :max="10" /></NFormItem>
                <NFormItem label="记住我"><NSwitch v-model:value="configs.login.rememberMe" /></NFormItem>
              </NForm>
            </template>
            <template v-else-if="group.groupCode === 'password'">
              <NForm label-placement="left" label-width="140">
                <NFormItem label="最小长度"><NInputNumber v-model:value="configs.password.minLength" :min="4" :max="32" /></NFormItem>
                <NFormItem label="必须包含数字"><NSwitch v-model:value="configs.password.requireNumber" /></NFormItem>
              </NForm>
            </template>
            <template v-else-if="group.groupCode === 'email'">
              <NForm label-placement="left" label-width="120">
                <NFormItem label="启用邮件"><NSwitch v-model:value="configs.email.enabled" /></NFormItem>
                <NFormItem label="SMTP"><NInput v-model:value="configs.email.host" /></NFormItem>
                <NFormItem label="端口"><NInputNumber v-model:value="configs.email.port" /></NFormItem>
                <NFormItem label="用户名"><NInput v-model:value="configs.email.username" /></NFormItem>
                <NFormItem label="密码"><NInput v-model:value="configs.email.password" type="password" show-password-on="click" /></NFormItem>
                <NFormItem label="测试邮箱"><NSpace><NInput v-model:value="testEmail" style="width: 260px" /><NButton type="primary" @click="handleTestEmail">发送测试</NButton></NSpace></NFormItem>
              </NForm>
            </template>
            <template v-else-if="group.groupCode === 'sms'">
              <NForm label-placement="left" label-width="120">
                <NFormItem label="启用短信"><NSwitch v-model:value="configs.sms.enabled" /></NFormItem>
                <NFormItem label="服务商"><NSelect v-model:value="configs.sms.provider" :options="[{label:'阿里云',value:'aliyun'},{label:'腾讯云',value:'tencent'}]" /></NFormItem>
                <NFormItem label="AccessKeyId"><NInput v-model:value="configs.sms.accessKeyId" /></NFormItem>
                <NFormItem label="签名"><NInput v-model:value="configs.sms.signName" /></NFormItem>
                <NFormItem label="测试手机"><NSpace><NInput v-model:value="testPhone" style="width: 200px" /><NButton type="primary" @click="handleTestSms">发送测试</NButton></NSpace></NFormItem>
              </NForm>
            </template>
            <template v-else-if="group.groupCode === 'storage'">
              <NForm label-placement="left" label-width="140">
                <NFormItem label="存储方式"><NSelect v-model:value="configs.storage.provider" :options="[{label:'本地',value:'local'},{label:'MinIO',value:'minio'},{label:'阿里云OSS',value:'aliyun'},{label:'腾讯云COS',value:'tencent'}]" /></NFormItem>
                <NFormItem label="最大大小MB"><NInputNumber v-model:value="configs.storage.maxSize" /></NFormItem>
                <NFormItem label="MinIO Endpoint" v-if="configs.storage.provider==='minio'"><NInput v-model:value="configs.storage.minioEndpoint" /></NFormItem>
                <NFormItem label="Bucket" v-if="configs.storage.provider==='minio'"><NInput v-model:value="configs.storage.minioBucket" /></NFormItem>
              </NForm>
            </template>
            <template v-else-if="group.groupCode === 'push'">
              <NForm label-placement="left" label-width="120">
                <NFormItem label="钉钉 Webhook"><NInput v-model:value="configs.push.dingtalk.tokenId" /></NFormItem>
                <NFormItem label="飞书 Webhook"><NInput v-model:value="configs.push.feishu.tokenId" /></NFormItem>
                <NFormItem label="企微 Webhook"><NInput v-model:value="configs.push.wechat_work.tokenId" /></NFormItem>
              </NForm>
            </template>
            <template v-else-if="group.groupCode === 'thirdParty'">
              <NForm label-placement="left" label-width="120">
                <NFormItem label="微信登录"><NSwitch v-model:value="configs.thirdParty.wechat.enabled" /></NFormItem>
                <NFormItem label="微信 AppId"><NInput v-model:value="configs.thirdParty.wechat.appId" /></NFormItem>
                <NFormItem label="GitHub ClientId"><NInput v-model:value="configs.thirdParty.github.clientId" /></NFormItem>
              </NForm>
            </template>
            <template v-else-if="group.groupCode === 'payment'">
              <NForm label-placement="left" label-width="120">
                <NFormItem label="微信支付"><NSwitch v-model:value="configs.payment.wechatPay.enabled" /></NFormItem>
                <NFormItem label="商户号"><NInput v-model:value="configs.payment.wechatPay.mchId" /></NFormItem>
                <NFormItem label="支付宝"><NSwitch v-model:value="configs.payment.alipay.enabled" /></NFormItem>
                <NFormItem label="支付宝 AppId"><NInput v-model:value="configs.payment.alipay.appId" /></NFormItem>
              </NForm>
            </template>
            <template v-else-if="group.groupCode === 'security'">
              <NForm label-placement="left" label-width="140">
                <NFormItem label="接口加密"><NSwitch v-model:value="configs.security.encryptEnabled" /></NFormItem>
                <NFormItem label="会话超时(秒)"><NInputNumber v-model:value="configs.security.sessionTimeout" /></NFormItem>
                <NFormItem label="允许多端登录"><NSwitch v-model:value="configs.security.concurrentLogin" /></NFormItem>
                <NFormItem label="RSA公钥"><NInput v-model:value="configs.security.encryptPublicKey" type="textarea" :rows="2" /></NFormItem>
                <NFormItem><NButton type="primary" @click="handleGenerateKeys">生成密钥对</NButton></NFormItem>
              </NForm>
            </template>
            <template v-else-if="group.groupCode === 'emailTemplate'">
              <NForm label-placement="top">
                <NFormItem label="验证码模板"><NInput v-model:value="configs.emailTemplate.verifyCode" type="textarea" /></NFormItem>
              </NForm>
            </template>
          </div>
        </NTabPane>
      </NTabs>
    </NCard>
  </PageShell>
</template>
<style scoped>
.settings-panel { padding: 16px 0; max-width: 720px; }
</style>`)

console.log('views batch 2 ok')
