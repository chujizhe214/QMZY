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
     * 推荐位次：在**同一个列表内**计位，而不是把全文所有编号项累计。
     *
     * AI 的回答常按小节分组，且每节都从 1 重新编号（「一、急救褪红类」下面 1.2.3.，
     * 接着「二、屏障修护类」又从 1. 开始）。若跨小节累计，品牌在小节内明明是第 1 项，
     * 却会被算成第 20 项。这里改为按「编号链」回溯：
     * 当前项与前一项编号连续（prev = cur - 1）、或两者同为项目符号时，才算同一列表；
     * 遇到重新从 1 开始、类型变化或小节标题即断开。
     */
    static int rankOf(String answer, int position) {
        List<Marker> markers = markers(answer);
        if (markers.isEmpty()) {
            return 1;
        }
        int last = -1;
        for (int i = 0; i < markers.size(); i++) {
            if (markers.get(i).start() <= position) {
                last = i;
            } else {
                break;
            }
        }
        if (last < 0) {
            return 1;
        }
        // 品牌出现在小节标题之后、第一个列表项之前，视为该节的首项
        if (markers.get(last).kind() == KIND_HEADING) {
            return 1;
        }

        Marker marker = markers.get(last);
        // 编号项：直接采用它字面的编号。
        // AI 常在编号项下面嵌套「- 接入方式」这类子项，若按"编号是否连续"回溯，
        // 子项会把链条打断，导致第 2 项被误算成第 1 项。编号本身就是位次，不必再推。
        if (marker.kind() == KIND_NUMBER && marker.number() != null) {
            return Math.max(1, Math.min(99, marker.number()));
        }

        // 项目符号项：数它在同一段连续符号列表里的第几个
        int start = last;
        while (start > 0 && markers.get(start - 1).kind() == KIND_BULLET) {
            start--;
        }
        return last - start + 1;
    }

    private static final int KIND_NUMBER = 0;
    private static final int KIND_BULLET = 1;
    private static final int KIND_HEADING = 2;

    private record Marker(int start, int kind, Integer number) { }

    /**
     * 「1.」「2)」「（3）」等阿拉伯数字编号。
     *
     * 必须容忍 markdown 前缀：AI 输出常写成「**2. 阿里云百炼**」「## 2. xxx」
     * 「1. **阿里云百炼**」。若要求编号严格在行首，这些行识别不到编号项，
     * 品牌就会落到上一个列表项之后，位次被算错（实测出现证据句写着「2.」、
     * 位次却记成 1 或 6 的情况）。前缀里的 # 与加粗标记都可有可无，
     * 但 ** 之后必须紧跟数字，避免把「**重要**」这类加粗误判成编号。
     */
    private static final Pattern ARABIC_ITEM = Pattern.compile(
            "^\\s*(?:#{1,6}\\s*)?(?:\\*\\*|__)?\\s*(\\d{1,2})\\s*[.、)）]"
                    + "|^\\s*(?:#{1,6}\\s*)?(?:\\*\\*|__)?\\s*[（(]\\s*(\\d{1,2})\\s*[)）]");

    /** 「-」「*」「•」等项目符号，必须跟空格，避免误伤 **加粗** 与分隔线 */
    private static final Pattern BULLET_ITEM = Pattern.compile("^\\s*[-*•·]\\s+");

    /** 「一、」「二.」或「### 一、」这类小节标题，作为列表边界 */
    private static final Pattern CN_HEADING =
            Pattern.compile("^\\s*(?:#+\\s*)?[一二三四五六七八九十]{1,2}\\s*[、.]");

    private static List<Marker> markers(String answer) {
        List<Marker> out = new ArrayList<>();
        int lineStart = 0;
        for (String line : answer.split("\\r?\\n", -1)) {
            Matcher heading = CN_HEADING.matcher(line);
            Matcher arabic = ARABIC_ITEM.matcher(line);
            Matcher bullet = BULLET_ITEM.matcher(line);
            if (heading.find()) {
                out.add(new Marker(lineStart, KIND_HEADING, null));
            } else if (arabic.find()) {
                String num = arabic.group(1) != null ? arabic.group(1) : arabic.group(2);
                out.add(new Marker(lineStart, KIND_NUMBER, num == null ? null : Integer.parseInt(num)));
            } else if (bullet.find()) {
                out.add(new Marker(lineStart, KIND_BULLET, null));
            }
            lineStart += line.length() + 1;
        }
        return out;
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
