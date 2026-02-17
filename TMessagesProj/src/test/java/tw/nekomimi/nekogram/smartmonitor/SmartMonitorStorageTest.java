package tw.nekomimi.nekogram.smartmonitor;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.util.List;

public class SmartMonitorStorageTest {

    private Gson gson;

    @Before
    public void setUp() {
        gson = new GsonBuilder().create();
    }

    @Test
    public void defaultConfigIsNotNull() {
        SmartMonitorConfig config = SmartMonitorConfig.defaults();
        Assert.assertNotNull(config);
    }

    @Test
    public void defaultConfigContainsThreeRules() {
        SmartMonitorConfig config = SmartMonitorConfig.defaults();
        Assert.assertNotNull(config.rules);
        Assert.assertEquals(3, config.rules.size());
    }

    @Test
    public void defaultConfigHasKeywordRuleEnabled() {
        SmartMonitorConfig config = SmartMonitorConfig.defaults();
        SmartMonitorRule keywordRule = null;
        for (SmartMonitorRule rule : config.rules) {
            if (rule != null && rule.type == SmartMonitorRule.TYPE_KEYWORD) {
                keywordRule = rule;
                break;
            }
        }
        Assert.assertNotNull(keywordRule);
        Assert.assertTrue(keywordRule.enabled);
        Assert.assertTrue(keywordRule.includeKeywords.size() > 0);
    }

    @Test
    public void defaultConfigHasLlmRuleDisabled() {
        SmartMonitorConfig config = SmartMonitorConfig.defaults();
        SmartMonitorRule llmRule = null;
        for (SmartMonitorRule rule : config.rules) {
            if (rule != null && rule.type == SmartMonitorRule.TYPE_LLM_TOPIC) {
                llmRule = rule;
                break;
            }
        }
        Assert.assertNotNull(llmRule);
        Assert.assertFalse(llmRule.enabled);
    }

    @Test
    public void configSerializationPreservesStructure() {
        SmartMonitorConfig original = SmartMonitorConfig.defaults();
        original.enabled = true;
        original.privacyMode = true;
        original.monitoredSources.add(-100L);
        original.monitoredSources.add(-200L);

        String json = gson.toJson(original);
        Assert.assertFalse(json.isEmpty());

        SmartMonitorConfig restored = gson.fromJson(json, SmartMonitorConfig.class);
        Assert.assertNotNull(restored);
        Assert.assertTrue(restored.enabled);
        Assert.assertTrue(restored.privacyMode);
        Assert.assertTrue(restored.monitoredSources.contains(-100L));
        Assert.assertTrue(restored.monitoredSources.contains(-200L));
    }

    @Test
    public void configSerializationPreservesRules() {
        SmartMonitorConfig config = new SmartMonitorConfig();
        SmartMonitorRule rule = new SmartMonitorRule();
        rule.ruleId = "test-rule";
        rule.name = "Test";
        rule.type = SmartMonitorRule.TYPE_KEYWORD;
        rule.order = 0;
        rule.severity = SmartMonitorSeverity.CRITICAL;
        rule.includeKeywords.add("alert");
        rule.excludeKeywords.add("ignore");
        config.rules.add(rule);

        String json = gson.toJson(config);
        SmartMonitorConfig restored = gson.fromJson(json, SmartMonitorConfig.class);
        
        Assert.assertNotNull(restored.rules);
        Assert.assertEquals(1, restored.rules.size());
        SmartMonitorRule restoredRule = restored.rules.get(0);
        Assert.assertEquals("test-rule", restoredRule.ruleId);
        Assert.assertEquals(SmartMonitorSeverity.CRITICAL, restoredRule.severity);
        Assert.assertTrue(restoredRule.includeKeywords.contains("alert"));
        Assert.assertTrue(restoredRule.excludeKeywords.contains("ignore"));
    }

