package tw.nekomimi.nekogram.smartmonitor;

import org.junit.Assert;
import org.junit.Test;

public class SmartMonitorRuleTest {

    @Test
    public void keywordRuleMatchesIncludedWord() {
        SmartMonitorRule rule = new SmartMonitorRule();
        rule.type = SmartMonitorRule.TYPE_KEYWORD;
        rule.includeKeywords.add("urgent");

        Assert.assertTrue(rule.matches("This is an URGENT update"));
    }

    @Test
    public void keywordRuleSkipsWhenExcludedWordFound() {
        SmartMonitorRule rule = new SmartMonitorRule();
        rule.type = SmartMonitorRule.TYPE_KEYWORD;
        rule.includeKeywords.add("urgent");
        rule.excludeKeywords.add("ignore");

        Assert.assertFalse(rule.matches("urgent but please ignore this"));
    }

    @Test
    public void regexRuleMatchesPattern() {
        SmartMonitorRule rule = new SmartMonitorRule();
        rule.type = SmartMonitorRule.TYPE_REGEX;
        rule.regexList.add("error\\s+\\d+");

        Assert.assertTrue(rule.matches("service error 503 happened"));
    }

    @Test
    public void regexRuleIgnoresBrokenPattern() {
        SmartMonitorRule rule = new SmartMonitorRule();
        rule.type = SmartMonitorRule.TYPE_REGEX;
        rule.regexList.add("(broken");

        Assert.assertFalse(rule.matches("anything"));
    }

    @Test
    public void scopeIncludeAllowsOnlyListedSources() {
        SmartMonitorRule rule = new SmartMonitorRule();
        rule.includeSourceIds.add(100L);

        Assert.assertTrue(rule.appliesToSource(100L));
        Assert.assertFalse(rule.appliesToSource(101L));
    }

    @Test
    public void scopeExcludeBlocksListedSources() {
        SmartMonitorRule rule = new SmartMonitorRule();
        rule.includeSourceIds.add(100L);
        rule.excludeSourceIds.add(100L);

        Assert.assertFalse(rule.appliesToSource(100L));
    }
}
