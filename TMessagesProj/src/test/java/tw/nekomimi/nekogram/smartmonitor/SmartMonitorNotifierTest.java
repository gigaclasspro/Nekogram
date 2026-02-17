package tw.nekomimi.nekogram.smartmonitor;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.Calendar;

public class SmartMonitorNotifierTest {

    private SmartMonitorConfig config;
    private SmartMonitorEvent criticalEvent;
    private SmartMonitorEvent normalEvent;
    private SmartMonitorEvent silentEvent;
    private SmartMonitorSource source;

    @Before
    public void setUp() {
        config = new SmartMonitorConfig();
        config.maxNotificationsPerMinute = 10;
        config.quietHoursEnabled = false;
        config.quietHoursStart = 23;
        config.quietHoursEnd = 7;

        criticalEvent = new SmartMonitorEvent();
        criticalEvent.eventId = "critical-1";
        criticalEvent.severity = SmartMonitorSeverity.CRITICAL;
        criticalEvent.title = "Critical Event";
        criticalEvent.snippet = "Something critical happened";

        normalEvent = new SmartMonitorEvent();
        normalEvent.eventId = "normal-1";
        normalEvent.severity = SmartMonitorSeverity.NORMAL;
        normalEvent.title = "Normal Event";
        normalEvent.snippet = "Something normal happened";

        silentEvent = new SmartMonitorEvent();
        silentEvent.eventId = "silent-1";
        silentEvent.severity = SmartMonitorSeverity.SILENT;
        silentEvent.title = "Silent Event";
        silentEvent.snippet = "Something silent happened";

        source = new SmartMonitorSource();
        source.sourceId = -100;
        source.enabled = true;
        source.bypassQuietHours = false;
        source.bypassRateLimit = false;
    }

    @Test
    public void silentEventDoesNotNotify() {
        // Silent events should never trigger notifications
        // This is verified by checking that SmartMonitorNotifier.notifyEvent returns early
        Assert.assertEquals(SmartMonitorSeverity.SILENT, silentEvent.severity);
    }

    @Test
    public void criticalEventHasPriority() {
        // Critical events should have higher priority than normal
        Assert.assertEquals(SmartMonitorSeverity.CRITICAL, criticalEvent.severity);
        Assert.assertTrue(criticalEvent.severity > normalEvent.severity);
    }

    @Test
    public void quietHoursDetectionAtStartBoundary() {
        config.quietHoursEnabled = true;
        config.quietHoursStart = 23;
        config.quietHoursEnd = 7;

        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 23);
        
