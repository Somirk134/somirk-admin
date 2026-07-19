package com.somirk.platform;

import com.somirk.platform.core.authorization.mapper.PermissionMapper;
import com.somirk.platform.core.identity.mapper.IdentityPermissionMapper;
import com.somirk.platform.core.identity.mapper.SysTenantMapper;
import com.somirk.platform.core.identity.mapper.SysUserMapper;
import com.somirk.platform.core.navigation.mapper.SysNavigationMapper;
import com.somirk.platform.plugin.kernel.bootstrap.PluginBootstrapper;
import com.somirk.platform.plugin.kernel.migration.PluginMigrationRunner;
import com.somirk.platform.plugin.kernel.permission.PluginPermissionRegistrar;
import com.somirk.platform.plugin.kernel.persistence.PluginPersistenceMapper;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(properties = {
        "spring.flyway.enabled=false",
        "spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration,org.springframework.boot.session.autoconfigure.SessionAutoConfiguration"
})
class SomirkPlatformApplicationTests {
    @MockitoBean
    private SysUserMapper sysUserMapper;

    @MockitoBean
    private SysTenantMapper sysTenantMapper;

    @MockitoBean
    private IdentityPermissionMapper identityPermissionMapper;

    @MockitoBean
    private SysNavigationMapper sysNavigationMapper;

    @MockitoBean
    private PermissionMapper permissionMapper;

    @MockitoBean
    private PluginPersistenceMapper pluginPersistenceMapper;

    @MockitoBean
    private PluginBootstrapper pluginBootstrapper;

    @MockitoBean
    private PluginMigrationRunner pluginMigrationRunner;

    @MockitoBean
    private PluginPermissionRegistrar pluginPermissionRegistrar;

    @MockitoBean
    private com.somirk.platform.core.system.mapper.SysDeptMapper sysDeptMapper;

    @MockitoBean
    private com.somirk.platform.core.system.mapper.SystemQueryMapper systemQueryMapper;

    @MockitoBean
    private org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;

    @MockitoBean
    private com.somirk.platform.core.system.mapper.SysDictTypeMapper sysDictTypeMapper;

    @MockitoBean
    private com.somirk.platform.core.system.mapper.SysDictDataMapper sysDictDataMapper;

    @MockitoBean
    private com.somirk.platform.core.system.mapper.SysConfigMapper sysConfigMapper;

    @Test
    void contextLoads() {
    }
}
