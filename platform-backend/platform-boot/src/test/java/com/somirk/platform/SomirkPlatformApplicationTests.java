package com.somirk.platform;

import com.somirk.platform.core.authorization.mapper.PermissionMapper;
import com.somirk.platform.core.codegen.mapper.CodegenMetadataMapper;
import com.somirk.platform.core.codegen.mapper.GenColumnMapper;
import com.somirk.platform.core.codegen.mapper.GenTableMapper;
import com.somirk.platform.core.configgroup.mapper.SysConfigGroupMapper;
import com.somirk.platform.core.configgroup.mapper.SysSmsLogMapper;
import com.somirk.platform.core.file.mapper.SysFileConfigMapper;
import com.somirk.platform.core.file.mapper.SysFileGroupMapper;
import com.somirk.platform.core.file.mapper.SysFileMapper;
import com.somirk.platform.core.identity.mapper.SysUserMapper;
import com.somirk.platform.core.message.mapper.ChatGroupMapper;
import com.somirk.platform.core.message.mapper.ChatGroupMemberMapper;
import com.somirk.platform.core.message.mapper.ChatGroupMessageMapper;
import com.somirk.platform.core.message.mapper.ChatMessageMapper;
import com.somirk.platform.core.message.mapper.SysNoticeMapper;
import com.somirk.platform.core.message.mapper.SysNoticeSendLogMapper;
import com.somirk.platform.core.navigation.mapper.SysNavigationMapper;
import com.somirk.platform.core.system.mapper.SysConfigMapper;
import com.somirk.platform.core.system.mapper.SysDeptMapper;
import com.somirk.platform.core.system.mapper.SysDictDataMapper;
import com.somirk.platform.core.system.mapper.SysDictTypeMapper;
import com.somirk.platform.core.system.mapper.SysLoginLogMapper;
import com.somirk.platform.core.system.mapper.SysOperLogMapper;
import com.somirk.platform.core.system.mapper.SystemQueryMapper;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(properties = {
        "spring.flyway.enabled=false",
        "spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration,org.springframework.boot.session.autoconfigure.SessionAutoConfiguration"
})
class SomirkPlatformApplicationTests {
    @MockitoBean private SysUserMapper sysUserMapper;
    @MockitoBean private SysNavigationMapper sysNavigationMapper;
    @MockitoBean private PermissionMapper permissionMapper;
    @MockitoBean private SysDeptMapper sysDeptMapper;
    @MockitoBean private SystemQueryMapper systemQueryMapper;
    @MockitoBean private SysDictTypeMapper sysDictTypeMapper;
    @MockitoBean private SysDictDataMapper sysDictDataMapper;
    @MockitoBean private SysConfigMapper sysConfigMapper;
    @MockitoBean private SysOperLogMapper sysOperLogMapper;
    @MockitoBean private SysLoginLogMapper sysLoginLogMapper;
    @MockitoBean private SysConfigGroupMapper sysConfigGroupMapper;
    @MockitoBean private SysSmsLogMapper sysSmsLogMapper;
    @MockitoBean private SysFileConfigMapper sysFileConfigMapper;
    @MockitoBean private SysFileGroupMapper sysFileGroupMapper;
    @MockitoBean private SysFileMapper sysFileMapper;
    @MockitoBean private GenTableMapper genTableMapper;
    @MockitoBean private GenColumnMapper genColumnMapper;
    @MockitoBean private CodegenMetadataMapper codegenMetadataMapper;
    @MockitoBean private SysNoticeMapper sysNoticeMapper;
    @MockitoBean private SysNoticeSendLogMapper sysNoticeSendLogMapper;
    @MockitoBean private ChatMessageMapper chatMessageMapper;
    @MockitoBean private ChatGroupMapper chatGroupMapper;
    @MockitoBean private ChatGroupMemberMapper chatGroupMemberMapper;
    @MockitoBean private ChatGroupMessageMapper chatGroupMessageMapper;
    @MockitoBean private JdbcTemplate jdbcTemplate;

    @Test
    void contextLoads() {
    }
}
