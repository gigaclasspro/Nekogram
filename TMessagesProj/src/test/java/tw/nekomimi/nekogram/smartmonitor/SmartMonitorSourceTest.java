package tw.nekomimi.nekogram.smartmonitor;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

public class SmartMonitorSourceTest {

    private SmartMonitorSource source;

    @Before
    public void setUp() {
        source = new SmartMonitorSource();
    }

    @Test
    public void sourceInitialization() {
        Assert.assertTrue(source.enabled);
        Assert.assertEquals(SmartMonitorSeverity.NORMAL, source.defaultSeverity);
        Assert.assertEquals(0, source.severityBoost);
        Assert.assertFalse(source.bypassQuietHours);
        Assert.assertFalse(source.bypassRateLimit);
    }

    @Test
    public void sourceIdAssignment() {
        source.sourceId = -100;
        Assert.assertEquals(-100, source.sourceId);
    }

    @Test
    public void sourceTitleAssignment() {
        source.title = "My Channel";
        Assert.assertEquals("My Channel", source.title);
    }

    @Test
    public void sourceEnabledToggle() {
        Assert.assertTrue(source.enabled);
        source.enabled = false;
        Assert.assertFalse(source.enabled);
        source.enabled = true;
        Assert.assertTrue(source.enabled);
    }

    @Test
    public void sourceDefaultSeverityChange() {
        Assert.assertEquals(SmartMonitorSeverity.NORMAL, source.defaultSeverity);
        source.defaultSeverity = SmartMonitorSeverity.CRITICAL;
        Assert.assertEquals(SmartMonitorSeverity.CRITICAL, source.defaultSeverity);
    }

    @Test
    public void sourceSeverityBoostRange() {
        source.severityBoost = -1;
        Assert.assertEquals(-1, source.severityBoost);
        
        source.severityBoost = 0;
        Assert.assertEquals(0, source.severityBoost);
        
        source.severityBoost = 1;
        Assert.assertEquals(1, source.severityBoost);
    }

    @Test
    public void sourceBypassQuietHours() {
        Assert.assertFalse(source.bypassQuietHours);
        source.bypassQuietHours = true;
        Assert.assertTrue(source.bypassQuietHours);
    }

    @Test
    public void sourceBypassRateLimit() {
        Assert.assertFalse(source.bypassRateLimit);
        source.bypassRateLimit = true;
        Assert.assertTrue(source.bypassRateLimit);
    }

    @Test
    public void sourceCompleteConfiguration() {
        source.sourceId = -100;
        source.title = "Important Channel";
        source.enabled = true;
        source.defaultSeverity = SmartMonitorSeverity.CRITICAL;
        source.severityBoost = 1;
        source.bypassQuietHours = true;
        source.bypassRateLimit = false;

        Assert.assertEquals(-100, source.sourceId);
        Assert.assertEquals("Important Channel", source.title);
        Assert.assertTrue(source.enabled);
        Assert.assertEquals(SmartMonitorSeverity.CRITICAL, source.defaultSeverity);
        Assert.assertEquals(1, source.severityBoost);
        Assert.assertTrue(source.bypassQuietHours);
        Assert.assertFalse(source.bypassRateLimit);
    }

    @Test
    public void severityLevels() {
        Assert.assertEquals(0, SmartMonitorSeverity.SILENT);
        Assert.assertEquals(1, SmartMonitorSeverity.NORMAL);
        Assert.assertEquals(2, SmartMonitorSeverity.CRITICAL);
    }

    @Test
    public void eventStatusTypes() {
        Assert.assertEquals(0, SmartMonitorEvent.STATUS_UNREAD);
        Assert.assertEquals(1, SmartMonitorEvent.STATUS_READ);
    }

    @Test
    public void eventInitialization() {
        SmartMonitorEvent event = new SmartMonitorEvent();
        Assert.assertEquals(SmartMonitorEvent.STATUS_UNREAD, event.status);
    }

    @Test
    public void eventCompletion() {
        SmartMonitorEvent event = new SmartMonitorEvent();
        event.eventId = "evt-123";
        event.timestamp = 1234567890L;
        event.account = 0;
        event.sourceId = -100;
        event.messageId = 42;
        event.matchedRuleId = "rule-1";
        event.severity = SmartMonitorSeverity.CRITICAL;
        event.title = "Critical Alert";
        event.snippet = "Something critical";
        event.status = SmartMonitorEvent.STATUS_READ;

        Assert.assertEquals("evt-123", event.eventId);
        Assert.assertEquals(1234567890L, event.timestamp);
        Assert.assertEquals(0, event.account);
        Assert.assertEquals(-100, event.sourceId);
        Assert.assertEquals(42, event.messageId);
        Assert.assertEquals("rule-1", event.matchedRuleId);
        Assert.assertEquals(SmartMonitorSeverity.CRITICAL, event.severity);
        Assert.assertEquals("Critical Alert", event.title);
        Assert.assertEquals("Something critical", event.snippet);
        Assert.assertEquals(SmartMonitorEvent.STATUS_READ, event.status);
    }