    @Test
    public void configSerializationPreservesLlmSettings() {
        SmartMonitorConfig config = new SmartMonitorConfig();
        config.llmProvider = SmartMonitorConfig.LLM_PROVIDER_EXTERNAL;
        config.llmApiKeyEncrypted = "test_key_123";
        config.llmMaxCallsPerDay = 50;
        config.llmFallback = SmartMonitorConfig.LLM_FALLBACK_SKIP_SILENT;

        String json = gson.toJson(config);
        SmartMonitorConfig restored = gson.fromJson(json, SmartMonitorConfig.class);

        Assert.assertEquals(SmartMonitorConfig.LLM_PROVIDER_EXTERNAL, restored.llmProvider);
        Assert.assertEquals("test_key_123", restored.llmApiKeyEncrypted);
        Assert.assertEquals(50, restored.llmMaxCallsPerDay);
        Assert.assertEquals(SmartMonitorConfig.LLM_FALLBACK_SKIP_SILENT, restored.llmFallback);
    }

    @Test
    public void eventSerializationPreservesData() {
        SmartMonitorEvent event = new SmartMonitorEvent();
        event.eventId = "evt-123";
        event.timestamp = System.currentTimeMillis();
        event.account = 0;
        event.sourceId = -100;
        event.messageId = 42;
        event.matchedRuleId = "rule-1";
        event.severity = SmartMonitorSeverity.CRITICAL;
        event.title = "Critical Alert";
        event.snippet = "test snippet";
        event.status = SmartMonitorEvent.STATUS_UNREAD;

        String json = gson.toJson(event);
        SmartMonitorEvent restored = gson.fromJson(json, SmartMonitorEvent.class);

        Assert.assertEquals("evt-123", restored.eventId);
        Assert.assertEquals(event.timestamp, restored.timestamp);
        Assert.assertEquals(0, restored.account);
        Assert.assertEquals(-100, restored.sourceId);
        Assert.assertEquals(42, restored.messageId);
        Assert.assertEquals("rule-1", restored.matchedRuleId);
        Assert.assertEquals(SmartMonitorSeverity.CRITICAL, restored.severity);
        Assert.assertEquals("Critical Alert", restored.title);
        Assert.assertEquals("test snippet", restored.snippet);
        Assert.assertEquals(SmartMonitorEvent.STATUS_UNREAD, restored.status);
    }

    @Test
    public void payloadExportImportRoundTrip() {
        SmartMonitorPayload original = new SmartMonitorPayload();
        original.config = SmartMonitorConfig.defaults();
        original.config.enabled = true;

        SmartMonitorEvent evt1 = new SmartMonitorEvent();
        evt1.eventId = "evt1";
        evt1.sourceId = -100;
        evt1.title = "Test Event 1";
        original.events.add(evt1);

        SmartMonitorEvent evt2 = new SmartMonitorEvent();
        evt2.eventId = "evt2";
        evt2.sourceId = -200;
        evt2.title = "Test Event 2";
        original.events.add(evt2);

        String json = gson.toJson(original);
        Assert.assertFalse(json.isEmpty());

        SmartMonitorPayload restored = gson.fromJson(json, SmartMonitorPayload.class);
        Assert.assertNotNull(restored.config);
        Assert.assertTrue(restored.config.enabled);
        Assert.assertEquals(2, restored.events.size());
        Assert.assertEquals("evt1", restored.events.get(0).eventId);
        Assert.assertEquals("evt2", restored.events.get(1).eventId);
    }

