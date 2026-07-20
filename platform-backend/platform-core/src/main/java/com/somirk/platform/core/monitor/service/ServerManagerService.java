package com.somirk.platform.core.monitor.service;

import com.mybatisflex.core.query.QueryWrapper;
import com.somirk.platform.core.monitor.entity.SysServer;
import com.somirk.platform.core.monitor.mapper.SysServerMapper;
import com.somirk.platform.core.monitor.model.MonitorPageResult;
import com.somirk.platform.core.monitor.model.ServerManagerSaveRequest;
import com.somirk.platform.core.monitor.model.ServerManagerView;
import com.somirk.platform.core.monitor.model.ServerTestConnectionRequest;
import org.apache.sshd.client.SshClient;
import org.apache.sshd.client.session.ClientSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
public class ServerManagerService {
    private static final Logger log = LoggerFactory.getLogger(ServerManagerService.class);
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final SysServerMapper serverMapper;

    public ServerManagerService(SysServerMapper serverMapper) {
        this.serverMapper = serverMapper;
    }

    public MonitorPageResult<ServerManagerView> page(int page, int pageSize, String name, Integer status) {
        var query = QueryWrapper.create().from(SysServer.class);
        if (StringUtils.hasText(name)) {
            query.and("name LIKE ?", "%" + name.trim() + "%");
        }
        if (status != null) {
            query.and("status = ?", status);
        }
        query.orderBy("sort ASC, created_at DESC");

        var all = serverMapper.selectListByQuery(query);
        int total = all.size();
        int from = Math.max(0, (page - 1) * pageSize);
        int to = Math.min(total, from + pageSize);
        var records = from >= total ? List.<ServerManagerView>of()
                : all.subList(from, to).stream().map(this::toView).toList();
        return new MonitorPageResult<>(records, total);
    }

    public List<ServerManagerView> listEnabled() {
        return serverMapper.selectListByQuery(
                        QueryWrapper.create().from(SysServer.class)
                                .where("status = ?", 1)
                                .orderBy("sort ASC"))
                .stream()
                .map(this::toView)
                .toList();
    }

    public SysServer requireServer(UUID id) {
        var server = serverMapper.selectOneById(id);
        if (server == null) {
            throw new IllegalArgumentException("服务器不存在");
        }
        return server;
    }

    public ServerManagerView get(String id) {
        return toView(requireServer(UUID.fromString(id)));
    }

    @Transactional
    public String create(ServerManagerSaveRequest request) {
        validate(request, true);
        var now = Instant.now();
        var server = new SysServer();
        server.setId(UUID.randomUUID());
        apply(server, request, true);
        server.setCreatedAt(now);
        server.setUpdatedAt(now);
        serverMapper.insert(server);
        return server.getId().toString();
    }

    @Transactional
    public void update(String id, ServerManagerSaveRequest request) {
        validate(request, false);
        var server = requireServer(UUID.fromString(id));
        apply(server, request, false);
        server.setUpdatedAt(Instant.now());
        serverMapper.update(server);
    }

    @Transactional
    public void delete(String id) {
        serverMapper.deleteById(UUID.fromString(id));
    }

    @Transactional
    public boolean testById(String id) {
        var server = requireServer(UUID.fromString(id));
        boolean ok = testConnection(
                server.getHost(),
                server.getPort(),
                server.getUsername(),
                server.getAuthType(),
                server.getPassword(),
                server.getPrivateKey(),
                server.getPassphrase());
        if (ok) {
            server.setLastConnectTime(Instant.now());
            server.setUpdatedAt(Instant.now());
            serverMapper.update(server);
        }
        return ok;
    }

    public boolean testByParams(ServerTestConnectionRequest request) {
        if (request == null || !StringUtils.hasText(request.host()) || !StringUtils.hasText(request.username())) {
            throw new IllegalArgumentException("主机与用户名不能为空");
        }
        int port = request.port() == null ? 22 : request.port();
        int authType = request.authType() == null ? 1 : request.authType();
        return testConnection(
                request.host().trim(),
                port,
                request.username().trim(),
                authType,
                request.password(),
                request.privateKey(),
                request.passphrase());
    }

    public boolean testConnection(
            String host,
            int port,
            String username,
            int authType,
            String password,
            String privateKey,
            String passphrase) {
        SshClient client = SshClient.setUpDefaultClient();
        client.start();
        try {
            ClientSession session = client.connect(username, host, port)
                    .verify(Duration.ofSeconds(10))
                    .getSession();
            if (authType == 1 && StringUtils.hasText(password)) {
                session.addPasswordIdentity(password);
            }
            // 密钥认证：后续可解析 PEM；当前与 Mars 一致，密码认证为主
            session.auth().verify(Duration.ofSeconds(10));
            boolean authenticated = session.isAuthenticated();
            session.close();
            return authenticated;
        } catch (Exception ex) {
            log.warn("SSH 连接测试失败: {}@{}:{} - {}", username, host, port, ex.getMessage());
            return false;
        } finally {
            try {
                client.stop();
            } catch (Exception ignored) {
            }
        }
    }

    @Transactional
    public void touchLastConnect(UUID id) {
        var server = requireServer(id);
        server.setLastConnectTime(Instant.now());
        server.setUpdatedAt(Instant.now());
        serverMapper.update(server);
    }

    private void validate(ServerManagerSaveRequest request, boolean creating) {
        if (request == null || !StringUtils.hasText(request.name()) || !StringUtils.hasText(request.host())
                || !StringUtils.hasText(request.username())) {
            throw new IllegalArgumentException("名称、地址、用户名不能为空");
        }
        int authType = request.authType() == null ? 1 : request.authType();
        if (creating && authType == 1 && !StringUtils.hasText(request.password())) {
            throw new IllegalArgumentException("请输入密码");
        }
        if (creating && authType == 2 && !StringUtils.hasText(request.privateKey())) {
            throw new IllegalArgumentException("请输入私钥");
        }
    }

    private void apply(SysServer server, ServerManagerSaveRequest request, boolean creating) {
        server.setName(request.name().trim());
        server.setHost(request.host().trim());
        server.setPort(request.port() == null ? 22 : request.port());
        server.setUsername(request.username().trim());
        server.setAuthType(request.authType() == null ? 1 : request.authType());
        server.setDescription(request.description());
        server.setStatus(request.status() == null ? 1 : request.status());
        server.setSort(request.sort() == null ? 0 : request.sort());
        if (StringUtils.hasText(request.password())) {
            server.setPassword(request.password());
        } else if (creating) {
            server.setPassword(null);
        }
        if (StringUtils.hasText(request.privateKey())) {
            server.setPrivateKey(request.privateKey());
        } else if (creating) {
            server.setPrivateKey(null);
        }
        if (StringUtils.hasText(request.passphrase())) {
            server.setPassphrase(request.passphrase());
        } else if (creating) {
            server.setPassphrase(null);
        }
    }

    private ServerManagerView toView(SysServer server) {
        return new ServerManagerView(
                server.getId().toString(),
                server.getName(),
                server.getHost(),
                server.getPort(),
                server.getUsername(),
                server.getAuthType(),
                server.getDescription(),
                server.getStatus(),
                server.getSort(),
                format(server.getLastConnectTime()),
                format(server.getCreatedAt()));
    }

    private String format(Instant instant) {
        if (instant == null) {
            return null;
        }
        return DATE_TIME.format(instant.atZone(ZONE));
    }
}
