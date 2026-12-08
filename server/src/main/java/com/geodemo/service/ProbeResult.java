package com.geodemo.service;

import com.geodemo.config.EngineProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * 采集结果的载体，不绑定具体引擎。
 */
public class ProbeResult {

    public String answer;
    public int latencyMs;
    public int tokensIn;
    public int tokensOut;
    public String error;
    /** 引擎联网检索直接返回的引用，优先级高于从正文抽取的 URL */
    public List<Draft> builtinCitations = new ArrayList<>();

    public static ProbeResult failed(String reason, int latencyMs) {
        ProbeResult r = new ProbeResult();
        r.error = reason;
        r.latencyMs = latencyMs;
        return r;
    }

    public boolean ok() {
        return error == null && answer != null && !answer.isBlank();
    }

    /**
     * 引用源的中间形态，尚未落库。
     */
    public static class Draft {
        public String url;
        public String title;
        public String snippet;
        public String domain;
        public String channelType = "其他";
        public int position = 1;

        public Draft() {
        }

        public Draft(String url, String title, String snippet) {
            this.url = url;
            this.title = title;
            this.snippet = snippet;
        }
    }

    /** 供 answer 为空时的兜底判断使用 */
    public static boolean isUsable(EngineProperties.Engine engine) {
        return engine != null && engine.usable();
    }
}
