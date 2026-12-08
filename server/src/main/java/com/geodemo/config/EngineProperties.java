package com.geodemo.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 各引擎的接入配置。全部走 OpenAI 兼容协议，因此只需要换 base-url / model / api-key。
 * 没有配置 api-key 的引擎会被自动跳过，不会让整次采集失败。
 */
@Component
@ConfigurationProperties(prefix = "geodemo.ai")
public class EngineProperties {

    private Map<String, Engine> engines = new LinkedHashMap<>();

    public Map<String, Engine> getEngines() {
        return engines;
    }

    public void setEngines(Map<String, Engine> engines) {
        this.engines = engines;
    }

    public static class Engine {
        private String name;
        private String baseUrl;
        private String path = "/chat/completions";
        private String model;
        private String apiKey;
        private boolean enabled = true;
        /** 该引擎是否支持联网检索，支持时会带回 search_info 作为引用源 */
        private boolean search = false;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public String getPath() {
            return path;
        }

        public void setPath(String path) {
            this.path = path;
        }

        public String getModel() {
            return model;
        }

        public void setModel(String model) {
            this.model = model;
        }

        public String getApiKey() {
            return apiKey;
        }

        public void setApiKey(String apiKey) {
            this.apiKey = apiKey;
        }

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public boolean isSearch() {
            return search;
        }

        public void setSearch(boolean search) {
            this.search = search;
        }

        /** 复制一份，用于把本机存储的密钥套到配置上而不污染共享对象 */
        public Engine copy() {
            Engine copy = new Engine();
            copy.name = name;
            copy.baseUrl = baseUrl;
            copy.path = path;
            copy.model = model;
            copy.apiKey = apiKey;
            copy.enabled = enabled;
            copy.search = search;
            return copy;
        }

        public boolean usable() {
            return enabled && apiKey != null && !apiKey.isBlank() && baseUrl != null && model != null;
        }

        public String endpoint() {
            String base = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
            String suffix = path.startsWith("/") ? path : "/" + path;
            return base + suffix;
        }
    }
}
