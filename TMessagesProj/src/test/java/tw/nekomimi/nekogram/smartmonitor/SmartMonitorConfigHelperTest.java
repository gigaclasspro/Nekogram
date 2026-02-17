package tw.nekomimi.nekogram.smartmonitor;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;

public class SmartMonitorConfigHelperTest {

    private SmartMonitorConfig config;

    @Before
    public void setUp() {
        config = new SmartMonitorConfig();
        config.sources = new ArrayList<>();
        config.monitoredSources = new ArrayList<>();
    }

    @Test
    public void findSourceReturnsNullWhenNotFound() {
        SmartMonitorSource result = SmartMonitorConfigHelper.findSource(config, -100L);
        Assert.assertNull(result);
    }

    @Test
    public void findSourceReturnExistingSource() {
        SmartMonitorSource source = new SmartMonitorSource();
        source.sourceId = -100;
        config.sources.add(source);

        SmartMonitorSource result = SmartMonitorConfigHelper.findSource(config, -100L);
        Assert.assertNotNull(result);
        Assert.assertEquals(-100, result.sourceId);
    }

    @Test
    public void findSourceIgnoresNullEntries() {
        config.sources.add(null);
        SmartMonitorSource source = new SmartMonitorSource();
        source.sourceId = -100;
        config.sources.add(source);
        config.sources.add(null);

        SmartMonitorSource result = SmartMonitorConfigHelper.findSource(config, -100L);
        Assert.assertNotNull(result);
        Assert.assertEquals(-100, result.sourceId);
    }

    @Test
    public void getOrCreateSourceReturnsExisting() {
        SmartMonitorSource source = new SmartMonitorSource();
        source.sourceId = -100;
        config.sources.add(source);
        config.monitoredSources.add(-100L);

        SmartMonitorSource result = SmartMonitorConfigHelper.getOrCreateSource(config, -100L);
        Assert.assertNotNull(result);
        Assert.assertEquals(-100, result.sourceId);
        // Should not duplicate
        Assert.assertEquals(1, config.sources.size());
    }

    @Test
    public void getOrCreateSourceCreatesNew() {
        Assert.assertEquals(0, config.sources.size());

        SmartMonitorSource result = SmartMonitorConfigHelper.getOrCreateSource(config, -100L);
        Assert.assertNotNull(result);
        Assert.assertEquals(-100, result.sourceId);
        Assert.assertTrue(result.enabled);
        Assert.assertEquals(SmartMonitorSeverity.NORMAL, result.defaultSeverity);
        Assert.assertEquals(1, config.sources.size());
    }

    @Test
    public void getOrCreateSourceAddsToMonitoredSources() {
        config.monitoredSources.add(-200L);

        SmartMonitorSource result = SmartMonitorConfigHelper.getOrCreateSource(config, -100L);
        Assert.assertNotNull(result);
        Assert.assertTrue(config.monitoredSources.contains(-100L));
        Assert.assertTrue(config.monitoredSources.contains(-200L));
    }

    @Test
    public void getOrCreateSourceWithNullMonitoredSources() {
        config.monitoredSources = null;

        SmartMonitorSource result = SmartMonitorConfigHelper.getOrCreateSource(config, -100L);
        Assert.assertNotNull(result);
        Assert.assertEquals(-100, result.sourceId);
        // Should still create source even if monitoredSources is null
        Assert.assertEquals(1, config.sources.size());
    }

    @Test
    public void removeSourceFromEmpty() {
        // Should not throw
        SmartMonitorConfigHelper.removeSource(config, -100L);
        Assert.assertEquals(0, config.sources.size());
    }

    @Test
    public void removeSourceRemovesFromList() {
        SmartMonitorSource source = new SmartMonitorSource();
        source.sourceId = -100;
        config.sources.add(source);
        config.monitoredSources.add(-100L);

        Assert.assertEquals(1, config.sources.size());
        SmartMonitorConfigHelper.removeSource(config, -100L);
        Assert.assertEquals(0, config.sources.size());
        Assert.assertFalse(config.monitoredSources.contains(-100L));
    }

    @Test
    public void removeSourceLeavesOthers() {
        SmartMonitorSource source1 = new SmartMonitorSource();
        source1.sourceId = -100;
        SmartMonitorSource source2 = new SmartMonitorSource();
        source2.sourceId = -200;
        
        config.sources.add(source1);
        config.sources.add(source2);
        config.monitoredSources.add(-100L);
        config.monitoredSources.add(-200L);

        SmartMonitorConfigHelper.removeSource(config, -100L);
        Assert.assertEquals(1, config.sources.size());
        Assert.assertEquals(-200, config.sources.get(0).sourceId);
        Assert.assertTrue(config.monitoredSources.contains(-200L));
        Assert.assertFalse(config.monitoredSources.contains(-100L));
    }

    @Test
    public void removeSourceFromNullList() {
        config.sources = null;
        SmartMonitorConfigHelper.removeSource(config, -100L);
        Assert.assertNull(config.sources);
    }

    @Test
    public void ensureSourceMigrationCreatesSourcesIfNull() {
        config.sources = null;
        config.monitoredSources.add(-100L);
        config.monitoredSources.add(-200L);

        SmartMonitorConfigHelper.ensureSourceMigration(config);
        Assert.assertNotNull(config.sources);
        Assert.assertEquals(2, config.sources.size());
    }

