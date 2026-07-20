<script setup lang="ts">
import { computed, h, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import {
  NAlert,
  NButton,
  NCard,
  NCollapse,
  NCollapseItem,
  NDataTable,
  NDivider,
  NEmpty,
  NForm,
  NFormItem,
  NIcon,
  NInput,
  NInputGroup,
  NInputNumber,
  NModal,
  NRadio,
  NRadioGroup,
  NSelect,
  NSlider,
  NSpace,
  NSwitch,
  NTabPane,
  NTabs,
  NTable,
  NTag,
  NUpload,
  useMessage,
  type UploadCustomRequestOptions
} from 'naive-ui'
import { CloseOutline, ImageOutline } from '@vicons/ionicons5'
import PageShell from '@/components/PageShell.vue'
import ConfigView from '@/views/system/ConfigView.vue'
import FileConfigView from '@/views/system/FileConfigView.vue'
import { configGroupApi } from '@/api/integration'
import { createDefaultConfigs, type SettingsConfigs } from '@/utils/config-defaults'
import { useSiteStore } from '@/stores/site'

const EMBEDDED_TABS = new Set(['bizParams', 'fileProfiles'])
const EXCLUDED_GROUPS = new Set(['wechatMiniProgram', 'wechatMp'])

const message = useMessage()
const route = useRoute()
const site = useSiteStore()

const groups = ref<Array<{ groupCode: string; groupName: string }>>([])
const activeTab = ref('system')
const activePushTab = ref('dingtalk')
const saving = ref(false)
const configs = reactive(createDefaultConfigs())

const captchaTypeOptions = [
  { label: '图片验证码', value: 'image' },
  { label: '滑块验证码', value: 'slider' },
  { label: '短信验证码', value: 'sms' }
]

const watermarkTypeOptions = [
  { label: '用户名', value: 'username' },
  { label: '用户名+时间', value: 'username_time' },
  { label: '站点名称', value: 'sitename' },
  { label: '自定义文本', value: 'custom' }
]

const smsProviderOptions = [
  { label: '阿里云', value: 'aliyun' },
  { label: '腾讯云', value: 'tencent' },
  { label: '七牛云', value: 'qiniu' }
]

const storageProviderOptions = [
  { label: '本地存储', value: 'local' },
  { label: 'MinIO', value: 'minio' },
  { label: '阿里云OSS', value: 'aliyun' },
  { label: '腾讯云COS', value: 'tencent' },
  { label: 'RustFS', value: 'rustfs' }
]

const alipayGatewayOptions = [
  { label: '正式环境', value: 'https://openapi.alipay.com/gateway.do' },
  { label: '沙箱环境', value: 'https://openapi-sandbox.dl.alipaydev.com/gateway.do' }
]

const tokenStyleOptions = [
  { label: 'UUID 风格', value: 'uuid' },
  { label: '简洁 UUID（无下划线）', value: 'simple-uuid' },
  { label: '随机32位字符串', value: 'random-32' },
  { label: '随机64位字符串', value: 'random-64' },
  { label: '随机128位字符串', value: 'random-128' },
  { label: 'tik 风格', value: 'tik' }
]

const emailTesting = ref(false)
const testEmailAddress = ref('')
const smsTesting = ref(false)
const testSmsPhone = ref('')
const recentSmsLogs = ref<Array<{ id: string; phone: string; content: string; status: number; createTime: string }>>([])
const showSmsLogsModal = ref(false)
const generatingKeys = ref(false)
const paymentTesting = ref(false)
const showPaymentModal = ref(false)
const paymentResult = ref({ type: '', orderNo: '', qrcode: '', payUrl: '' })

const isGroupTab = computed(() => !EMBEDDED_TABS.has(activeTab.value))

const smsLogsColumns = [
  { title: '手机号', key: 'phone', width: 130 },
  { title: '验证码', key: 'content', width: 100 },
  {
    title: '状态',
    key: 'status',
    width: 80,
    render: (row: { status: number }) => {
      const map: Record<number, { text: string; type: 'success' | 'error' | 'warning' }> = {
        1: { text: '成功', type: 'success' },
        2: { text: '失败', type: 'error' },
        0: { text: '发送中', type: 'warning' }
      }
      const status = map[row.status] ?? { text: '未知', type: 'warning' as const }
      return h(NTag, { size: 'small', type: status.type }, { default: () => status.text })
    }
  },
  { title: '发送时间', key: 'createTime', width: 170 }
]

function formatDuration(seconds: number): string {
  if (seconds <= 0) return '永不过期'
  const days = Math.floor(seconds / 86400)
  const hours = Math.floor((seconds % 86400) / 3600)
  const mins = Math.floor((seconds % 3600) / 60)
  const parts: string[] = []
  if (days > 0) parts.push(`${days}天`)
  if (hours > 0) parts.push(`${hours}小时`)
  if (mins > 0 && days === 0) parts.push(`${mins}分钟`)
  return parts.join('') || `${seconds}秒`
}

function deepMergeReactive(target: Record<string, unknown>, source: Record<string, unknown>): void {
  for (const key in source) {
    const value = source[key]
    if (value !== null && typeof value === 'object' && !Array.isArray(value)) {
      if (!target[key] || typeof target[key] !== 'object') {
        target[key] = {}
      }
      deepMergeReactive(target[key] as Record<string, unknown>, value as Record<string, unknown>)
    } else {
      target[key] = value
    }
  }
}

async function loadTab(code: string) {
  const defaults = createDefaultConfigs()
  const key = code as keyof SettingsConfigs
  if (key in defaults) {
    Object.assign(configs[key], structuredClone(defaults[key]))
  }
  const group = await configGroupApi.get(code)
  if (group.configValue) {
    deepMergeReactive(configs[key] as Record<string, unknown>, JSON.parse(group.configValue))
  }
}

async function loadGroups() {
  const all = await configGroupApi.list()
  groups.value = all.filter(group => !EXCLUDED_GROUPS.has(group.groupCode))
  const queryTab = typeof route.query.tab === 'string' ? route.query.tab : ''
  if (queryTab && (EMBEDDED_TABS.has(queryTab) || groups.value.some(group => group.groupCode === queryTab))) {
    activeTab.value = queryTab
  } else if (groups.value.length) {
    activeTab.value = groups.value[0].groupCode
  }
  if (!EMBEDDED_TABS.has(activeTab.value)) {
    await loadTab(activeTab.value)
  }
}

async function handleTabChange(code: string) {
  if (!EMBEDDED_TABS.has(code)) {
    await loadTab(code)
  }
  if (code === 'sms') {
    await loadRecentSmsLogs()
  }
}

async function handleSave() {
  saving.value = true
  try {
    const key = activeTab.value as keyof SettingsConfigs
    await configGroupApi.save(activeTab.value, configs[key])
    if (activeTab.value === 'system') {
      site.applySystemConfig(configs.system as Record<string, unknown>)
    }
    message.success('保存成功')
  } finally {
    saving.value = false
  }
}

async function handleRefresh() {
  await configGroupApi.refresh()
  await site.loadFromConfig()
  if (!EMBEDDED_TABS.has(activeTab.value)) {
    await loadTab(activeTab.value)
  }
  message.success('缓存刷新成功')
}

function handleEncryptChange(enabled: boolean) {
  if (enabled && !configs.security.encryptPublicKey) {
    message.warning('请生成RSA密钥对后再保存配置')
  }
}

async function handleGenerateKeys() {
  generatingKeys.value = true
  try {
    const keys = await configGroupApi.generateKeys()
    configs.security.encryptPublicKey = keys.publicKey
    configs.security.encryptPrivateKey = keys.privateKey
    message.success('密钥生成成功，请点击保存配置')
  } finally {
    generatingKeys.value = false
  }
}

async function handleTestEmail() {
  if (!testEmailAddress.value) return message.warning('请输入收件人邮箱')
  const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
  if (!emailRegex.test(testEmailAddress.value)) return message.warning('请输入正确的邮箱格式')
  emailTesting.value = true
  try {
    await configGroupApi.testEmail(testEmailAddress.value)
    message.success('测试邮件发送成功，请查收')
  } finally {
    emailTesting.value = false
  }
}

async function loadRecentSmsLogs() {
  try {
    recentSmsLogs.value = await configGroupApi.recentSmsLogs()
  } catch {
    // ignore
  }
}

async function handleTestSms() {
  if (!testSmsPhone.value) return message.warning('请输入手机号')
  const phoneRegex = /^1[3-9]\d{9}$/
  if (!phoneRegex.test(testSmsPhone.value)) return message.warning('请输入正确的手机号格式')
  smsTesting.value = true
  try {
    await configGroupApi.testSms(testSmsPhone.value)
    message.success('测试短信发送成功')
    await loadRecentSmsLogs()
  } finally {
    smsTesting.value = false
  }
}

function handleShowAllSmsLogs() {
  showSmsLogsModal.value = true
  loadRecentSmsLogs()
}

async function testPayment(type: 'wechat' | 'alipay') {
  paymentTesting.value = true
  try {
    const result = await configGroupApi.testPayment(type)
    paymentResult.value = {
      type,
      orderNo: result.orderNo,
      qrcode: result.qrcode || '',
      payUrl: result.payUrl || ''
    }
    showPaymentModal.value = true
  } finally {
    paymentTesting.value = false
  }
}

function handleLogoUpload(options: UploadCustomRequestOptions) {
  const { file, onFinish, onError } = options
  try {
    const uploadFile = file.file as File
    configs.system.siteLogo = URL.createObjectURL(uploadFile)
    message.success('Logo上传成功（Mock）')
    onFinish()
  } catch {
    message.error('Logo上传失败')
    onError()
  }
}

onMounted(() => {
  loadGroups()
  loadRecentSmsLogs()
})
</script>

<template>
  <PageShell title="系统配置" subtitle="站点、登录注册、存储、短信、邮件、支付与安全策略统一配置。">
    <NCard class="config-card" bordered size="small">
      <div v-if="isGroupTab" class="config-header">
        <NSpace>
          <NButton type="primary" :loading="saving" @click="handleSave">保存配置</NButton>
          <NButton @click="handleRefresh">刷新缓存</NButton>
        </NSpace>
      </div>
      <NTabs v-model:value="activeTab" type="line" animated @update:value="handleTabChange">
        <NTabPane v-for="group in groups" :key="group.groupCode" :name="group.groupCode" :tab="group.groupName">
          <div class="config-content">
            <template v-if="group.groupCode === 'system'">
              <NForm :model="configs.system" label-placement="left" label-width="120">
                <NFormItem label="站点名称">
                  <NInput v-model:value="configs.system.siteName" placeholder="请输入站点名称" />
                </NFormItem>
                <NFormItem label="站点描述">
                  <NInput v-model:value="configs.system.siteDescription" type="textarea" placeholder="请输入站点描述" />
                </NFormItem>
                <NFormItem label="站点Logo">
                  <div class="logo-upload">
                    <div v-if="configs.system.siteLogo" class="logo-preview">
                      <img :src="configs.system.siteLogo" alt="Logo" />
                      <NButton size="small" quaternary type="error" class="logo-delete" @click="configs.system.siteLogo = ''">
                        <template #icon><NIcon><CloseOutline /></NIcon></template>
                      </NButton>
                    </div>
                    <NUpload v-else :custom-request="handleLogoUpload" :show-file-list="false" accept="image/*">
                      <div class="logo-upload-trigger">
                        <NIcon size="24"><ImageOutline /></NIcon>
                        <span>点击上传Logo</span>
                      </div>
                    </NUpload>
                    <NInput v-model:value="configs.system.siteLogo" placeholder="或输入Logo地址" style="margin-top: 8px" />
                  </div>
                </NFormItem>
                <NFormItem label="版权信息">
                  <NInput v-model:value="configs.system.copyright" placeholder="请输入版权信息" />
                </NFormItem>
                <NFormItem label="ICP备案号">
                  <NInput v-model:value="configs.system.icp" placeholder="请输入ICP备案号" />
                </NFormItem>
                <NDivider />
                <NFormItem label="启用水印">
                  <NSwitch v-model:value="configs.system.watermarkEnabled" />
                  <span class="form-hint">开启后页面将显示用户名水印</span>
                </NFormItem>
                <NFormItem v-if="configs.system.watermarkEnabled" label="水印内容">
                  <NSelect v-model:value="configs.system.watermarkType" :options="watermarkTypeOptions" style="width: 200px" />
                </NFormItem>
                <NFormItem v-if="configs.system.watermarkEnabled && configs.system.watermarkType === 'custom'" label="自定义文本">
                  <NInput v-model:value="configs.system.watermarkCustomText" placeholder="请输入自定义水印文本" style="width: 300px" />
                </NFormItem>
                <NFormItem v-if="configs.system.watermarkEnabled" label="水印透明度">
                  <NSlider v-model:value="configs.system.watermarkOpacity" :min="0.01" :max="0.3" :step="0.01" style="width: 200px" />
                  <span class="form-hint" style="margin-left: 12px">{{ (configs.system.watermarkOpacity * 100).toFixed(0) }}%</span>
                </NFormItem>
              </NForm>
            </template>

            <template v-else-if="group.groupCode === 'register'">
              <NForm :model="configs.register" label-placement="left" label-width="120">
                <NFormItem label="开放注册"><NSwitch v-model:value="configs.register.enabled" /></NFormItem>
                <NFormItem label="邮箱验证"><NSwitch v-model:value="configs.register.verifyEmail" /></NFormItem>
                <NFormItem label="手机验证"><NSwitch v-model:value="configs.register.verifyPhone" /></NFormItem>
                <NFormItem label="默认角色">
                  <NInput v-model:value="configs.register.defaultRole" placeholder="请输入默认角色编码" />
                </NFormItem>
                <NFormItem label="需要审核"><NSwitch v-model:value="configs.register.needAudit" /></NFormItem>
              </NForm>
            </template>

            <template v-else-if="group.groupCode === 'login'">
              <NForm :model="configs.login" label-placement="left" label-width="120">
                <NFormItem label="验证码"><NSwitch v-model:value="configs.login.captchaEnabled" /></NFormItem>
                <NFormItem v-if="configs.login.captchaEnabled" label="验证码类型">
                  <NSelect v-model:value="configs.login.captchaType" :options="captchaTypeOptions" style="width: 200px" />
                </NFormItem>
                <NFormItem label="最大重试次数">
                  <NInputNumber v-model:value="configs.login.maxRetryCount" :min="1" :max="10" />
                </NFormItem>
                <NFormItem label="锁定时间(分钟)">
                  <NInputNumber v-model:value="configs.login.lockTime" :min="1" :max="1440" />
                </NFormItem>
                <NFormItem label="记住我"><NSwitch v-model:value="configs.login.rememberMe" /></NFormItem>
              </NForm>
            </template>

            <template v-else-if="group.groupCode === 'password'">
              <NForm :model="configs.password" label-placement="left" label-width="150">
                <NFormItem label="最小长度"><NInputNumber v-model:value="configs.password.minLength" :min="4" :max="32" /></NFormItem>
                <NFormItem label="最大长度"><NInputNumber v-model:value="configs.password.maxLength" :min="6" :max="64" /></NFormItem>
                <NFormItem label="必须包含大写字母"><NSwitch v-model:value="configs.password.requireUppercase" /></NFormItem>
                <NFormItem label="必须包含小写字母"><NSwitch v-model:value="configs.password.requireLowercase" /></NFormItem>
                <NFormItem label="必须包含数字"><NSwitch v-model:value="configs.password.requireNumber" /></NFormItem>
                <NFormItem label="必须包含特殊字符"><NSwitch v-model:value="configs.password.requireSpecial" /></NFormItem>
                <NFormItem label="密码过期天数">
                  <NInputNumber v-model:value="configs.password.expireDays" :min="0" :max="365" />
                  <span class="form-hint">0表示永不过期</span>
                </NFormItem>
              </NForm>
            </template>

            <template v-else-if="group.groupCode === 'email'">
              <NForm :model="configs.email" label-placement="left" label-width="120">
                <NFormItem label="启用邮件"><NSwitch v-model:value="configs.email.enabled" /></NFormItem>
                <NFormItem label="SMTP服务器">
                  <NInput v-model:value="configs.email.host" placeholder="如: smtp.qq.com" />
                </NFormItem>
                <NFormItem label="端口"><NInputNumber v-model:value="configs.email.port" :min="1" :max="65535" /></NFormItem>
                <NFormItem label="用户名">
                  <NInput v-model:value="configs.email.username" placeholder="发件人邮箱" />
                </NFormItem>
                <NFormItem label="密码/授权码">
                  <NInput v-model:value="configs.email.password" type="password" show-password-on="click" placeholder="邮箱密码或授权码" />
                </NFormItem>
                <NFormItem label="发件人名称">
                  <NInput v-model:value="configs.email.fromName" placeholder="显示的发件人名称" />
                </NFormItem>
                <NFormItem label="SSL加密"><NSwitch v-model:value="configs.email.ssl" /></NFormItem>
                <NDivider />
                <NFormItem label="测试邮件">
                  <NInputGroup>
                    <NInput v-model:value="testEmailAddress" placeholder="输入收件人邮箱" style="width: 280px" />
                    <NButton type="primary" :loading="emailTesting" :disabled="!configs.email.enabled" @click="handleTestEmail">发送测试邮件</NButton>
                  </NInputGroup>
                </NFormItem>
              </NForm>
            </template>

            <template v-else-if="group.groupCode === 'emailTemplate'">
              <NForm :model="configs.emailTemplate" label-placement="top">
                <NFormItem label="验证码邮件模板">
                  <NInput v-model:value="configs.emailTemplate.verifyCode" type="textarea" :rows="3" placeholder="支持变量: {code}, {expire}" />
                </NFormItem>
                <NFormItem label="重置密码邮件模板">
                  <NInput v-model:value="configs.emailTemplate.resetPassword" type="textarea" :rows="3" placeholder="支持变量: {code}, {expire}" />
                </NFormItem>
                <NFormItem label="欢迎邮件模板">
                  <NInput v-model:value="configs.emailTemplate.welcome" type="textarea" :rows="3" placeholder="支持变量: {siteName}, {username}" />
                </NFormItem>
              </NForm>
            </template>

            <template v-else-if="group.groupCode === 'sms'">
              <div class="sms-config-layout">
                <div class="sms-config-left">
                  <NCard title="基础配置" size="small">
                    <NForm :model="configs.sms" label-placement="left" label-width="120">
                      <NFormItem label="启用短信"><NSwitch v-model:value="configs.sms.enabled" /></NFormItem>
                      <NFormItem label="短信服务商">
                        <NSelect v-model:value="configs.sms.provider" :options="smsProviderOptions" style="width: 100%" />
                      </NFormItem>
                      <NFormItem label="AccessKeyId">
                        <NInput v-model:value="configs.sms.accessKeyId" placeholder="请输入AccessKeyId" />
                      </NFormItem>
                      <NFormItem label="AccessKeySecret">
                        <NInput v-model:value="configs.sms.accessKeySecret" type="password" show-password-on="click" placeholder="请输入AccessKeySecret" />
                      </NFormItem>
                      <NFormItem label="签名">
                        <NInput v-model:value="configs.sms.signName" placeholder="短信签名" />
                      </NFormItem>
                      <NFormItem v-if="configs.sms.provider === 'tencent'" label="腾讯云AppId">
                        <NInput v-model:value="configs.sms.tencentAppId" placeholder="腾讯云短信应用ID" />
                      </NFormItem>
                    </NForm>
                  </NCard>
                  <NCard title="模板配置" size="small" style="margin-top: 16px">
                    <NForm :model="configs.sms" label-placement="left" label-width="120">
                      <NFormItem label="验证码模板ID">
                        <NInput v-model:value="configs.sms.templateVerifyCode" placeholder="如: SMS_123456789" />
                        <span class="form-hint">用于登录/注册验证码</span>
                      </NFormItem>
                      <NFormItem label="重置密码模板ID">
                        <NInput v-model:value="configs.sms.templateResetPassword" placeholder="如: SMS_123456790" />
                        <span class="form-hint">用于重置密码验证</span>
                      </NFormItem>
                      <NFormItem label="通知模板ID">
                        <NInput v-model:value="configs.sms.templateNotice" placeholder="如: SMS_123456791" />
                        <span class="form-hint">用于系统通知短信</span>
                      </NFormItem>
                    </NForm>
                  </NCard>
                </div>
                <div class="sms-config-right">
                  <NCard title="测试发送" size="small">
                    <NForm label-placement="left" label-width="80">
                      <NFormItem label="手机号">
                        <NInputGroup>
                          <NInput v-model:value="testSmsPhone" placeholder="请输入手机号" />
                          <NButton type="primary" :loading="smsTesting" @click="handleTestSms">发送</NButton>
                        </NInputGroup>
                      </NFormItem>
                    </NForm>
                    <NAlert type="info" :bordered="false" style="margin-top: 8px">
                      将发送一条随机验证码到该手机，用于测试短信配置是否正确
                    </NAlert>
                  </NCard>
                  <NCard size="small" style="margin-top: 16px">
                    <template #header>
                      <div style="display: flex; justify-content: space-between; align-items: center">
                        <span>发送记录</span>
                        <NButton text type="primary" size="small" @click="handleShowAllSmsLogs">查看全部</NButton>
                      </div>
                    </template>
                    <NTable v-if="recentSmsLogs.length > 0" :bordered="true" :single-line="false" size="small">
                      <thead>
                        <tr>
                          <th>手机号</th>
                          <th>验证码</th>
                          <th>状态</th>
                          <th>时间</th>
                        </tr>
                      </thead>
                      <tbody>
                        <tr v-for="log in recentSmsLogs" :key="log.id">
                          <td>{{ log.phone }}</td>
                          <td>{{ log.content }}</td>
                          <td>
                            <NTag :type="log.status === 1 ? 'success' : log.status === 2 ? 'error' : 'warning'" size="small">
                              {{ log.status === 1 ? '成功' : log.status === 2 ? '失败' : '发送中' }}
                            </NTag>
                          </td>
                          <td>{{ log.createTime }}</td>
                        </tr>
                      </tbody>
                    </NTable>
                    <NEmpty v-else description="暂无发送记录" size="small" />
                  </NCard>
                </div>
              </div>
            </template>

            <template v-else-if="group.groupCode === 'smsTemplate'">
              <NAlert type="info" :bordered="false">
                短信模板配置已移至「短信配置」页面，请在短信配置中设置模板ID。
              </NAlert>
            </template>

            <template v-else-if="group.groupCode === 'storage'">
              <NForm :model="configs.storage" label-placement="left" label-width="150">
                <NFormItem label="存储方式">
                  <NSelect v-model:value="configs.storage.provider" :options="storageProviderOptions" style="width: 200px" />
                </NFormItem>
                <NFormItem label="最大文件大小(MB)">
                  <NInputNumber v-model:value="configs.storage.maxSize" :min="1" :max="1024" />
                </NFormItem>
                <NFormItem label="允许的文件类型">
                  <NInput v-model:value="configs.storage.allowTypes" placeholder="如: jpg,png,pdf,doc,docx,xls,xlsx" />
                </NFormItem>
                <template v-if="configs.storage.provider === 'local'">
                  <NDivider>本地存储配置</NDivider>
                  <NFormItem label="存储路径">
                    <NInput v-model:value="configs.storage.localPath" placeholder="如: ./uploads" />
                  </NFormItem>
                  <NAlert type="info" :bordered="false" style="margin-top: 8px">
                    本地存储的访问地址与服务端一致，无需单独配置
                  </NAlert>
                </template>
                <template v-if="configs.storage.provider === 'minio'">
                  <NDivider>MinIO配置</NDivider>
                  <NFormItem label="服务端点"><NInput v-model:value="configs.storage.minioEndpoint" placeholder="如: http://localhost:9000" /></NFormItem>
                  <NFormItem label="AccessKey"><NInput v-model:value="configs.storage.minioAccessKey" placeholder="请输入AccessKey" /></NFormItem>
                  <NFormItem label="SecretKey"><NInput v-model:value="configs.storage.minioSecretKey" type="password" show-password-on="click" placeholder="请输入SecretKey" /></NFormItem>
                  <NFormItem label="存储桶名称"><NInput v-model:value="configs.storage.minioBucket" placeholder="请输入存储桶名称" /></NFormItem>
                  <NFormItem label="访问域名"><NInput v-model:value="configs.storage.domain" placeholder="如: https://cdn.example.com" /></NFormItem>
                </template>
                <template v-if="configs.storage.provider === 'aliyun'">
                  <NDivider>阿里云OSS配置</NDivider>
                  <NFormItem label="Endpoint"><NInput v-model:value="configs.storage.aliyunEndpoint" placeholder="如: https://oss-cn-hangzhou.aliyuncs.com" /></NFormItem>
                  <NFormItem label="AccessKeyId"><NInput v-model:value="configs.storage.aliyunAccessKey" placeholder="请输入AccessKeyId" /></NFormItem>
                  <NFormItem label="AccessKeySecret"><NInput v-model:value="configs.storage.aliyunSecretKey" type="password" show-password-on="click" placeholder="请输入AccessKeySecret" /></NFormItem>
                  <NFormItem label="存储桶名称"><NInput v-model:value="configs.storage.aliyunBucket" placeholder="请输入Bucket名称" /></NFormItem>
                  <NFormItem label="访问域名"><NInput v-model:value="configs.storage.domain" placeholder="如: https://cdn.example.com" /></NFormItem>
                </template>
                <template v-if="configs.storage.provider === 'tencent'">
                  <NDivider>腾讯云COS配置</NDivider>
                  <NFormItem label="SecretId"><NInput v-model:value="configs.storage.tencentSecretId" placeholder="请输入SecretId" /></NFormItem>
                  <NFormItem label="SecretKey"><NInput v-model:value="configs.storage.tencentSecretKey" type="password" show-password-on="click" placeholder="请输入SecretKey" /></NFormItem>
                  <NFormItem label="存储桶名称"><NInput v-model:value="configs.storage.tencentBucket" placeholder="请输入Bucket名称" /></NFormItem>
                  <NFormItem label="地域"><NInput v-model:value="configs.storage.tencentRegion" placeholder="如: ap-guangzhou" /></NFormItem>
                  <NFormItem label="访问域名"><NInput v-model:value="configs.storage.domain" placeholder="如: https://cdn.example.com" /></NFormItem>
                </template>
                <template v-if="configs.storage.provider === 'rustfs'">
                  <NDivider>RustFS配置</NDivider>
                  <NFormItem label="服务端点"><NInput v-model:value="configs.storage.rustfsEndpoint" placeholder="如: http://localhost:9000" /></NFormItem>
                  <NFormItem label="AccessKey"><NInput v-model:value="configs.storage.rustfsAccessKey" placeholder="请输入AccessKey" /></NFormItem>
                  <NFormItem label="SecretKey"><NInput v-model:value="configs.storage.rustfsSecretKey" type="password" show-password-on="click" placeholder="请输入SecretKey" /></NFormItem>
                  <NFormItem label="存储桶名称"><NInput v-model:value="configs.storage.rustfsBucket" placeholder="请输入存储桶名称" /></NFormItem>
                  <NFormItem label="访问域名"><NInput v-model:value="configs.storage.domain" placeholder="如: https://cdn.example.com" /></NFormItem>
                </template>
              </NForm>
            </template>

            <template v-else-if="group.groupCode === 'push'">
              <div class="push-config-layout">
                <NTabs v-model:value="activePushTab" type="line" placement="left">
                  <NTabPane name="dingtalk" tab="钉钉">
                    <NForm :model="configs.push.dingtalk" label-placement="top" class="push-form">
                      <NFormItem label="加签密钥">
                        <NInput v-model:value="configs.push.dingtalk.signName" type="password" show-password-on="click" placeholder="使用加签安全设置时必填，以 SEC 开头的完整密钥" />
                      </NFormItem>
                      <NFormItem label="Webhook URL" required>
                        <NInput v-model:value="configs.push.dingtalk.tokenId" placeholder="https://oapi.dingtalk.com/robot/send?access_token=..." />
                      </NFormItem>
                    </NForm>
                  </NTabPane>
                  <NTabPane name="feishu" tab="飞书">
                    <NForm :model="configs.push.feishu" label-placement="top" class="push-form">
                      <NFormItem label="机器人签名（可选）">
                        <NInput v-model:value="configs.push.feishu.signName" placeholder="如：自定义机器人" />
                      </NFormItem>
                      <NFormItem label="Webhook URL" required>
                        <NInput v-model:value="configs.push.feishu.tokenId" placeholder="https://open.feishu.cn/open-apis/bot/v2/hook/xxxxxxxx" />
                      </NFormItem>
                    </NForm>
                  </NTabPane>
                  <NTabPane name="wechat_work" tab="企业微信">
                    <NForm :model="configs.push.wechat_work" label-placement="top" class="push-form">
                      <NFormItem label="机器人签名（可选）">
                        <NInput v-model:value="configs.push.wechat_work.signName" placeholder="如：自定义机器人" />
                      </NFormItem>
                      <NFormItem label="Webhook URL" required>
                        <NInput v-model:value="configs.push.wechat_work.tokenId" placeholder="https://qyapi.weixin.qq.com/cgi-bin/webhook/send?key=..." />
                      </NFormItem>
                    </NForm>
                  </NTabPane>
                </NTabs>
              </div>
            </template>

            <template v-else-if="group.groupCode === 'thirdParty'">
              <NCollapse>
                <NCollapseItem title="微信登录" name="wechat">
                  <NForm :model="configs.thirdParty.wechat" label-placement="left" label-width="100">
                    <NFormItem label="启用"><NSwitch v-model:value="configs.thirdParty.wechat.enabled" /></NFormItem>
                    <NFormItem label="AppID"><NInput v-model:value="configs.thirdParty.wechat.appId" placeholder="请输入AppID" /></NFormItem>
                    <NFormItem label="AppSecret"><NInput v-model:value="configs.thirdParty.wechat.appSecret" type="password" show-password-on="click" /></NFormItem>
                  </NForm>
                </NCollapseItem>
                <NCollapseItem title="支付宝登录" name="alipay">
                  <NForm :model="configs.thirdParty.alipay" label-placement="left" label-width="100">
                    <NFormItem label="启用"><NSwitch v-model:value="configs.thirdParty.alipay.enabled" /></NFormItem>
                    <NFormItem label="AppID"><NInput v-model:value="configs.thirdParty.alipay.appId" placeholder="请输入AppID" /></NFormItem>
                    <NFormItem label="私钥"><NInput v-model:value="configs.thirdParty.alipay.privateKey" type="textarea" :rows="2" /></NFormItem>
                    <NFormItem label="公钥"><NInput v-model:value="configs.thirdParty.alipay.publicKey" type="textarea" :rows="2" /></NFormItem>
                  </NForm>
                </NCollapseItem>
                <NCollapseItem title="GitHub登录" name="github">
                  <NForm :model="configs.thirdParty.github" label-placement="left" label-width="100">
                    <NFormItem label="启用"><NSwitch v-model:value="configs.thirdParty.github.enabled" /></NFormItem>
                    <NFormItem label="Client ID"><NInput v-model:value="configs.thirdParty.github.clientId" placeholder="请输入Client ID" /></NFormItem>
                    <NFormItem label="Client Secret"><NInput v-model:value="configs.thirdParty.github.clientSecret" type="password" show-password-on="click" /></NFormItem>
                  </NForm>
                </NCollapseItem>
              </NCollapse>
            </template>

            <template v-else-if="group.groupCode === 'payment'">
              <NCollapse>
                <NCollapseItem title="微信支付" name="wechatPay">
                  <NForm :model="configs.payment.wechatPay" label-placement="left" label-width="120">
                    <NFormItem label="启用"><NSwitch v-model:value="configs.payment.wechatPay.enabled" /></NFormItem>
                    <NFormItem label="商户号"><NInput v-model:value="configs.payment.wechatPay.mchId" placeholder="请输入商户号" /></NFormItem>
                    <NFormItem label="AppID"><NInput v-model:value="configs.payment.wechatPay.appId" placeholder="请输入AppID" /></NFormItem>
                    <NFormItem label="APIv3密钥"><NInput v-model:value="configs.payment.wechatPay.apiV3Key" type="password" show-password-on="click" placeholder="请输入APIv3密钥" /></NFormItem>
                    <NFormItem label="商户私钥"><NInput v-model:value="configs.payment.wechatPay.privateKey" type="textarea" :rows="3" placeholder="请输入商户私钥" /></NFormItem>
                    <NFormItem label="证书序列号"><NInput v-model:value="configs.payment.wechatPay.certSerialNo" placeholder="请输入证书序列号" /></NFormItem>
                    <NFormItem label="回调地址"><NInput v-model:value="configs.payment.wechatPay.notifyUrl" placeholder="请输入支付回调地址" /></NFormItem>
                    <NFormItem v-if="configs.payment.wechatPay.enabled" label="测试支付">
                      <NButton type="primary" :loading="paymentTesting" @click="testPayment('wechat')">生成测试订单</NButton>
                    </NFormItem>
                  </NForm>
                </NCollapseItem>
                <NCollapseItem title="支付宝支付" name="alipay">
                  <NForm :model="configs.payment.alipay" label-placement="left" label-width="120">
                    <NFormItem label="启用"><NSwitch v-model:value="configs.payment.alipay.enabled" /></NFormItem>
                    <NFormItem label="AppID"><NInput v-model:value="configs.payment.alipay.appId" placeholder="请输入AppID" /></NFormItem>
                    <NFormItem label="应用私钥"><NInput v-model:value="configs.payment.alipay.privateKey" type="textarea" :rows="3" placeholder="请输入应用私钥" /></NFormItem>
                    <NFormItem label="支付宝公钥"><NInput v-model:value="configs.payment.alipay.publicKey" type="textarea" :rows="3" placeholder="请输入支付宝公钥" /></NFormItem>
                    <NFormItem label="签名类型">
                      <NSelect v-model:value="configs.payment.alipay.signType" :options="[{ label: 'RSA2', value: 'RSA2' }, { label: 'RSA', value: 'RSA' }]" style="width: 150px" />
                    </NFormItem>
                    <NFormItem label="网关地址">
                      <NSelect v-model:value="configs.payment.alipay.gatewayUrl" :options="alipayGatewayOptions" />
                    </NFormItem>
                    <NFormItem label="回调地址"><NInput v-model:value="configs.payment.alipay.notifyUrl" placeholder="请输入支付回调地址" /></NFormItem>
                    <NFormItem v-if="configs.payment.alipay.enabled" label="测试支付">
                      <NButton type="primary" :loading="paymentTesting" @click="testPayment('alipay')">生成测试订单</NButton>
                    </NFormItem>
                  </NForm>
                </NCollapseItem>
              </NCollapse>
              <NModal v-model:show="showPaymentModal" preset="card" title="测试支付" style="width: 400px">
                <div class="payment-test-modal">
                  <div class="payment-info">
                    <p>支付方式：{{ paymentResult.type === 'wechat' ? '微信支付' : '支付宝' }}</p>
                    <p>订单号：{{ paymentResult.orderNo }}</p>
                    <p>金额：<span class="amount">¥ 0.01</span></p>
                  </div>
                  <div v-if="paymentResult.qrcode" class="qrcode-container">
                    <img :src="paymentResult.qrcode" alt="支付二维码" class="qrcode-img" />
                    <p class="qrcode-tip">请使用{{ paymentResult.type === 'wechat' ? '微信' : '支付宝' }}扫码支付</p>
                  </div>
                  <div v-if="paymentResult.payUrl && paymentResult.type === 'alipay'" class="payment-link">
                    <NButton type="primary" tag="a" :href="paymentResult.payUrl" target="_blank">点击跳转支付</NButton>
                  </div>
                </div>
              </NModal>
            </template>

            <template v-else-if="group.groupCode === 'security'">
              <NForm :model="configs.security" label-placement="left" label-width="150">
                <NFormItem label="接口加密">
                  <NSwitch v-model:value="configs.security.encryptEnabled" @update:value="handleEncryptChange" />
                </NFormItem>
                <template v-if="configs.security.encryptEnabled">
                  <NFormItem label="加密范围">
                    <NRadioGroup v-model:value="configs.security.encryptScope">
                      <NSpace>
                        <NRadio value="partial">
                          <span>部分加密</span>
                          <span class="form-hint">（仅加密带 @EncryptResponse 注解的接口）</span>
                        </NRadio>
                        <NRadio value="global">
                          <span>全局加密</span>
                          <span class="form-hint">（所有接口返回都加密）</span>
                        </NRadio>
                      </NSpace>
                    </NRadioGroup>
                  </NFormItem>
                  <NFormItem label="RSA公钥">
                    <NInput v-model:value="configs.security.encryptPublicKey" type="textarea" :rows="3" readonly placeholder="点击下方按钮生成密钥" />
                  </NFormItem>
                  <NFormItem label="RSA私钥">
                    <NInput v-model:value="configs.security.encryptPrivateKey" type="textarea" :rows="3" readonly placeholder="点击下方按钮生成密钥" />
                  </NFormItem>
                  <NFormItem label="生成密钥">
                    <NButton type="primary" :loading="generatingKeys" @click="handleGenerateKeys">
                      {{ configs.security.encryptPublicKey ? '重新生成密钥' : '生成RSA密钥对' }}
                    </NButton>
                    <span v-if="!configs.security.encryptPublicKey" class="form-hint" style="color: #f5222d">请先生成密钥才能使用接口加密功能</span>
                  </NFormItem>
                </template>
                <NDivider>前端安全</NDivider>
                <NFormItem label="禁止前端调试">
                  <NSwitch v-model:value="configs.security.disableDevtool" />
                  <span class="form-hint">开启后将禁止打开开发者工具（F12），防止用户查看源码和调试</span>
                </NFormItem>
                <NDivider>Token 配置（Sa-Token）</NDivider>
                <NFormItem label="Token 名称">
                  <NInput v-model:value="configs.security.tokenName" placeholder="请求Header中的参数名" style="width: 250px" disabled />
                  <span class="form-hint">同时也是 Cookie 名称、Header 提交的参数名称（不可修改）</span>
                </NFormItem>
                <NFormItem label="Token 有效期">
                  <NInputNumber v-model:value="configs.security.tokenTimeout" :min="-1" :max="2592000" style="width: 180px" />
                  <span class="form-hint">
                    单位：秒，-1代表永不过期
                    <template v-if="configs.security.tokenTimeout > 0">（≈{{ formatDuration(configs.security.tokenTimeout) }}）</template>
                  </span>
                </NFormItem>
                <NFormItem label="活跃超时时间">
                  <NInputNumber v-model:value="configs.security.tokenActiveTimeout" :min="-1" :max="2592000" style="width: 180px" />
                  <span class="form-hint">
                    单位：秒，超过此时间无操作则冻结，-1不限制
                    <template v-if="configs.security.tokenActiveTimeout > 0">（≈{{ formatDuration(configs.security.tokenActiveTimeout) }}）</template>
                  </span>
                </NFormItem>
                <NFormItem label="允许多端登录">
                  <NSwitch v-model:value="configs.security.tokenIsConcurrent" />
                  <span class="form-hint">关闭后新登录将挤掉旧登录</span>
                </NFormItem>
                <NFormItem label="共用Token">
                  <NSwitch v-model:value="configs.security.tokenIsShare" />
                  <span class="form-hint">多人登录同一账号时是否共用一个Token</span>
                </NFormItem>
                <NFormItem label="Token 风格">
                  <NSelect v-model:value="configs.security.tokenStyle" :options="tokenStyleOptions" style="width: 250px" />
                </NFormItem>
                <NFormItem label="从Header读取">
                  <NSwitch v-model:value="configs.security.tokenIsReadHeader" />
                </NFormItem>
                <NFormItem label="输出操作日志">
                  <NSwitch v-model:value="configs.security.tokenIsLog" />
                  <span class="form-hint">是否输出 Sa-Token 操作日志</span>
                </NFormItem>
                <NFormItem label="打印版本信息">
                  <NSwitch v-model:value="configs.security.tokenIsPrint" />
                  <span class="form-hint">启动时是否打印 Sa-Token 版本字符画</span>
                </NFormItem>
                <NAlert type="info" :bordered="false" style="margin-top: 12px">
                  <p>注意：修改 Token 有效期和活跃超时时间后，仅对新创建的 Token 生效，已登录用户的 Token 不受影响。</p>
                  <p>如果关闭了「允许多端登录」，已登录的多端 Token 在下次登录时才会互踢。</p>
                </NAlert>
              </NForm>
            </template>
          </div>
        </NTabPane>
        <NTabPane name="bizParams" tab="参数配置">
          <ConfigView embedded />
        </NTabPane>
        <NTabPane name="fileProfiles" tab="存储配置">
          <FileConfigView embedded />
        </NTabPane>
      </NTabs>
    </NCard>

    <NModal v-model:show="showSmsLogsModal" preset="card" title="短信发送记录" style="width: 800px">
      <NDataTable :columns="smsLogsColumns" :data="recentSmsLogs" :bordered="true" size="small" />
    </NModal>
  </PageShell>
</template>

<style scoped>
.config-card {
  min-height: calc(100vh - 160px);
}

.config-card :deep(.n-tabs-nav-scroll-wrapper) {
  overflow-x: auto;
}

.config-header {
  margin-bottom: 16px;
}

.config-content {
  padding: 20px 0;
}

.config-content :deep(.n-form) {
  max-width: 600px;
}

.config-content :deep(.n-input),
.config-content :deep(.n-select),
.config-content :deep(.n-input-number) {
  max-width: 400px;
}

.sms-config-layout {
  display: flex;
  gap: 24px;
}

.sms-config-layout :deep(.n-form) {
  max-width: none;
}

.sms-config-layout :deep(.n-input),
.sms-config-layout :deep(.n-select),
.sms-config-layout :deep(.n-input-number) {
  max-width: none;
}

.sms-config-left {
  flex: 6;
  min-width: 0;
}

.sms-config-right {
  flex: 4;
  min-width: 320px;
}

.push-config-layout :deep(.n-tabs-nav) {
  padding: 0;
}

.push-config-layout :deep(.n-tabs-tab) {
  padding: 12px 24px;
}

.push-config-layout :deep(.n-tab-pane) {
  padding: 0 24px;
}

.push-config-layout .push-form {
  max-width: 600px;
}

.push-config-layout .push-form :deep(.n-form-item-label) {
  font-weight: 500;
}

.push-config-layout .push-form :deep(.n-input) {
  max-width: none;
}

:deep(.n-tabs-nav) {
  padding: 0 16px;
}

:deep(.n-tab-pane) {
  padding: 0 16px;
}

:deep(.n-collapse) {
  margin-bottom: 16px;
}

:deep(.n-collapse-item__header-main) {
  font-weight: 500;
}

.logo-upload {
  width: 100%;
}

.logo-preview {
  position: relative;
  display: inline-block;
}

.logo-preview img {
  max-width: 200px;
  max-height: 80px;
  object-fit: contain;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  padding: 8px;
  background: #f9fafb;
}

.logo-preview .logo-delete {
  position: absolute;
  top: -8px;
  right: -8px;
}

.logo-upload-trigger {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 200px;
  height: 80px;
  border: 2px dashed #e5e7eb;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
  color: #9ca3af;
}

.logo-upload-trigger:hover {
  border-color: #111827;
  color: #111827;
}

.logo-upload-trigger span {
  margin-top: 8px;
  font-size: 13px;
}

.payment-test-modal {
  text-align: center;
}

.payment-test-modal .payment-info {
  margin-bottom: 20px;
  text-align: left;
  padding: 16px;
  background: #f9fafb;
  border-radius: 8px;
}

.payment-test-modal .payment-info p {
  margin: 8px 0;
  color: #374151;
}

.payment-test-modal .payment-info .amount {
  font-size: 24px;
  font-weight: 600;
  color: #ef4444;
}

.payment-test-modal .qrcode-container {
  padding: 20px;
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  display: inline-block;
}

.payment-test-modal .qrcode-img {
  width: 200px;
  height: 200px;
}

.payment-test-modal .qrcode-tip {
  margin-top: 12px;
  color: #6b7280;
  font-size: 14px;
}

.payment-test-modal .payment-link {
  margin-top: 20px;
}
</style>
