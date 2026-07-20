export function createDefaultConfigs() {
  return {
    system: {
      siteName: '',
      siteDescription: '',
      siteLogo: '',
      copyright: '',
      icp: '',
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
      needAudit: false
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
      maxSize: 10,
      allowTypes: 'jpg,png,pdf',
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
