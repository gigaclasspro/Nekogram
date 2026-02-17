package tw.nekomimi.nekogram.smartmonitor;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.telegram.messenger.MessageObject;

import java.util.ArrayList;

public class SmartMonitorProcessorTest {

    private SmartMonitorProcessor processor;
    private SmartMonitorConfig config;

    @Before
    public void setUp() {
        processor = new SmartMonitorProcessor();
        config = new SmartMonitorConfig();
        config.enabled = true;
        config.snippetLimit = 200;
        config.privacyMode = false;
    }

    @Test
    public void processReturnsNullWhenDisabled() {
        config.enabled = false;
        SmartMonitorEvent event = processor.process(0, mockMessage(1, -100, "test"), config);
        Assert.assertNull(event);
    }

    @Test
    public void processReturnsNullWhenSourceNotMonitored() {
        SmartMonitorSource source = new SmartMonitorSource();
        source.sourceId = -100;
        source.enabled = false;
        config.sources.add(source);
        config.monitoredSources.add(-100L);

        SmartMonitorEvent event = processor.process(0, mockMessage(1, -100, "test"), config);
        Assert.assertNull(event);
    }

    @Test
    public void processReturnsNullWhenTextIsEmpty() {
        SmartMonitorSource source = new SmartMonitorSource();
        source.sourceId = -100;
        source.enabled = true;
        config.sources.add(source);
        config.monitoredSources.add(-100L);

        SmartMonitorEvent event = processor.process(0, mockMessage(1, -100, ""), config);
        Assert.assertNull(event);
    }

    @Test
    public void processReturnsNullWhenNoRulesConfigured() {
        SmartMonitorSource source = new SmartMonitorSource();
        source.sourceId = -100;
        source.enabled = true;
        config.sources.add(source);
        config.monitoredSources.add(-100L);
        config.rules.clear();

        SmartMonitorEvent event = processor.process(0, mockMessage(1, -100, "alert"), config);
        Assert.assertNull(event);
    }

    @Test
    public void processCreatesEventWhenKeywordMatches() {
        SmartMonitorSource source = new SmartMonitorSource();
        source.sourceId = -100;
        source.enabled = true;
        config.sources.add(source);
        config.monitoredSources.add(-100L);

        SmartMonitorRule rule = new SmartMonitorRule();
        rule.ruleId = "kw-rule";
        rule.type = SmartMonitorRule.TYPE_KEYWORD;
        rule.name = "Alert Rule";
        rule.enabled = true;
        rule.order = 0;
        rule.severity = SmartMonitorSeverity.NORMAL;
        rule.includeKeywords.add("alert");
        config.rules.add(rule);

        SmartMonitorEvent event = processor.process(0, mockMessage(1, -100, "This is an ALERT message"), config);
        Assert.assertNotNull(event);
        Assert.assertEquals("alert-rule", event.matchedRuleId);
        Assert.assertEquals(SmartMonitorSeverity.NORMAL, event.severity);
        Assert.assertEquals("Alert Rule", event.title);
    }

    @Test
    public void processAppliesSeverityBoostFromSource() {
        SmartMonitorSource source = new SmartMonitorSource();
        source.sourceId = -100;
        source.enabled = true;
        source.severityBoost = 1;
        config.sources.add(source);
        config.monitoredSources.add(-100L);

        SmartMonitorRule rule = new SmartMonitorRule();
        rule.ruleId = "kw-rule";
        rule.type = SmartMonitorRule.TYPE_KEYWORD;
        rule.name = "Test Rule";
        rule.enabled = true;
        rule.order = 0;
        rule.severity = SmartMonitorSeverity.NORMAL;
        rule.includeKeywords.add("test");
        config.rules.add(rule);

        SmartMonitorEvent event = processor.process(0, mockMessage(1, -100, "This is a test"), config);
        Assert.assertNotNull(event);
        // NORMAL (1) + boost (1) = CRITICAL (2)
        Assert.assertEquals(SmartMonitorSeverity.CRITICAL, event.severity);
    }

    @Test
    public void processCapsAtMaxSeverity() {
        SmartMonitorSource source = new SmartMonitorSource();
        source.sourceId = -100;
        source.enabled = true;
        source.severityBoost = 5; // Too high
        config.sources.add(source);
        config.monitoredSources.add(-100L);

        SmartMonitorRule rule = new SmartMonitorRule();
        rule.ruleId = "kw-rule";
        rule.type = SmartMonitorRule.TYPE_KEYWORD;
        rule.name = "Test Rule";
        rule.enabled = true;
        rule.order = 0;
        rule.severity = SmartMonitorSeverity.CRITICAL;
        rule.includeKeywords.add("test");
        config.rules.add(rule);

        SmartMonitorEvent event = processor.process(0, mockMessage(1, -100, "This is a test"), config);
        Assert.assertNotNull(event);
        // Should cap at CRITICAL
        Assert.assertEquals(SmartMonitorSeverity.CRITICAL, event.severity);
    }