    @Test
    public void sourceConfigPreserved() {
        SmartMonitorConfig config = new SmartMonitorConfig();
        
        SmartMonitorSource source1 = new SmartMonitorSource();
        source1.sourceId = -100;
        source1.title = "Test Channel";
        source1.enabled = true;
        source1.defaultSeverity = SmartMonitorSeverity.CRITICAL;
        source1.severityBoost = 1;
        source1.bypassQuietHours = true;
        source1.bypassRateLimit = false;
        config.sources.add(source1);

        String json = gson.toJson(config);
        SmartMonitorConfig restored = gson.fromJson(json, SmartMonitorConfig.class);

        Assert.assertEquals(1, restored.sources.size());
        SmartMonitorSource restoredSource = restored.sources.get(0);
        Assert.assertEquals(-100, restoredSource.sourceId);
        Assert.assertEquals("Test Channel", restoredSource.title);
        Assert.assertTrue(restoredSource.enabled);
        Assert.assertEquals(SmartMonitorSeverity.CRITICAL, restoredSource.defaultSeverity);
        Assert.assertEquals(1, restoredSource.severityBoost);
        Assert.assertTrue(restoredSource.bypassQuietHours);
        Assert.assertFalse(restoredSource.bypassRateLimit);
    }

    @Test
    public void ruleWithSourceScopePreserved() {
        SmartMonitorRule rule = new SmartMonitorRule();
        rule.ruleId = "scoped-rule";
        rule.type = SmartMonitorRule.TYPE_KEYWORD;
        rule.includeSourceIds.add(-100L);
        rule.includeSourceIds.add(-200L);
        rule.excludeSourceIds.add(-300L);

        String json = gson.toJson(rule);
        SmartMonitorRule restored = gson.fromJson(json, SmartMonitorRule.class);

        Assert.assertEquals(2, restored.includeSourceIds.size());
        Assert.assertTrue(restored.includeSourceIds.contains(-100L));
        Assert.assertTrue(restored.includeSourceIds.contains(-200L));
        Assert.assertEquals(1, restored.excludeSourceIds.size());
        Assert.assertTrue(restored.excludeSourceIds.contains(-300L));
    }

    @Test
    public void configQuietHoursPreserved() {
        SmartMonitorConfig config = new SmartMonitorConfig();
        config.quietHoursEnabled = true;
        config.quietHoursStart = 22;
        config.quietHoursEnd = 8;

        String json = gson.toJson(config);
        SmartMonitorConfig restored = gson.fromJson(json, SmartMonitorConfig.class);

        Assert.assertTrue(restored.quietHoursEnabled);
        Assert.assertEquals(22, restored.quietHoursStart);
        Assert.assertEquals(8, restored.quietHoursEnd);
    }

    @Test
    public void emptyConfigDeserializes() {
        String emptyJson = "{}";
        SmartMonitorConfig restored = gson.fromJson(emptyJson, SmartMonitorConfig.class);
        Assert.assertNotNull(restored);
        // Should have default values
        Assert.assertNotNull(restored.sources);
        Assert.assertNotNull(restored.monitoredSources);
        Assert.assertNotNull(restored.rules);
    }

    @Test
    public void configWithNullFieldsDeserializes() {
        SmartMonitorConfig config = new SmartMonitorConfig();
        config.sources = null;
        config.rules = null;
        config.monitoredSources = null;

        String json = gson.toJson(config);
        SmartMonitorConfig restored = gson.fromJson(json, SmartMonitorConfig.class);
        Assert.assertNotNull(restored);
    }

    @Test
    public void multipleEventsSerializeCorrectly() {
        SmartMonitorPayload payload = new SmartMonitorPayload();
        
        for (int i = 0; i < 5; i++) {
            SmartMonitorEvent event = new SmartMonitorEvent();
            event.eventId = "evt-" + i;
            event.timestamp = System.currentTimeMillis() + i * 1000;
            event.severity = i % 2 == 0 ? SmartMonitorSeverity.CRITICAL : SmartMonitorSeverity.NORMAL;
            payload.events.add(event);
        }

        String json = gson.toJson(payload);
        SmartMonitorPayload restored = gson.fromJson(json, SmartMonitorPayload.class);

        Assert.assertEquals(5, restored.events.size());
        for (int i = 0; i < 5; i++) {
            Assert.assertEquals("evt-" + i, restored.events.get(i).eventId);
        }
    }
}