    @Test
    public void ruleTypeConstants() {
        Assert.assertEquals(0, SmartMonitorRule.TYPE_KEYWORD);
        Assert.assertEquals(1, SmartMonitorRule.TYPE_REGEX);
        Assert.assertEquals(2, SmartMonitorRule.TYPE_LLM_TOPIC);
    }

    @Test
    public void ruleInitialization() {
        SmartMonitorRule rule = new SmartMonitorRule();
        Assert.assertTrue(rule.enabled);
        Assert.assertEquals(SmartMonitorSeverity.NORMAL, rule.severity);
        Assert.assertEquals(SmartMonitorRule.TYPE_KEYWORD, rule.type);
        Assert.assertTrue(rule.includeKeywords != null);
        Assert.assertTrue(rule.excludeKeywords != null);
        Assert.assertTrue(rule.regexList != null);
        Assert.assertTrue(rule.includeSourceIds != null);
        Assert.assertTrue(rule.excludeSourceIds != null);
    }

    @Test
    public void llmProviderConstants() {
        Assert.assertEquals("none", SmartMonitorConfig.LLM_PROVIDER_NONE);
        Assert.assertEquals("external", SmartMonitorConfig.LLM_PROVIDER_EXTERNAL);
        Assert.assertEquals("builtin", SmartMonitorConfig.LLM_PROVIDER_BUILTIN);
    }

    @Test
    public void llmFallbackConstants() {
        Assert.assertEquals("skip_silent", SmartMonitorConfig.LLM_FALLBACK_SKIP_SILENT);
        Assert.assertEquals("rules_only", SmartMonitorConfig.LLM_FALLBACK_RULES_ONLY);
    }

    @Test
    public void configInitialization() {
        SmartMonitorConfig config = new SmartMonitorConfig();
        Assert.assertFalse(config.enabled);
        Assert.assertFalse(config.debugLog);
        Assert.assertTrue(config.privacyMode);
        Assert.assertEquals(200, config.snippetLimit);
        Assert.assertEquals(200, config.maxStoredEvents);
        Assert.assertEquals(SmartMonitorConfig.LLM_PROVIDER_NONE, config.llmProvider);
        Assert.assertEquals("", config.llmApiKeyEncrypted);
        Assert.assertEquals(20, config.llmMaxCallsPerDay);
        Assert.assertEquals(10, config.maxNotificationsPerMinute);
        Assert.assertFalse(config.quietHoursEnabled);
    }

    @Test
    public void sourceNegativeId() {
        source.sourceId = -9223372036854775808L; // Min long
        Assert.assertEquals(-9223372036854775808L, source.sourceId);
    }

    @Test
    public void sourcePositiveId() {
        source.sourceId = 9223372036854775807L; // Max long
        Assert.assertEquals(9223372036854775807L, source.sourceId);
    }

    @Test
    public void sourceZeroId() {
        source.sourceId = 0;
        Assert.assertEquals(0, source.sourceId);
    }

    @Test
    public void multipleSourceInstances() {
        SmartMonitorSource source1 = new SmartMonitorSource();
        SmartMonitorSource source2 = new SmartMonitorSource();

        source1.sourceId = -100;
        source1.title = "Chat 1";

        source2.sourceId = -200;
        source2.title = "Chat 2";

        Assert.assertEquals(-100, source1.sourceId);
        Assert.assertEquals(-200, source2.sourceId);
        Assert.assertEquals("Chat 1", source1.title);
        Assert.assertEquals("Chat 2", source2.title);
    }

    @Test
    public void eventTimestampAccuracy() {
        SmartMonitorEvent event1 = new SmartMonitorEvent();
        long t1 = System.currentTimeMillis();
        event1.timestamp = t1;

        SmartMonitorEvent event2 = new SmartMonitorEvent();
        long t2 = System.currentTimeMillis();
        event2.timestamp = t2;

        Assert.assertTrue(event1.timestamp <= event2.timestamp);
    }
}
