package com.somirk.platform.shared.session;

/** BFF 会话中与服务端绑定的身份属性键。 */
public final class SessionAttributes {
    public static final String USER_ID = "userId";
    public static final String LOGIN_NAME = "loginName";
    public static final String DEPT_NAME = "deptName";
    public static final String LOGIN_IP = "loginIp";
    public static final String LOGIN_LOCATION = "loginLocation";
    public static final String BROWSER = "browser";
    public static final String OS = "os";
    public static final String LOGIN_TIME = "loginTime";

    private SessionAttributes() {
    }
}
