package tw.nekomimi.nekogram.smartmonitor;

import android.text.TextUtils;

import org.telegram.messenger.MessageObject;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public final class SmartMonitorProcessor {

    public SmartMonitorEvent process(int account, MessageObject messageObject, SmartMonitorConfig config) {
        if (messageObject == null || config == null || !config.enabled) {
            return null;
        }
        long sourceId = messageObject.getDialogId();
        SmartMonitorSource source = SmartMonitorConfigHelper.findSource(config, sourceId);
        if (source == null || !source.enabled) {
            return null;
        }

        String text = extractText(messageObject);
        if (TextUtils.isEmpty(text)) {
            return null;
        }

        if (config.rules == null || config.rules.isEmpty()) {
            return null;
        }
        List<SmartMonitorRule> orderedRules = new ArrayList<>();
        for (SmartMonitorRule rule : config.rules) {
            if (rule != null) {
                orderedRules.add(rule);
            }
        }
        orderedRules.sort(Comparator.comparingInt(rule -> rule.order));
        for (SmartMonitorRule rule : orderedRules) {
            if (!rule.enabled) {
                continue;
            }
            if (!rule.appliesToSource(sourceId)) {
                continue;
            }
            if (rule.type == SmartMonitorRule.TYPE_LLM_TOPIC) {
                if (SmartMonitorLlmEngine.isQuotaExceeded(config)) {
                    if (SmartMonitorConfig.LLM_FALLBACK_SKIP_SILENT.equals(config.llmFallback)) {
                        SmartMonitorEvent fallbackEvent = createEvent(account, sourceId, messageObject, text, config, rule, source);
                        fallbackEvent.severity = SmartMonitorSeverity.SILENT;
                        fallbackEvent.title = "LLM quota exceeded";
                        fallbackEvent.matchedRuleId = rule.ruleId + ":quota";
                        return fallbackEvent;
                    }
                    continue;
                }
                SmartMonitorLlmEngine.LlmResult llmResult = SmartMonitorLlmEngine.classify(config, text);
                SmartMonitorStorage.saveConfig(config);
                if (llmResult == null || llmResult.confidence < config.llmThreshold) {
                    continue;
                }
                SmartMonitorEvent event = createEvent(account, sourceId, messageObject, text, config, rule, source);
                event.severity = llmResult.severity;
                event.title = llmResult.title;
                event.matchedRuleId = rule.ruleId + ":" + llmResult.topic;
                return event;
            }
            if (!rule.matches(text)) {
                continue;
            }
            return createEvent(account, sourceId, messageObject, text, config, rule, source);
        }
        return null;
    }

    private SmartMonitorEvent createEvent(int account, long sourceId, MessageObject messageObject, String text, SmartMonitorConfig config, SmartMonitorRule rule, SmartMonitorSource source) {
        SmartMonitorEvent event = new SmartMonitorEvent();
        event.eventId = UUID.randomUUID().toString();
        event.timestamp = System.currentTimeMillis();
        event.account = account;
        event.sourceId = sourceId;
        event.messageId = messageObject.getId();
        event.matchedRuleId = rule.ruleId;
        int baseSeverity = rule.severity == SmartMonitorSeverity.NORMAL && source != null ? source.defaultSeverity : rule.severity;
        if (source != null) {
            baseSeverity += source.severityBoost;
        }
        event.severity = Math.max(SmartMonitorSeverity.SILENT, Math.min(SmartMonitorSeverity.CRITICAL, baseSeverity));
        event.title = rule.name;
        event.snippet = buildSnippet(text, config);
        return event;
    }

    private String extractText(MessageObject messageObject) {
        if (!TextUtils.isEmpty(messageObject.messageText)) {
            return String.valueOf(messageObject.messageText);
        }
        if (messageObject.messageOwner != null && !TextUtils.isEmpty(messageObject.messageOwner.message)) {
            return messageObject.messageOwner.message;
        }
        return "";
    }

    private String buildSnippet(String text, SmartMonitorConfig config) {
        int limit = config.privacyMode ? Math.min(200, config.snippetLimit) : Math.max(200, config.snippetLimit);
        if (TextUtils.isEmpty(text) || text.length() <= limit) {
            return text;
        }
        return text.substring(0, limit);
    }
}
