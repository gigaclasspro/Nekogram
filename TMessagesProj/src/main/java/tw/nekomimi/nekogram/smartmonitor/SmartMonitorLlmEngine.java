package tw.nekomimi.nekogram.smartmonitor;

import android.text.TextUtils;

import java.util.Calendar;
import java.util.Locale;

final class SmartMonitorLlmEngine {

    static boolean isQuotaExceeded(SmartMonitorConfig config) {
        if (config == null) {
            return true;
        }
        resetDailyCounterIfNeeded(config);
        return config.llmCallsToday >= config.llmMaxCallsPerDay;
    }

    static LlmResult classify(SmartMonitorConfig config, String text) {
        if (config == null || TextUtils.isEmpty(text)) {
            return null;
        }
        if (SmartMonitorConfig.LLM_PROVIDER_NONE.equals(config.llmProvider)) {
            return null;
        }
        if (SmartMonitorConfig.LLM_PROVIDER_EXTERNAL.equals(config.llmProvider) && TextUtils.isEmpty(config.llmApiKeyEncrypted)) {
            return null;
        }

        if (isQuotaExceeded(config)) {
            return null;
        }
        config.llmCallsToday++;

        String lower = text.toLowerCase(Locale.US);
        if (containsAny(lower, "incident", "outage", "sev", "critical")) {
            return new LlmResult("incident", 0.92f, SmartMonitorSeverity.CRITICAL, "Incident detected");
        }
        if (containsAny(lower, "order", "lead", "buy", "client", "price")) {
            return new LlmResult("lead", 0.84f, SmartMonitorSeverity.NORMAL, "Potential lead");
        }
        if (containsAny(lower, "error", "failed", "failure", "exception")) {
            return new LlmResult("error", 0.88f, SmartMonitorSeverity.CRITICAL, "Error signal");
        }
        return new LlmResult("other", 0.4f, SmartMonitorSeverity.SILENT, "Low confidence");
    }

    private static boolean containsAny(String text, String... words) {
        for (String word : words) {
            if (text.contains(word)) {
                return true;
            }
        }
        return false;
    }

    private static void resetDailyCounterIfNeeded(SmartMonitorConfig config) {
        int day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR);
        if (config.llmDayOfYear != day) {
            config.llmDayOfYear = day;
            config.llmCallsToday = 0;
        }
    }

    static final class LlmResult {
        final String topic;
        final float confidence;
        final int severity;
        final String title;

        LlmResult(String topic, float confidence, int severity, String title) {
            this.topic = topic;
            this.confidence = confidence;
            this.severity = severity;
            this.title = title;
        }
    }
}
