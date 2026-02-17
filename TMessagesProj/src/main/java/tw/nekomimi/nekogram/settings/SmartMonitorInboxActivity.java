package tw.nekomimi.nekogram.settings;

import android.view.View;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import tw.nekomimi.nekogram.smartmonitor.SmartMonitorConfig;
import tw.nekomimi.nekogram.smartmonitor.SmartMonitorConfigHelper;
import tw.nekomimi.nekogram.smartmonitor.SmartMonitorEvent;
import tw.nekomimi.nekogram.smartmonitor.SmartMonitorRule;
import tw.nekomimi.nekogram.smartmonitor.SmartMonitorSource;
import tw.nekomimi.nekogram.smartmonitor.SmartMonitorStorage;

public class SmartMonitorInboxActivity extends BaseNekoSettingsActivity {

    private final int unreadOnlyRow = rowId++;
    private final int severityFilterRow = rowId++;
    private final int sourceFilterRow = rowId++;
    private final int ruleFilterRow = rowId++;
    private final int markReadRow = rowId++;
    private final int clearRow = rowId++;
    private static final int EVENT_ROW_BASE = 10_000;

    private final List<SmartMonitorEvent> cachedEvents = new ArrayList<>();
    private final List<SmartMonitorEvent> filteredEvents = new ArrayList<>();
    private boolean unreadOnly;
    private int severityFilter = -1;
    private long sourceFilter = Long.MIN_VALUE;
    private String ruleFilter;

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        refreshEvents();

        items.add(UItem.asHeader(LocaleController.getString(R.string.SmartMonitorAlertsInbox)));
        items.add(UItem.asCheck(unreadOnlyRow, LocaleController.getString(R.string.SmartMonitorUnreadOnly)).slug("unreadOnly").setChecked(unreadOnly));
        items.add(TextSettingsCellFactory.of(severityFilterRow, LocaleController.getString(R.string.SmartMonitorSeverityFilter), getSeverityFilterLabel()).slug("severity"));
        items.add(TextSettingsCellFactory.of(sourceFilterRow, LocaleController.getString(R.string.SmartMonitorSourceFilter), getSourceFilterLabel()).slug("sourceFilter"));
        items.add(TextSettingsCellFactory.of(ruleFilterRow, LocaleController.getString(R.string.SmartMonitorRuleFilter), getRuleFilterLabel()).slug("ruleFilter"));
        items.add(TextSettingsCellFactory.of(markReadRow, LocaleController.getString(R.string.SmartMonitorMarkAllRead)).slug("markAllRead"));
        items.add(TextSettingsCellFactory.of(clearRow, LocaleController.getString(R.string.ClearButton)).slug("clear").red());
        items.add(UItem.asShadow(null));

        if (filteredEvents.isEmpty()) {
            items.add(TextDetailSettingsCellFactory.of(EVENT_ROW_BASE, LocaleController.getString(R.string.SmartMonitorNoEvents), LocaleController.getString(R.string.SmartMonitorNoEventsDesc)).setEnabled(false));
            items.add(UItem.asShadow(null));
            return;
        }