    @Test
    public void processRulesOrderedByOrderField() {
        SmartMonitorSource source = new SmartMonitorSource();
        source.sourceId = -100;
        source.enabled = true;
        config.sources.add(source);
        config.monitoredSources.add(-100L);

        SmartMonitorRule rule1 = new SmartMonitorRule();
        rule1.ruleId = "second";
        rule1.type = SmartMonitorRule.TYPE_KEYWORD;
        rule1.order = 1;
        rule1.enabled = false;
        rule1.includeKeywords.add("urgent");
        config.rules.add(rule1);

        SmartMonitorRule rule2 = new SmartMonitorRule();
        rule2.ruleId = "first";
        rule2.type = SmartMonitorRule.TYPE_KEYWORD;
        rule2.order = 0;
        rule2.enabled = true;
        rule2.includeKeywords.add("alert");
        config.rules.add(rule2);

        SmartMonitorEvent event = processor.process(0, mockMessage(1, -100, "alert"), config);
        Assert.assertNotNull(event);
        // Should match first rule (by order), not second
        Assert.assertEquals("first", event.matchedRuleId);
    }

    @Test
    public void processRegexRuleMatches() {
        SmartMonitorSource source = new SmartMonitorSource();
        source.sourceId = -100;
        source.enabled = true;
        config.sources.add(source);
        config.monitoredSources.add(-100L);

        SmartMonitorRule rule = new SmartMonitorRule();
        rule.ruleId = "regex-rule";
        rule.type = SmartMonitorRule.TYPE_REGEX;
        rule.name = "Error Pattern";
        rule.enabled = true;
        rule.order = 0;
        rule.severity = SmartMonitorSeverity.CRITICAL;
        rule.regexList.add("error\\s+\\d+");
        config.rules.add(rule);

        SmartMonitorEvent event = processor.process(0, mockMessage(1, -100, "service error 503 failed"), config);
        Assert.assertNotNull(event);
        Assert.assertEquals(SmartMonitorSeverity.CRITICAL, event.severity);
    }

    @Test
    public void processSnippetLimitedInPrivacyMode() {
        SmartMonitorSource source = new SmartMonitorSource();
        source.sourceId = -100;
        source.enabled = true;
        config.sources.add(source);
        config.monitoredSources.add(-100L);
        config.privacyMode = true;
        config.snippetLimit = 50;

        SmartMonitorRule rule = new SmartMonitorRule();
        rule.ruleId = "kw-rule";
        rule.type = SmartMonitorRule.TYPE_KEYWORD;
        rule.enabled = true;
        rule.order = 0;
        rule.includeKeywords.add("alert");
        config.rules.add(rule);

        String longText = "alert " + "x".repeat(200);
        SmartMonitorEvent event = processor.process(0, mockMessage(1, -100, longText), config);
        Assert.assertNotNull(event);
        Assert.assertEquals(50, event.snippet.length());
    }

    @Test
    public void processEventConstructionComplete() {
        SmartMonitorSource source = new SmartMonitorSource();
        source.sourceId = -100;
        source.enabled = true;
        config.sources.add(source);
        config.monitoredSources.add(-100L);

        SmartMonitorRule rule = new SmartMonitorRule();
        rule.ruleId = "test-rule";
        rule.type = SmartMonitorRule.TYPE_KEYWORD;
        rule.name = "Test Rule Name";
        rule.enabled = true;
        rule.order = 0;
        rule.severity = SmartMonitorSeverity.CRITICAL;
        rule.includeKeywords.add("test");
        config.rules.add(rule);

        SmartMonitorEvent event = processor.process(0, mockMessage(42, -100, "this is a test message"), config);
        Assert.assertNotNull(event);
        Assert.assertNotNull(event.eventId);
        Assert.assertTrue(event.timestamp > 0);
        Assert.assertEquals(0, event.account);
        Assert.assertEquals(-100, event.sourceId);
        Assert.assertEquals(42, event.messageId);
        Assert.assertEquals("test-rule", event.matchedRuleId);
        Assert.assertEquals("Test Rule Name", event.title);
        Assert.assertNotNull(event.snippet);
        Assert.assertEquals(SmartMonitorEvent.STATUS_UNREAD, event.status);
    }

    private MessageObject mockMessage(int messageId, long dialogId, String text) {
        MessageObject msg = new MessageObject(0, null, false);
        msg.id = messageId;
        msg.dialogId = dialogId;
        msg.messageText = text;
        return msg;
    }
}
