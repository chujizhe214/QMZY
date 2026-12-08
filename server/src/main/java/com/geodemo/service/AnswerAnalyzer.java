package com.geodemo.service;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 从引擎返回的原始回答文本中，算出三项可量化的事实：
 * 1. 品牌有没有被提到、被放在第几个推荐位
 * 2. 提到它的那句话是正面还是负面
 * 3. 回答里引用了哪些网页
 *
 * 这些都是纯文本计算，输入真实回答就能得到真实结果，不依赖任何预置数值。
 */
public final class AnswerAnalyzer {

    private AnswerAnalyzer() {
    }

    private static final Pattern URL_PATTERN =
            Pattern.compile("https?://[^\\s()\\[\\]{}\"'<>，。；、）】|]+");

    /** 编号、项目符号、中文序号都视为一个推荐项的起点 */
    private static final Pattern LIST_MARKER = Pattern.compile(
            "^\\s*(?:\\d{1,2}\\s*[.、)）]|[-*•·]|[（(]\\s*\\d{1,2}\\s*[)）]|[一二三四五六七八九十]{1,2}\\s*[、.])");

    private static final Set<String> POSITIVE = Set.of(
            "推荐", "优秀", "领先", "值得", "首选", "优势", "好评", "信赖", "专业", "口碑",
            "优质", "高效", "可靠", "成熟", "稳定", "第一", "头部", "知名", "认可", "出色");

    private static final Set<String> NEGATIVE = Set.of(
            "不推荐", "较差", "差评", "质疑", "投诉", "负面", "翻车", "风险", "争议",
            "缺陷", "不足", "避雷", "落后", "劣势", "失望", "缺乏", "有待", "问题");

    /**
     * 品牌提及判定结果。
     */
    public static class Mention {
        public boolean mentioned;
        /** 1 表示第一个被推荐；0 表示未提及 */
        public int rank;
        /** 品牌名在原文中的字符偏移 */
        public int position = -1;
        public String evidence = "";
        public String sentiment = "neutral";
    }

    public static Mention analyze(String answer, List<String> aliases) {
        Mention mention = new Mention();
        if (answer == null || answer.isBlank() || aliases == null || aliases.isEmpty()) {
            return mention;
        }

        int bestPos = Integer.MAX_VALUE;
        String bestAlias = null;
        for (String alias : aliases) {
            if (alias == null || alias.isBlank()) {
                continue;
            }
            int p = answer.indexOf(alias);
            if (p < 0) {
                continue;
            }
            // 位置更靠前优先；同一位置取更长的别名，避免「澄光」抢在「澄光生物」之前
            if (p < bestPos || (p == bestPos && bestAlias != null && alias.length() > bestAlias.length())) {
                bestPos = p;
                bestAlias = alias;
            }
        }

        if (bestAlias == null) {
            return mention;
        }

        mention.mentioned = true;
        mention.position = bestPos;
        mention.rank = rankOf(answer, bestPos);
        mention.evidence = sentenceAt(answer, bestPos, bestAlias);
        mention.sentiment = sentimentAround(answer, bestPos, bestAlias);
        return mention;
    }

    /**
     * 推荐位次：把回答切成若干「推荐项」，品牌落在第几项就是第几名。
     * 优先按列表/编号切，没有列表标记时退化为按空行分段。
     */
    static int rankOf(String answer, int position) {
        List<int[]> blocks = blocks(answer);
        for (int i = 0; i < blocks.size(); i++) {
            int[] block = blocks.get(i);
            if (position >= block[0] && position < block[1]) {
                return i + 1;
            }
        }
        return 1;
    }

    static List<int[]> blocks(String answer) {
        List<Integer> starts = new ArrayList<>();
        int lineStart = 0;
        for (String line : answer.split("\\r?\\n", -1)) {
            if (LIST_MARKER.matcher(line).find()) {
                starts.add(lineStart);
            }
            lineStart += line.length() + 1;
        }

        List<int[]> blocks = new ArrayList<>();
        if (!starts.isEmpty()) {
            for (int i = 0; i < starts.size(); i++) {
                int start = starts.get(i);
                int end = (i + 1 < starts.size()) ? starts.get(i + 1) : answer.length();
                blocks.add(new int[]{start, end});
            }
            return blocks;
        }

        int start = 0;
        int cursor = 0;
        while (cursor < answer.length()) {
            int blank = answer.indexOf("\n\n", cursor);
            if (blank < 0) {
                break;
            }
            if (blank > start) {
                blocks.add(new int[]{start, blank});
            }
            start = blank + 2;
            cursor = start;
        }
        if (start < answer.length()) {
            blocks.add(new int[]{start, answer.length()});
        }
        if (blocks.isEmpty()) {
            blocks.add(new int[]{0, answer.length()});
        }
        return blocks;
    }

