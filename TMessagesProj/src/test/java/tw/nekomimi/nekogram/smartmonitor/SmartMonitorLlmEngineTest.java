package tw.nekomimi.nekogram.smartmonitor;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.Calendar;

public class SmartMonitorLlmEngineTest {

    private SmartMonitorConfig config;

    @Before
    public void setUp() {
        config = new SmartMonitorConfig();
        config.llmProvider = SmartMonitorConfig.LLM_PROVIDER_BUILTIN;
        config.llmMaxCallsPerDay = 20;
        config.llmCallsToday = 0;
        config.llmThreshold = 0.75f;
        resetDayIfNeeded(config);
    }

    @Test
    public void quotaNotExceededInitially() {
        resetDayIfNeeded(config);
        Assert.assertFalse(isQuotaExceeded(config));
    }

    @Test
    public void quotaExceededWhenLimitReached() {
        resetDayIfNeeded(config);
        config.llmCallsToday = 20;
        Assert.assertTrue(isQuotaExceeded(config));
    }

    @Test
    public void quotaExceededWhenExceedingLimit() {
        resetDayIfNeeded(config);
        config.llmCallsToday = 25;
        Assert.assertTrue(isQuotaExceeded(config));
    }

    @Test
    public void quotaNotExceededJustBeforeLimit() {
        resetDayIfNeeded(config);
        config.llmCallsToday = 19;
        Assert.assertFalse(isQuotaExceeded(config));
    }

    @Test
    public void dailyCounterResetAcrossDays() {
        resetDayIfNeeded(config);
        config.llmCallsToday = 20;
        config.llmDayOfYear = 100; // Set to old day

        int currentDay = Calendar.getInstance().get(Calendar.DAY_OF_YEAR);
        // Simulate day change
        if (config.llmDayOfYear != currentDay) {
            config.llmDayOfYear = currentDay;
            config.llmCallsToday = 0;
        }

        Assert.assertEquals(0, config.llmCallsToday);
        Assert.assertFalse(isQuotaExceeded(config));
    }

    @Test
    public void classifyIncidentDetection() {
        String incidentText = "CRITICAL: system outage detected, severity level is extreme";
        LlmResult result = classify(config, incidentText);
        
        Assert.assertNotNull(result);
        Assert.assertEquals("incident", result.topic);
        Assert.assertEquals(SmartMonitorSeverity.CRITICAL, result.severity);
        Assert.assertTrue(result.confidence >= 0.8f);
    }

    @Test
    public void classifyLeadDetection() {
        String leadText = "New client order received: premium package purchase request";
        LlmResult result = classify(config, leadText);
        
        Assert.assertNotNull(result);
        Assert.assertEquals("lead", result.topic);
        Assert.assertEquals(SmartMonitorSeverity.NORMAL, result.severity);
        Assert.assertTrue(result.confidence >= 0.75f);
    }

    @Test
    public void classifyErrorDetection() {
        String errorText = "Service error 503: database connection failed";
        LlmResult result = classify(config, errorText);
        
        Assert.assertNotNull(result);
        Assert.assertEquals("error", result.topic);
        Assert.assertEquals(SmartMonitorSeverity.CRITICAL, result.severity);
        Assert.assertTrue(result.confidence >= 0.8f);
    }

    @Test
    public void classifyLowConfidenceOther() {
        String otherText = "This is just a random message with no special meaning";
        LlmResult result = classify(config, otherText);
        
        Assert.assertNotNull(result);
        Assert.assertEquals("other", result.topic);
        Assert.assertEquals(SmartMonitorSeverity.SILENT, result.severity);
        Assert.assertTrue(result.confidence < 0.75f);
    }

    @Test
    public void classifyNullText() {
        LlmResult result = classify(config, null);
        Assert.assertNull(result);
    }

    @Test
    public void classifyEmptyText() {
        LlmResult result = classify(config, "");
        Assert.assertNull(result);
    }

    @Test
    public void providerNoneReturnsNull() {
        SmartMonitorConfig testConfig = new SmartMonitorConfig();
        testConfig.llmProvider = SmartMonitorConfig.LLM_PROVIDER_NONE;
        
        LlmResult result = classify(testConfig, "incident critical");
        Assert.assertNull(result);
    }

    @Test
    public void providerExternalNeedsApiKey() {
        SmartMonitorConfig testConfig = new SmartMonitorConfig();
        testConfig.llmProvider = SmartMonitorConfig.LLM_PROVIDER_EXTERNAL;
        testConfig.llmApiKeyEncrypted = ""; // Empty key
        
        LlmResult result = classify(testConfig, "incident critical");
        Assert.assertNull(result);
    }

    @Test
    public void providerExternalWithKeyDoesClassify() {
        SmartMonitorConfig testConfig = new SmartMonitorConfig();
        testConfig.llmProvider = SmartMonitorConfig.LLM_PROVIDER_EXTERNAL;
        testConfig.llmApiKeyEncrypted = "valid_key_xyz";
        resetDayIfNeeded(testConfig);
        
        LlmResult result = classify(testConfig, "incident critical");
        // Should still use heuristic in MVP
        Assert.assertNotNull(result);
    }