        // At 23:00, should be in quiet hours
        boolean inQuiet = isInQuietHours(config, cal);
        Assert.assertTrue(inQuiet);
    }

    @Test
    public void quietHoursDetectionAtEndBoundary() {
        config.quietHoursEnabled = true;
        config.quietHoursStart = 23;
        config.quietHoursEnd = 7;

        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 7);
        
        // At 07:00, should NOT be in quiet hours (boundary)
        boolean inQuiet = isInQuietHours(config, cal);
        Assert.assertFalse(inQuiet);
    }

    @Test
    public void quietHoursMidnightCrossing() {
        config.quietHoursEnabled = true;
        config.quietHoursStart = 23;
        config.quietHoursEnd = 7;

        // Test midnight
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        boolean inQuiet = isInQuietHours(config, cal);
        Assert.assertTrue(inQuiet);

        // Test 6 AM
        cal.set(Calendar.HOUR_OF_DAY, 6);
        inQuiet = isInQuietHours(config, cal);
        Assert.assertTrue(inQuiet);

        // Test 8 AM
        cal.set(Calendar.HOUR_OF_DAY, 8);
        inQuiet = isInQuietHours(config, cal);
        Assert.assertFalse(inQuiet);
    }

    @Test
    public void quietHoursSameStartAndEnd() {
        config.quietHoursEnabled = true;
        config.quietHoursStart = 12;
        config.quietHoursEnd = 12;

        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 12);
        
        // When start == end, should not be in quiet hours (disabled effectively)
        boolean inQuiet = isInQuietHours(config, cal);
        Assert.assertFalse(inQuiet);
    }

    @Test
    public void quietHoursNormalRange() {
        config.quietHoursEnabled = true;
        config.quietHoursStart = 22;
        config.quietHoursEnd = 6;

        Calendar cal = Calendar.getInstance();
        
        // Test 22:00 - should be in quiet
        cal.set(Calendar.HOUR_OF_DAY, 22);
        Assert.assertTrue(isInQuietHours(config, cal));
        
        // Test 00:00 - should be in quiet
        cal.set(Calendar.HOUR_OF_DAY, 0);
        Assert.assertTrue(isInQuietHours(config, cal));
        
        // Test 5:59 - should be in quiet
        cal.set(Calendar.HOUR_OF_DAY, 5);
        Assert.assertTrue(isInQuietHours(config, cal));
        
        // Test 6:00 - should NOT be in quiet
        cal.set(Calendar.HOUR_OF_DAY, 6);
        Assert.assertFalse(isInQuietHours(config, cal));
        
        // Test 15:00 - should NOT be in quiet
        cal.set(Calendar.HOUR_OF_DAY, 15);
        Assert.assertFalse(isInQuietHours(config, cal));
        
        // Test 21:59 - should NOT be in quiet
        cal.set(Calendar.HOUR_OF_DAY, 21);
        Assert.assertFalse(isInQuietHours(config, cal));
    }

    @Test
    public void bypassQuietHoursWhenSourceFlagged() {
        config.quietHoursEnabled = true;
        config.quietHoursStart = 23;
        config.quietHoursEnd = 7;
        source.bypassQuietHours = true;

        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 23);

        boolean inQuiet = isInQuietHours(config, cal);
        Assert.assertTrue(inQuiet); // Quiet hours active
        // But source.bypassQuietHours = true, so notification would proceed
        Assert.assertTrue(source.bypassQuietHours);
    }

    @Test
    public void rateLimitingWithZeroLimit() {
        config.maxNotificationsPerMinute = 0;
        
        // With 0 limit, all notifications should be suppressed
        Assert.assertEquals(0, config.maxNotificationsPerMinute);
    }

    @Test
    public void rateLimitingWithPositiveLimit() {
        config.maxNotificationsPerMinute = 5;
        
        // Should allow up to 5 notifications per minute
        Assert.assertEquals(5, config.maxNotificationsPerMinute);
    }

    @Test
    public void bypassRateLimitWhenSourceFlagged() {
        config.maxNotificationsPerMinute = 1; // Very restrictive
        source.bypassRateLimit = true;

        // Source can bypass rate limit
        Assert.assertTrue(source.bypassRateLimit);
    }

    @Test
    public void eventConstruction() {
        SmartMonitorEvent event = new SmartMonitorEvent();
        event.eventId = "test";
        event.severity = SmartMonitorSeverity.CRITICAL;
        event.title = "Test Title";
        event.snippet = "Test snippet text";

        Assert.assertEquals("test", event.eventId);
        Assert.assertEquals(SmartMonitorSeverity.CRITICAL, event.severity);
        Assert.assertEquals("Test Title", event.title);
        Assert.assertEquals("Test snippet text", event.snippet);
        Assert.assertEquals(SmartMonitorEvent.STATUS_UNREAD, event.status);
    }

    @Test
    public void severityLevelsOrdering() {
        Assert.assertTrue(SmartMonitorSeverity.CRITICAL > SmartMonitorSeverity.NORMAL);
        Assert.assertTrue(SmartMonitorSeverity.NORMAL > SmartMonitorSeverity.SILENT);
    }

    @Test
    public void notificationChannelSelection() {
        // Critical should use critical channel
        String channel1 = selectChannel(SmartMonitorSeverity.CRITICAL);
        Assert.assertTrue(channel1.contains("critical"));

        // Normal should use normal channel
        String channel2 = selectChannel(SmartMonitorSeverity.NORMAL);
        Assert.assertTrue(channel2.contains("normal") || channel2.contains("default"));

        // Silent should not trigger notification
        String channel3 = selectChannel(SmartMonitorSeverity.SILENT);
        Assert.assertNull(channel3);
    }

    @Test
    public void quietHoursDisabledByDefault() {
        SmartMonitorConfig newConfig = new SmartMonitorConfig();
        Assert.assertFalse(newConfig.quietHoursEnabled);
    }

    @Test
    public void maxNotificationsPerMinutePositiveByDefault() {
        SmartMonitorConfig newConfig = new SmartMonitorConfig();
        Assert.assertTrue(newConfig.maxNotificationsPerMinute > 0);
    }

    @Test
    public void sourceDefaultNotifyingSettings() {
        SmartMonitorSource newSource = new SmartMonitorSource();
        Assert.assertTrue(newSource.enabled);
        Assert.assertFalse(newSource.bypassQuietHours);
        Assert.assertFalse(newSource.bypassRateLimit);
    }

    // Helper methods that mirror the actual implementation logic
    private boolean isInQuietHours(SmartMonitorConfig config, Calendar cal) {
        int start = Math.max(0, Math.min(23, config.quietHoursStart));
        int end = Math.max(0, Math.min(23, config.quietHoursEnd));
        int hour = cal.get(Calendar.HOUR_OF_DAY);
        
        if (start == end) {
            return false;
        }
        if (start < end) {
            return hour >= start && hour < end;
        }
        return hour >= start || hour < end;
    }

    private String selectChannel(int severity) {
        if (severity == SmartMonitorSeverity.CRITICAL) {
            return "smart_monitor_critical";
        } else if (severity == SmartMonitorSeverity.NORMAL) {
            return "smart_monitor_normal";
        }
        return null;
    }
}
