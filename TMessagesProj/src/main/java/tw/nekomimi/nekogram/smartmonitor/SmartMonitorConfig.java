package tw.nekomimi.nekogram.smartmonitor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SmartMonitorConfig {
    public static final String LLM_PROVIDER_NONE = "none";
    public static final String LLM_PROVIDER_EXTERNAL = "external";
    public static final String LLM_PROVIDER_BUILTIN = "builtin";
    public static final String LLM_FALLBACK_SKIP_SILENT = "skip_silent";
    public static final String LLM_FALLBACK_RULES_ONLY = "rules_only";

    public boolean enabled;
    public boolean debugLog;
    public boolean privacyMode = true;
    public int snippetLimit = 200;
    public int maxStoredEvents = 200;

    public List<SmartMonitorSource> sources = new ArrayList<>();
    public Set<Long> monitoredSources = new HashSet<>();
    public List<SmartMonitorRule> rules = new ArrayList<>();

    public String llmProvider = LLM_PROVIDER_NONE;
    public String llmApiKeyEncrypted = "";
    public int llmMaxCallsPerDay = 20;
    public int llmMaxTokensPerMessage = 512;
    public String llmFallback = LLM_FALLBACK_RULES_ONLY;
    public int llmCallsToday = 0;
    public int llmDayOfYear = -1;
    public float llmThreshold = 0.75f;

    public int maxNotificationsPerMinute = 10;
    public int quietHoursStart = 23;
    public int quietHoursEnd = 7;
    public boolean quietHoursEnabled = false;

    public static SmartMonitorConfig defaults() {
        SmartMonitorConfig config = new SmartMonitorConfig();
        SmartMonitorRule keywordRule = new SmartMonitorRule();
        keywordRule.ruleId = "keyword-default";
        keywordRule.name = "Keyword Rule";
        keywordRule.type = SmartMonitorRule.TYPE_KEYWORD;
        keywordRule.includeKeywords.add("alert");
        keywordRule.includeKeywords.add("urgent");
        keywordRule.includeKeywords.add("incident");
        keywordRule.order = 0;
        keywordRule.severity = SmartMonitorSeverity.NORMAL;

        SmartMonitorRule regexRule = new SmartMonitorRule();
        regexRule.ruleId = "regex-default";
        regexRule.name = "Regex Rule";
        regexRule.type = SmartMonitorRule.TYPE_REGEX;
        regexRule.regexList.add("(?i)\\b(error|fail(ed)?|panic)\\b");
        regexRule.order = 1;
        regexRule.severity = SmartMonitorSeverity.CRITICAL;
        regexRule.enabled = false;

        SmartMonitorRule llmRule = new SmartMonitorRule();
        llmRule.ruleId = "llm-topic-default";
        llmRule.name = "LLM Topic Rule";
        llmRule.type = SmartMonitorRule.TYPE_LLM_TOPIC;
        llmRule.order = 2;
        llmRule.severity = SmartMonitorSeverity.NORMAL;
        llmRule.enabled = false;

        config.rules.add(keywordRule);
        config.rules.add(regexRule);
        config.rules.add(llmRule);
        return config;
    }
}