        for (int i = 0; i < filteredEvents.size(); i++) {
            SmartMonitorEvent event = filteredEvents.get(i);
            String title = event.status == SmartMonitorEvent.STATUS_UNREAD ? "• " + event.title : event.title;
            String subtitle = String.format(Locale.US, "%s | source=%d | msg=%d\n%s",
                    formatTime(event.timestamp), event.sourceId, event.messageId, event.snippet == null ? "" : event.snippet);
            items.add(TextDetailSettingsCellFactory.of(EVENT_ROW_BASE + i, title, subtitle));
        }
        items.add(UItem.asShadow(null));
    }

    @Override
    protected void onItemClick(UItem item, View view, int position, float x, float y) {
        if (item.id == unreadOnlyRow) {
            unreadOnly = !unreadOnly;
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(unreadOnly);
            }
            listView.adapter.update(true);
        } else if (item.id == severityFilterRow) {
            showSeveritySelect(item, position);
        } else if (item.id == sourceFilterRow) {
            showSourceFilterSelect(item, position);
        } else if (item.id == ruleFilterRow) {
            showRuleFilterSelect(item, position);
        } else if (item.id == markReadRow) {
            SmartMonitorStorage.markAllRead();
            listView.adapter.update(true);
        } else if (item.id == clearRow) {
            SmartMonitorStorage.clearEvents();
            listView.adapter.update(true);
        } else if (item.id >= EVENT_ROW_BASE) {
            int index = item.id - EVENT_ROW_BASE;
            if (index >= 0 && index < filteredEvents.size()) {
                SmartMonitorEvent selected = filteredEvents.get(index);
                if (selected != null && selected.eventId != null) {
                    SmartMonitorStorage.markEventRead(selected.eventId);
                    listView.adapter.update(true);
                    if (selected.messageId > 0) {
                        presentFragment(ChatActivity.of(selected.sourceId, selected.messageId));
                    } else {
                        presentFragment(ChatActivity.of(selected.sourceId));
                    }
                }
            }
        }
    }

    @Override
    protected boolean onItemLongClick(UItem item, View view, int position, float x, float y) {
        if (item.id < EVENT_ROW_BASE) {
            return false;
        }
        int index = item.id - EVENT_ROW_BASE;
        if (index < 0 || index >= filteredEvents.size() || getParentActivity() == null) {
            return false;
        }
        SmartMonitorEvent selected = filteredEvents.get(index);
        if (selected == null) {
            return false;
        }

        CharSequence[] actions = new CharSequence[]{
                LocaleController.getString(R.string.SmartMonitorMuteSource),
                LocaleController.getString(R.string.SmartMonitorDisableRule)
        };
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity(), resourcesProvider);
        builder.setTitle(LocaleController.getString(R.string.SmartMonitorEventActions));
        builder.setItems(actions, (dialog, which) -> {
            SmartMonitorConfig config = SmartMonitorStorage.getConfig();
            if (which == 0) {
                SmartMonitorSource source = SmartMonitorConfigHelper.findSource(config, selected.sourceId);
                if (source != null) {
                    source.enabled = false;
                }
                SmartMonitorStorage.saveConfig(config);
                listView.adapter.update(true);
            } else if (which == 1) {
                disableMatchedRule(config, selected.matchedRuleId);
                SmartMonitorStorage.saveConfig(config);
                listView.adapter.update(true);
            }
        });
        builder.setNegativeButton(LocaleController.getString(R.string.Cancel), null);
        showDialog(builder.create());
        return true;
    }

    @Override
    protected String getActionBarTitle() {
        return LocaleController.getString(R.string.SmartMonitorAlertsInbox);
    }

    @Override
    protected String getKey() {
        return "sm-inbox";
    }

    private void refreshEvents() {
        cachedEvents.clear();
        cachedEvents.addAll(SmartMonitorStorage.getEvents());
        cachedEvents.sort(Comparator.comparingLong((SmartMonitorEvent event) -> event.timestamp).reversed());

        filteredEvents.clear();
        for (SmartMonitorEvent event : cachedEvents) {
            if (event == null) {
                continue;
            }
            if (unreadOnly && event.status != SmartMonitorEvent.STATUS_UNREAD) {
                continue;
            }
            if (severityFilter != -1 && event.severity != severityFilter) {
                continue;
            }
            if (sourceFilter != Long.MIN_VALUE && event.sourceId != sourceFilter) {
                continue;
            }
            if (ruleFilter != null && !ruleFilter.equals(event.matchedRuleId)) {
                continue;
            }
            filteredEvents.add(event);
        }
    }

    private String formatTime(long timestamp) {
        return DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(new Date(timestamp));
    }

    private String getSeverityFilterLabel() {
        if (severityFilter == -1) {
            return LocaleController.getString(R.string.SmartMonitorSeverityAll);
        } else if (severityFilter == 2) {
            return LocaleController.getString(R.string.SmartMonitorSeverityCritical);
        } else if (severityFilter == 1) {
            return LocaleController.getString(R.string.SmartMonitorSeverityNormal);
        } else {
            return LocaleController.getString(R.string.SmartMonitorSeveritySilent);
        }
    }

    private void showSeveritySelect(UItem item, int position) {
        if (getParentActivity() == null) {
            return;
        }
        CharSequence[] values = new CharSequence[]{
                LocaleController.getString(R.string.SmartMonitorSeverityAll),
                LocaleController.getString(R.string.SmartMonitorSeverityCritical),
                LocaleController.getString(R.string.SmartMonitorSeverityNormal),
                LocaleController.getString(R.string.SmartMonitorSeveritySilent)
        };
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity(), resourcesProvider);
        builder.setTitle(LocaleController.getString(R.string.SmartMonitorSeverityFilter));
        builder.setItems(values, (dialog, which) -> {
            severityFilter = switch (which) {
                case 1 -> 2;
                case 2 -> 1;
                case 3 -> 0;
                default -> -1;
            };
            item.textValue = getSeverityFilterLabel();
            listView.adapter.notifyItemChanged(position, PARTIAL);
            listView.adapter.update(true);
        });
        builder.setNegativeButton(LocaleController.getString(R.string.Cancel), null);
        showDialog(builder.create());
    }

    private String getSourceFilterLabel() {
        return sourceFilter == Long.MIN_VALUE ? LocaleController.getString(R.string.SmartMonitorSeverityAll) : String.valueOf(sourceFilter);
    }

    private String getRuleFilterLabel() {
        return ruleFilter == null ? LocaleController.getString(R.string.SmartMonitorSeverityAll) : ruleFilter;
    }

    private void showSourceFilterSelect(UItem item, int position) {
        if (getParentActivity() == null) {
            return;
        }
        ArrayList<Long> uniqueSources = new ArrayList<>();
        uniqueSources.add(Long.MIN_VALUE);
        for (SmartMonitorEvent event : cachedEvents) {
            if (event != null && !uniqueSources.contains(event.sourceId)) {
                uniqueSources.add(event.sourceId);
            }
        }
        CharSequence[] values = new CharSequence[uniqueSources.size()];
        for (int i = 0; i < uniqueSources.size(); i++) {
            values[i] = uniqueSources.get(i) == Long.MIN_VALUE ? LocaleController.getString(R.string.SmartMonitorSeverityAll) : String.valueOf(uniqueSources.get(i));
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity(), resourcesProvider);
        builder.setTitle(LocaleController.getString(R.string.SmartMonitorSourceFilter));
        builder.setItems(values, (dialog, which) -> {
            sourceFilter = uniqueSources.get(which);
            item.textValue = getSourceFilterLabel();
            listView.adapter.notifyItemChanged(position, PARTIAL);
            listView.adapter.update(true);
        });
        builder.setNegativeButton(LocaleController.getString(R.string.Cancel), null);
        showDialog(builder.create());
    }

    private void showRuleFilterSelect(UItem item, int position) {
        if (getParentActivity() == null) {
            return;
        }
        ArrayList<String> uniqueRules = new ArrayList<>();
        uniqueRules.add(null);
        for (SmartMonitorEvent event : cachedEvents) {
            if (event != null && event.matchedRuleId != null && !uniqueRules.contains(event.matchedRuleId)) {
                uniqueRules.add(event.matchedRuleId);
            }
        }
        CharSequence[] values = new CharSequence[uniqueRules.size()];
        for (int i = 0; i < uniqueRules.size(); i++) {
            values[i] = uniqueRules.get(i) == null ? LocaleController.getString(R.string.SmartMonitorSeverityAll) : uniqueRules.get(i);
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity(), resourcesProvider);
        builder.setTitle(LocaleController.getString(R.string.SmartMonitorRuleFilter));
        builder.setItems(values, (dialog, which) -> {
            ruleFilter = uniqueRules.get(which);
            item.textValue = getRuleFilterLabel();
            listView.adapter.notifyItemChanged(position, PARTIAL);
            listView.adapter.update(true);
        });
        builder.setNegativeButton(LocaleController.getString(R.string.Cancel), null);
        showDialog(builder.create());
    }

    private void disableMatchedRule(SmartMonitorConfig config, String matchedRuleId) {
        if (config == null || config.rules == null || matchedRuleId == null) {
            return;
        }
        String baseRuleId = matchedRuleId;
        int colon = matchedRuleId.indexOf(':');
        if (colon > 0) {
            baseRuleId = matchedRuleId.substring(0, colon);
        }
        for (SmartMonitorRule rule : config.rules) {
            if (rule != null && baseRuleId.equals(rule.ruleId)) {
                rule.enabled = false;
                break;
            }
        }
    }
}
