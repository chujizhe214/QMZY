package com.geodemo.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermission;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

/**
 * 引擎 API Key 的本地保管处。
 *
 * <p>设计目标只有三条：
 * <ol>
 *   <li>密钥不写在 application.yml、不进仓库（默认落在用户主目录下，与代码库无关）</li>
 *   <li>任何接口都不回显明文，只回传掩码（sk-****abcd），前端拿不到原始值</li>
 *   <li>不写日志。密钥值只在本类内部流转，异常信息里也不会出现</li>
 * </ol>
 *
 * 环境变量（DEEPSEEK_API_KEY 等）优先级高于本存储，配置里已填 key 时以配置为准。
 */
@Component
public class EngineKeyStore {

    private static final Logger log = LoggerFactory.getLogger(EngineKeyStore.class);

    private final Path file;
    private final Map<String, String> keys = new LinkedHashMap<>();

    public EngineKeyStore(@Value("${geodemo.key-store:}") String configuredPath) {
        String path = (configuredPath == null || configuredPath.isBlank())
                ? Paths.get(System.getProperty("user.home"), ".geodemo", "engine-keys.properties").toString()
                : configuredPath;
        this.file = Paths.get(path).toAbsolutePath();
        load();
    }

    private synchronized void load() {
        keys.clear();
        if (!Files.isRegularFile(file)) {
            return;
        }
        Properties properties = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            properties.load(in);
        } catch (IOException e) {
            log.warn("读取密钥文件失败，本次以空配置启动：{}", file);
            return;
        }
        for (String id : properties.stringPropertyNames()) {
            String value = properties.getProperty(id);
            if (value != null && !value.isBlank()) {
                keys.put(id, value.trim());
            }
        }
        if (!keys.isEmpty()) {
            log.info("已从本机密钥文件加载 {} 个引擎的 API Key（{}）", keys.size(), file);
        }
    }

    /** 取明文密钥，仅限后端内部调用；不要把它放进任何响应体 */
    public synchronized String get(String engineId) {
        return engineId == null ? null : keys.get(engineId);
    }

    public synchronized boolean has(String engineId) {
        String value = get(engineId);
        return value != null && !value.isBlank();
    }

    public synchronized Set<String> ids() {
        return Collections.unmodifiableSet(keys.keySet());
    }

    /** 掩码形式，只用于状态展示，例如 sk-****c3f9 */
    public synchronized String masked(String engineId) {
        String value = get(engineId);
        if (value == null || value.isBlank()) {
            return null;
        }
        if (value.length() <= 10) {
            return "****";
        }
        String head = value.startsWith("sk-") ? "sk-" : value.substring(0, 3);
        String tail = value.substring(value.length() - 4);
        return head + "****" + tail;
    }

    public synchronized void put(String engineId, String key) {
        if (engineId == null || engineId.isBlank()) {
            throw new IllegalArgumentException("引擎标识不能为空");
        }
        String value = key == null ? "" : key.trim();
        if (value.isEmpty()) {
            throw new IllegalArgumentException("密钥不能为空");
        }
        keys.put(engineId, value);
        persist();
    }

    /**
     * 把存储中的密钥套到引擎配置上，返回一个副本，避免污染共享的配置对象。
     * 配置里已有 key（环境变量注入）时原样返回。
     */
    public EngineProperties.Engine apply(String engineId, EngineProperties.Engine engine) {
        if (engine == null) {
            return null;
        }
        if (engine.getApiKey() != null && !engine.getApiKey().isBlank()) {
            return engine;
        }
        String stored = get(engineId);
        if (stored == null || stored.isBlank()) {
            return engine;
        }
        EngineProperties.Engine copy = engine.copy();
        copy.setApiKey(stored);
        return copy;
    }

    public synchronized void remove(String engineId) {
        if (keys.remove(engineId) != null) {
            persist();
        }
    }

    private void persist() {
        try {
            Path parent = file.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Properties properties = new Properties();
            properties.putAll(keys);
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            try (OutputStream out = Files.newOutputStream(temp)) {
                properties.store(out, "geodemo engine api keys - local only, never commit");
            }
            tighten(temp);
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            tighten(file);
        } catch (IOException e) {
            log.error("写入密钥文件失败：{}", file, e);
            throw new IllegalStateException("密钥未能保存到本机：" + e.getMessage());
        }
    }

    /** POSIX 系统上收紧到仅本人可读写；Windows 上忽略 */
    private void tighten(Path target) {
        try {
            Files.setPosixFilePermissions(target,
                    Set.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE));
        } catch (UnsupportedOperationException | IOException ignored) {
            // Windows 不支持 POSIX 权限，依赖用户目录本身的可访问性
        }
    }

    public Path path() {
        return file;
    }

    /** 供前端展示的存储位置说明，不含任何密钥内容 */
    public String describeLocation() {
        return file.toString();
    }

    static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    static String utf8LengthAware(String value) {
        return new String(value.getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8);
    }
}
