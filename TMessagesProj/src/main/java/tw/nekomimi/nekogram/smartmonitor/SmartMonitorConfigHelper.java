package tw.nekomimi.nekogram.smartmonitor;

import java.util.ArrayList;
import java.util.Iterator;

public final class SmartMonitorConfigHelper {

    private SmartMonitorConfigHelper() {
    }

    public static SmartMonitorSource findSource(SmartMonitorConfig config, long dialogId) {
        if (config == null || config.sources == null) {
            return null;
        }
        for (SmartMonitorSource source : config.sources) {
            if (source != null && source.sourceId == dialogId) {
                return source;
            }
        }
        return null;
    }

    public static SmartMonitorSource getOrCreateSource(SmartMonitorConfig config, long dialogId) {
        SmartMonitorSource existing = findSource(config, dialogId);
        if (existing != null) {
            return existing;
        }
        SmartMonitorSource source = new SmartMonitorSource();
        source.sourceId = dialogId;
        if (config.sources == null) {
            config.sources = new ArrayList<>();
        }
        config.sources.add(source);
        if (config.monitoredSources != null) {
            config.monitoredSources.add(dialogId);
        }
        return source;
    }

    public static void removeSource(SmartMonitorConfig config, long dialogId) {
        if (config == null) {
            return;
        }
        if (config.monitoredSources != null) {
            config.monitoredSources.remove(dialogId);
        }
        if (config.sources == null) {
            return;
        }
        Iterator<SmartMonitorSource> iterator = config.sources.iterator();
        while (iterator.hasNext()) {
            SmartMonitorSource source = iterator.next();
            if (source != null && source.sourceId == dialogId) {
                iterator.remove();
                break;
            }
        }
    }

    public static void ensureSourceMigration(SmartMonitorConfig config) {
        if (config == null) {
            return;
        }
        if (config.sources == null) {
            config.sources = new ArrayList<>();
        }
        if (config.monitoredSources != null) {
            for (Long id : config.monitoredSources) {
                if (id != null && findSource(config, id) == null) {
                    SmartMonitorSource source = new SmartMonitorSource();
                    source.sourceId = id;
                    config.sources.add(source);
                }
            }
        }
        if (config.monitoredSources == null) {
            config.monitoredSources = new java.util.HashSet<>();
        }
        for (SmartMonitorSource source : config.sources) {
            if (source != null) {
                config.monitoredSources.add(source.sourceId);
            }
        }
    }
}
