export function createDefaultConfigs() {
  return {
    system: {
      siteName: '',
      siteDescription: '',
      siteLogo: '',
      copyright: '',
      icp: '',
      repositoryUrl: 'https://gitee.com/lancemorii-git/somirk-admin.git',
      contactWechat: '15035267995',
      contactEmail: '15035267995@163.com',
      authorName: 'Somirk',
      authorBio: '开源作者全栈开发，专注于后台管理系统的开发与优化。',
      authorAvatarUrl: '/author-avatar.png',
      watermarkEnabled: false,
      watermarkType: 'username',
      watermarkCustomText: '',
      watermarkOpacity: 0.1
    },
    register: {
      enabled: true,
      verifyEmail: false,
      verifyPhone: false,
      defaultRole: 'user',
      needAudit: true
    },
    login: {
      captchaEnabled: true,
      captchaType: 'image',
      maxRetryCount: 5,
      lockTime: 30,
      rememberMe: true
    },
    password: {
      minLength: 6,
      maxLength: 20,
      requireUppercase: false,
      requireLowercase: false,
      requireNumber: true,
      requireSpecial: false,
      expireDays: 0
    },
    email: {
      enabled: false,
      host: '',
      port: 465,
      username: '',
      password: '',
      fromName: '',
      ssl: true
    },
    emailTemplate: {
      verifyCode: '',
      resetPassword: '',
      welcome: ''
    },
    sms: {
      enabled: false,
      provider: 'aliyun',
      accessKeyId: '',
      accessKeySecret: '',
      signName: '',
      tencentAppId: '',
      templateVerifyCode: '',
      templateResetPassword: '',
      templateNotice: ''
    },
    storage: {
      provider: 'local',
      domain: '',
      localPath: './uploads',
      maxSize: 100,
      allowTypes: 'jpg,jpeg,png,gif,webp,bmp,ico,svg,pdf,doc,docx,xls,xlsx,ppt,pptx,txt,md,zip,rar,7z,mp3,mp4,avi,mov',
      minioEndpoint: '',
      minioAccessKey: '',
      minioSecretKey: '',
      minioBucket: '',
      aliyunEndpoint: '',
      aliyunAccessKey: '',
      aliyunSecretKey: '',
      aliyunBucket: '',
      tencentSecretId: '',
      tencentSecretKey: '',
      tencentBucket: '',
      tencentRegion: '',
      rustfsEndpoint: '',
      rustfsAccessKey: '',
      rustfsSecretKey: '',
      rustfsBucket: ''
    },
    push: {
      dingtalk: { signName: '', tokenId: '' },
      feishu: { signName: '', tokenId: '' },
      wechat_work: { signName: '', tokenId: '' }
    },
    thirdParty: {
      wechat: { enabled: false, appId: '', appSecret: '' },
      alipay: { enabled: false, appId: '', privateKey: '', publicKey: '' },
      github: { enabled: false, clientId: '', clientSecret: '' }
    },
    payment: {
      wechatPay: {
        enabled: false,
        mchId: '',
        appId: '',
        apiV3Key: '',
        privateKey: '',
        certSerialNo: '',
        notifyUrl: ''
      },
      alipay: {
        enabled: false,
        appId: '',
        privateKey: '',
        publicKey: '',
        signType: 'RSA2',
        gatewayUrl: 'https://openapi.alipay.com/gateway.do',
        notifyUrl: ''
      }
    },
    security: {
      encryptEnabled: false,
      encryptScope: 'partial',
      encryptPublicKey: '',
      encryptPrivateKey: '',
      encryptAesKey: '',
      disableDevtool: false,
      tokenName: 'Authorization',
      tokenTimeout: 86400,
      tokenActiveTimeout: 86400,
      tokenIsConcurrent: true,
      tokenIsShare: true,
      tokenStyle: 'uuid',
      tokenIsLog: false,
      tokenIsReadHeader: true,
      tokenIsPrint: true,
      sessionTimeout: 86400,
      concurrentLogin: true
    }
  }
}

export type SettingsConfigs = ReturnType<typeof createDefaultConfigs>

/** 与 mock seed / 设计稿页签一致（文件配置对应 storage 分组） */
export const MOCK_CONFIG_GROUP_TABS: Array<{ groupCode: keyof SettingsConfigs; groupName: string }> = [
  { groupCode: 'system', groupName: '系统配置' },
  { groupCode: 'register', groupName: '注册配置' },
  { groupCode: 'login', groupName: '登录配置' },
  { groupCode: 'password', groupName: '密码配置' },
  { groupCode: 'email', groupName: '邮件配置' },
  { groupCode: 'emailTemplate', groupName: '邮件模板' },
  { groupCode: 'sms', groupName: '短信配置' },
  { groupCode: 'storage', groupName: '文件配置' },
  { groupCode: 'push', groupName: '推送配置' },
  { groupCode: 'thirdParty', groupName: '第三方配置' },
  { groupCode: 'payment', groupName: '支付配置' },
  { groupCode: 'security', groupName: '安全配置' }
]