    @Test
    public void ensureSourceMigrationCreatesMonitoredIfNull() {
        config.monitoredSources = null;
        SmartMonitorSource source = new SmartMonitorSource();
        source.sourceId = -100;
        config.sources.add(source);

        SmartMonitorConfigHelper.ensureSourceMigration(config);
        Assert.assertNotNull(config.monitoredSources);
        Assert.assertTrue(config.monitoredSources.contains(-100L));
    }

    @Test
    public void ensureSourceMigrationSyncsSourcesAndMonitored() {
        config.sources.clear();
        SmartMonitorSource source1 = new SmartMonitorSource();
        source1.sourceId = -100;
        SmartMonitorSource source2 = new SmartMonitorSource();
        source2.sourceId = -200;
        
        config.sources.add(source1);
        config.sources.add(source2);
        config.monitoredSources.clear();

        SmartMonitorConfigHelper.ensureSourceMigration(config);
        Assert.assertTrue(config.monitoredSources.contains(-100L));
        Assert.assertTrue(config.monitoredSources.contains(-200L));
        Assert.assertEquals(2, config.monitoredSources.size());
    }

    @Test
    public void ensureSourceMigrationFillsMissingSources() {
        SmartMonitorSource source1 = new SmartMonitorSource();
        source1.sourceId = -100;
        config.sources.add(source1);
        
        config.monitoredSources.add(-100L);
        config.monitoredSources.add(-200L); // Missing from sources

        SmartMonitorConfigHelper.ensureSourceMigration(config);
        Assert.assertEquals(2, config.sources.size());
        SmartMonitorSource created = SmartMonitorConfigHelper.findSource(config, -200L);
        Assert.assertNotNull(created);
    }

    @Test
    public void ensureSourceMigrationNullConfig() {
        // Should not throw
        SmartMonitorConfigHelper.ensureSourceMigration(null);
    }

    @Test
    public void findSourceWithNullConfig() {
        SmartMonitorSource result = SmartMonitorConfigHelper.findSource(null, -100L);
        Assert.assertNull(result);
    }

    @Test
    public void findSourceWithNullSourcesList() {
        config.sources = null;
        SmartMonitorSource result = SmartMonitorConfigHelper.findSource(config, -100L);
        Assert.assertNull(result);
    }

    @Test
    public void multipleSourcesIndependent() {
        SmartMonitorSource source1 = new SmartMonitorSource();
        source1.sourceId = -100;
        source1.enabled = true;
        source1.defaultSeverity = SmartMonitorSeverity.CRITICAL;

        SmartMonitorSource source2 = new SmartMonitorSource();
        source2.sourceId = -200;
        source2.enabled = false;
        source2.defaultSeverity = SmartMonitorSeverity.SILENT;

        config.sources.add(source1);
        config.sources.add(source2);

        SmartMonitorSource found1 = SmartMonitorConfigHelper.findSource(config, -100L);
        SmartMonitorSource found2 = SmartMonitorConfigHelper.findSource(config, -200L);

        Assert.assertTrue(found1.enabled);
        Assert.assertFalse(found2.enabled);
        Assert.assertEquals(SmartMonitorSeverity.CRITICAL, found1.defaultSeverity);
        Assert.assertEquals(SmartMonitorSeverity.SILENT, found2.defaultSeverity);
    }

    @Test
    public void sourcePropertiesPreserved() {
        SmartMonitorSource source = new SmartMonitorSource();
        source.sourceId = -100;
        source.title = "Test Channel";
        source.enabled = true;
        source.defaultSeverity = SmartMonitorSeverity.CRITICAL;
        source.severityBoost = 1;
        source.bypassQuietHours = true;
        source.bypassRateLimit = false;

        config.sources.add(source);
        config.monitoredSources.add(-100L);

        SmartMonitorSource found = SmartMonitorConfigHelper.findSource(config, -100L);
        Assert.assertEquals("Test Channel", found.title);
        Assert.assertEquals(SmartMonitorSeverity.CRITICAL, found.defaultSeverity);
        Assert.assertEquals(1, found.severityBoost);
        Assert.assertTrue(found.bypassQuietHours);
        Assert.assertFalse(found.bypassRateLimit);
    }

    @Test
    public void getOrCreateMultipleSources() {
        SmartMonitorConfigHelper.getOrCreateSource(config, -100L);
        SmartMonitorConfigHelper.getOrCreateSource(config, -200L);
        SmartMonitorConfigHelper.getOrCreateSource(config, -300L);

        Assert.assertEquals(3, config.sources.size());
        Assert.assertTrue(config.monitoredSources.contains(-100L));
        Assert.assertTrue(config.monitoredSources.contains(-200L));
        Assert.assertTrue(config.monitoredSources.contains(-300L));
    }

    @Test
    public void removeSourceWithDuplicates() {
        SmartMonitorSource source = new SmartMonitorSource();
        source.sourceId = -100;
        
        config.sources.add(source);
        config.sources.add(source); // Duplicate reference
        config.monitoredSources.add(-100L);

        SmartMonitorConfigHelper.removeSource(config, -100L);
        // Should remove only first occurrence
        Assert.assertEquals(1, config.sources.size());
    }
}