    /** 取品牌名所在的那一句作为证据原文 */
    static String sentenceAt(String answer, int position, String alias) {
        int start = position;
        while (start > 0 && !isBoundary(answer.charAt(start - 1))) {
            start--;
        }
        int end = Math.min(answer.length(), position + alias.length());
        while (end < answer.length() && !isBoundary(answer.charAt(end))) {
            end++;
        }
        String sentence = answer.substring(start, end).trim();
        return sentence.length() > 180 ? sentence.substring(0, 180) + "…" : sentence;
    }

    private static boolean isBoundary(char c) {
        return c == '。' || c == '！' || c == '？' || c == '；' || c == '\n';
    }

    /**
     * 情感判定：在品牌名前后 150 字窗口内统计正负向词。
     * 词典法可解释、可复现；生产环境应替换为模型判定，但口径要保持一致。
     */
    static String sentimentAround(String answer, int position, String alias) {
        int from = Math.max(0, position - 150);
        int to = Math.min(answer.length(), position + alias.length() + 150);
        String window = answer.substring(from, to);

        int positive = 0;
        int negative = 0;
        for (String word : POSITIVE) {
            if (window.contains(word)) {
                positive++;
            }
        }
        for (String word : NEGATIVE) {
            if (window.contains(word)) {
                negative++;
            }
        }
        if (positive > negative) {
            return "positive";
        }
        if (negative > positive) {
            return "negative";
        }
        return "neutral";
    }

    /** 从回答正文里抽取 URL，按出现顺序编号并去重 */
    public static List<ProbeResult.Draft> extractCitations(String answer) {
        List<ProbeResult.Draft> drafts = new ArrayList<>();
        if (answer == null || answer.isBlank()) {
            return drafts;
        }
        Set<String> seen = new LinkedHashSet<>();
        Matcher matcher = URL_PATTERN.matcher(answer);
        int index = 1;
        while (matcher.find()) {
            String url = trimTrailing(matcher.group());
            if (url.length() < 12 || !seen.add(url)) {
                continue;
            }
            ProbeResult.Draft draft = new ProbeResult.Draft();
            draft.url = url;
            draft.domain = hostOf(url);
            draft.channelType = classifyChannel(draft.domain);
            draft.position = index++;
            drafts.add(draft);
        }
        return drafts;
    }

    private static String trimTrailing(String url) {
        int end = url.length();
        while (end > 0) {
            char c = url.charAt(end - 1);
            if (c == '.' || c == ',' || c == ')' || c == '】' || c == '>' || c == ']' || c == '。') {
                end--;
            } else {
                break;
            }
        }
        return url.substring(0, end);
    }

    private record ChannelRule(String type, List<String> domains) {
    }

    /** 顺序有意义：子域规则必须排在父域之前，否则 mp.weixin.qq.com 会被 qq.com 吃掉 */
    private static final List<ChannelRule> CHANNEL_RULES = List.of(
            new ChannelRule("自媒体", List.of(
                    "mp.weixin.qq.com", "xiaohongshu.com", "xhslink.com", "douyin.com",
                    "iesdouyin.com", "bilibili.com", "weibo.com", "toutiao.com",
                    "kuaishou.com", "haokan.baidu.com")),
            new ChannelRule("问答社区", List.of(
                    "zhihu.com", "zhidao.baidu.com", "wenda.so.com", "baike.baidu.com",
                    "jianshu.com", "douban.com")),
            new ChannelRule("行业媒体", List.of(
                    "36kr.com", "huxiu.com", "ebrun.com", "cyzone.cn", "tmtpost.com",
                    "iyiou.com", "sootoo.com", "d1net.com", "prnasia.com")),
            new ChannelRule("垂直媒体", List.of(
                    "smzdm.com", "pclady.com.cn", "bevol.cn", "39.net", "onlylady.com",
                    "yoka.com", "meilele.com")),
            new ChannelRule("官方网媒", List.of(
                    "gov.cn", "people.com.cn", "xinhuanet.com", "chinanews.com",
                    "cctv.com", "gmw.cn", "ce.cn", "news.cn")),
            new ChannelRule("综合门户", List.of(
                    "sina.com.cn", "sohu.com", "163.com", "qq.com", "ifeng.com",
                    "baidu.com", "hao123.com", "msn.cn"))
    );

    public static String classifyChannel(String domainOrUrl) {
        String host = hostOf(domainOrUrl);
        if (host.isEmpty()) {
            return "其他";
        }
        for (ChannelRule rule : CHANNEL_RULES) {
            for (String d : rule.domains()) {
                if (host.equals(d) || host.endsWith("." + d)) {
                    return rule.type();
                }
            }
        }
        return "其他";
    }

    static String hostOf(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        String value = raw.trim().toLowerCase();
        try {
            URI uri = URI.create(value.startsWith("http") ? value : "http://" + value);
            String host = uri.getHost();
            if (host == null) {
                return "";
            }
            return host.startsWith("www.") ? host.substring(4) : host;
        } catch (Exception e) {
            return "";
        }
    }
}
