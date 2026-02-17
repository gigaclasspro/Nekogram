package tw.nekomimi.nekogram.smartmonitor;

import android.app.Activity;
import android.content.SharedPreferences;
import android.text.TextUtils;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import org.telegram.messenger.ApplicationLoader;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class SmartMonitorStorage {
    private static final String PREF_NAME = "smart_monitor";
    private static final String KEY_CONFIG = "config_json";
    private static final String KEY_EVENTS = "events_json";

    private static final Gson gson = new GsonBuilder().create();
    private static final Type EVENTS_TYPE = new TypeToken<List<SmartMonitorEvent>>() { }.getType();

    private SmartMonitorStorage() {
    }

    public static synchronized SmartMonitorConfig getConfig() {
        SharedPreferences preferences = prefs();
        String json = preferences.getString(KEY_CONFIG, null);
        if (TextUtils.isEmpty(json)) {
            SmartMonitorConfig config = SmartMonitorConfig.defaults();
            SmartMonitorConfigHelper.ensureSourceMigration(config);
            saveConfig(config);
            return config;
        }
        try {
            SmartMonitorConfig parsed = gson.fromJson(json, SmartMonitorConfig.class);
            SmartMonitorConfig config = parsed != null ? parsed : SmartMonitorConfig.defaults();
            SmartMonitorConfigHelper.ensureSourceMigration(config);
            return config;
        } catch (Exception ignore) {
            SmartMonitorConfig config = SmartMonitorConfig.defaults();
            SmartMonitorConfigHelper.ensureSourceMigration(config);
            saveConfig(config);
            return config;
        }
    }

    public static synchronized void saveConfig(SmartMonitorConfig config) {
        SmartMonitorConfigHelper.ensureSourceMigration(config);
        prefs().edit().putString(KEY_CONFIG, gson.toJson(config)).apply();
    }

    public static synchronized List<SmartMonitorEvent> getEvents() {
        String json = prefs().getString(KEY_EVENTS, null);
        if (TextUtils.isEmpty(json)) {
            return new ArrayList<>();
        }
        try {
            List<SmartMonitorEvent> parsed = gson.fromJson(json, EVENTS_TYPE);
            if (parsed == null) {
                return new ArrayList<>();
            }
            return new ArrayList<>(parsed);
        } catch (Exception ignore) {
            return new ArrayList<>();
        }
    }

    public static synchronized void addEvent(SmartMonitorEvent event) {
        SmartMonitorConfig config = getConfig();
        List<SmartMonitorEvent> events = getEvents();
        events.add(event);
        if (events.size() > config.maxStoredEvents) {
            int from = Math.max(0, events.size() - config.maxStoredEvents);
            events = new ArrayList<>(events.subList(from, events.size()));
        }
        saveEvents(events);
    }

    public static synchronized void markAllRead() {
        List<SmartMonitorEvent> events = getEvents();
        for (SmartMonitorEvent event : events) {
            event.status = SmartMonitorEvent.STATUS_READ;
        }
        saveEvents(events);
    }

    public static synchronized void markEventRead(String eventId) {
        if (TextUtils.isEmpty(eventId)) {
            return;
        }
        List<SmartMonitorEvent> events = getEvents();
        boolean changed = false;
        for (SmartMonitorEvent event : events) {
            if (event != null && eventId.equals(event.eventId) && event.status != SmartMonitorEvent.STATUS_READ) {
                event.status = SmartMonitorEvent.STATUS_READ;
                changed = true;
                break;
            }
        }
        if (changed) {
            saveEvents(events);
        }
    }

    public static synchronized void clearEvents() {
        saveEvents(Collections.emptyList());
    }

    public static synchronized String exportJson() {
        SmartMonitorPayload payload = new SmartMonitorPayload();
        payload.config = getConfig();
        payload.events = getEvents();
        return gson.toJson(payload);
    }

    public static synchronized boolean importJson(String rawJson) {
        if (TextUtils.isEmpty(rawJson)) {
            return false;
        }
        try {
            SmartMonitorPayload payload = gson.fromJson(rawJson, SmartMonitorPayload.class);
            if (payload == null || payload.config == null) {
                return false;
            }
            saveConfig(payload.config);
            saveEvents(payload.events == null ? Collections.emptyList() : payload.events);
            return true;
        } catch (Exception ignore) {
            return false;
        }
    }

    private static void saveEvents(List<SmartMonitorEvent> events) {
        prefs().edit().putString(KEY_EVENTS, gson.toJson(events, EVENTS_TYPE)).apply();
    }

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREF_NAME, Activity.MODE_PRIVATE);
    }
}
