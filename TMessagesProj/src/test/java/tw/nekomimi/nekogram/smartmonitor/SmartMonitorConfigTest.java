package tw.nekomimi.nekogram.smartmonitor;

import org.junit.Assert;
import org.junit.Test;

public class SmartMonitorConfigTest {

    @Test
    public void defaultsContainLlmRuleDisabled() {
        SmartMonitorConfig config = SmartMonitorConfig.defaults();

        boolean found = false;
        for (SmartMonitorRule rule : config.rules) {
            if (rule != null && rule.type == SmartMonitorRule.TYPE_LLM_TOPIC) {
                found = true;
                Assert.assertFalse(rule.enabled);
            }
        }
        Assert.assertTrue(found);
    }
}