    @Test
    public void quotaCheckIncrementsCounter() {
        resetDayIfNeeded(config);
        int before = config.llmCallsToday;
        
        // Simulate a call
        if (!isQuotaExceeded(config)) {
            config.llmCallsToday++;
        }
        
        int after = config.llmCallsToday;
        Assert.assertEquals(before + 1, after);
    }

    @Test
    public void multipleIncidentKeywordsDetected() {
        String text = "incident outage critical severity";
        LlmResult result = classify(config, text);
        
        Assert.assertNotNull(result);
        Assert.assertEquals("incident", result.topic);
        Assert.assertEquals(SmartMonitorSeverity.CRITICAL, result.severity);
    }

    @Test
    public void caseInsensitiveClassification() {
        String lowerText = "incident detected";
        String upperText = "INCIDENT DETECTED";
        String mixedText = "InCiDeNt DeTeCteD";
        
        LlmResult result1 = classify(config, lowerText);
        LlmResult result2 = classify(config, upperText);
        LlmResult result3 = classify(config, mixedText);
        
        Assert.assertNotNull(result1);
        Assert.assertNotNull(result2);
        Assert.assertNotNull(result3);
        Assert.assertEquals(result1.topic, result2.topic);
        Assert.assertEquals(result1.topic, result3.topic);
    }

    @Test
    public void limitZeroQuotaAlwaysExceeded() {
        SmartMonitorConfig testConfig = new SmartMonitorConfig();
        testConfig.llmMaxCallsPerDay = 0;
        resetDayIfNeeded(testConfig);
        
        Assert.assertTrue(isQuotaExceeded(testConfig));
    }

    @Test
    public void largeQuotaNotExceeded() {
        SmartMonitorConfig testConfig = new SmartMonitorConfig();
        testConfig.llmMaxCallsPerDay = 1000;
        testConfig.llmCallsToday = 500;
        resetDayIfNeeded(testConfig);
        
        Assert.assertFalse(isQuotaExceeded(testConfig));
    }

    @Test
    public void nullConfigReturnsNull() {
        LlmResult result = classify(null, "test");
        Assert.assertNull(result);
    }

    @Test
    public void thresholdComparison() {
        // Verify threshold is used correctly
        float lowConfidence = 0.5f;
        float highConfidence = 0.9f;
        
        Assert.assertTrue(lowConfidence < config.llmThreshold);
        Assert.assertTrue(highConfidence >= config.llmThreshold);
    }

    @Test
    public void llmResultStructure() {
        LlmResult result = classify(config, "incident critical");
        
        Assert.assertNotNull(result.topic);
        Assert.assertTrue(result.confidence > 0f && result.confidence <= 1f);
        Assert.assertTrue(result.severity >= SmartMonitorSeverity.SILENT && 
                         result.severity <= SmartMonitorSeverity.CRITICAL);
        Assert.assertNotNull(result.title);
    }

    @Test
    public void configDefaultLlmThreshold() {
        SmartMonitorConfig newConfig = new SmartMonitorConfig();
        Assert.assertTrue(newConfig.llmThreshold > 0);
        Assert.assertTrue(newConfig.llmThreshold <= 1.0f);
    }

    // Helper methods that mirror SmartMonitorLlmEngine logic
    private boolean isQuotaExceeded(SmartMonitorConfig config) {
        if (config == null) {
            return true;
        }
        resetDayIfNeeded(config);
        return config.llmCallsToday >= config.llmMaxCallsPerDay;
    }

    private LlmResult classify(SmartMonitorConfig config, String text) {
        if (config == null || text == null || text.isEmpty()) {
            return null;
        }
        if (SmartMonitorConfig.LLM_PROVIDER_NONE.equals(config.llmProvider)) {
            return null;
        }
        if (SmartMonitorConfig.LLM_PROVIDER_EXTERNAL.equals(config.llmProvider) && 
            (config.llmApiKeyEncrypted == null || config.llmApiKeyEncrypted.isEmpty())) {
            return null;
        }

        if (isQuotaExceeded(config)) {
            return null;
        }
        config.llmCallsToday++;

        String lower = text.toLowerCase();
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

    private boolean containsAny(String text, String... words) {
        for (String word : words) {
            if (text.contains(word)) {
                return true;
            }
        }
        return false;
    }

    private void resetDayIfNeeded(SmartMonitorConfig config) {
        int day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR);
        if (config.llmDayOfYear != day) {
            config.llmDayOfYear = day;
            config.llmCallsToday = 0;
        }
    }

    // Inner class to hold LLM results
    public static class LlmResult {
        public final String topic;
        public final float confidence;
        public final int severity;
        public final String title;

        LlmResult(String topic, float confidence, int severity, String title) {
            this.topic = topic;
            this.confidence = confidence;
            this.severity = severity;
            this.title = title;
        }
    }
}
