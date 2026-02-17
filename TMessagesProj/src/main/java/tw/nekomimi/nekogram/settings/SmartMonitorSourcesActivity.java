package tw.nekomimi.nekogram.settings;

import android.os.Bundle;
import android.view.View;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.DialogsActivity;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import tw.nekomimi.nekogram.smartmonitor.SmartMonitorConfig;
import tw.nekomimi.nekogram.smartmonitor.SmartMonitorConfigHelper;
import tw.nekomimi.nekogram.smartmonitor.SmartMonitorSeverity;
import tw.nekomimi.nekogram.smartmonitor.SmartMonitorSource;
import tw.nekomimi.nekogram.smartmonitor.SmartMonitorStorage;

public class SmartMonitorSourcesActivity extends BaseNekoSettingsActivity {

    private final int addSourcesRow = rowId++;
    private static final int SOURCE_ROW_BASE = 10000;

    private final List<SmartMonitorSource> sortedSources = new ArrayList<>();

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        SmartMonitorConfig config = SmartMonitorStorage.getConfig();
        sortedSources.clear();
        if (config.sources != null) {
            sortedSources.addAll(config.sources);
            sortedSources.sort((a, b) -> Long.compare(a.sourceId, b.sourceId));
        }

        items.add(UItem.asHeader(LocaleController.getString(R.string.SmartMonitorSources)));
        items.add(TextSettingsCellFactory.of(addSourcesRow, LocaleController.getString(R.string.SmartMonitorSelectSources)).slug("selectSources"));
        items.add(UItem.asShadow(null));

        if (sortedSources.isEmpty()) {
            items.add(TextDetailSettingsCellFactory.of(SOURCE_ROW_BASE, LocaleController.getString(R.string.SmartMonitorNoSources), LocaleController.getString(R.string.SmartMonitorNoSourcesDesc)).setEnabled(false));
            items.add(UItem.asShadow(null));
            return;
        }

        for (int i = 0; i < sortedSources.size(); i++) {
            SmartMonitorSource source = sortedSources.get(i);
            long dialogId = source.sourceId;
            String title = buildDialogTitle(dialogId);
            String subtitle = String.format(Locale.US, "id=%d | %s | %s | boost %s | qh:%s rl:%s",
                    dialogId,
                    source.enabled ? "enabled" : "disabled",
                    severityTitle(source.defaultSeverity),
                    source.severityBoost > 0 ? ("+" + source.severityBoost) : String.valueOf(source.severityBoost),
                    source.bypassQuietHours ? "bypass" : "normal",
                    source.bypassRateLimit ? "bypass" : "normal");
            items.add(TextDetailSettingsCellFactory.of(SOURCE_ROW_BASE + i, title, subtitle));
        }
        items.add(UItem.asShadow(LocaleController.getString(R.string.SmartMonitorSourcesLongPressHint)));
    }

    @Override
    protected void onItemClick(UItem item, View view, int position, float x, float y) {
        if (item.id == addSourcesRow) {
            openDialogPicker();
            return;
        }
        if (item.id < SOURCE_ROW_BASE) {
            return;
        }
        int index = item.id - SOURCE_ROW_BASE;
        if (index < 0 || index >= sortedSources.size()) {
            return;
        }
        long dialogId = sortedSources.get(index).sourceId;
        presentFragment(ChatActivity.of(dialogId));
    }

    @Override
    protected boolean onItemLongClick(UItem item, View view, int position, float x, float y) {
        if (item.id < SOURCE_ROW_BASE || getParentActivity() == null) {
            return false;
        }
        int index = item.id - SOURCE_ROW_BASE;
        if (index < 0 || index >= sortedSources.size()) {
            return false;
        }
        SmartMonitorSource source = sortedSources.get(index);
        long dialogId = source.sourceId;

        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity(), resourcesProvider);
        builder.setTitle(buildDialogTitle(dialogId));
        builder.setItems(new CharSequence[]{
                LocaleController.getString(R.string.SmartMonitorToggleSource),
                LocaleController.getString(R.string.SmartMonitorSourceSeverity),
                LocaleController.getString(R.string.SmartMonitorSourcePriorityBoost),
                LocaleController.getString(R.string.SmartMonitorSourceBypassQuietHours),
                LocaleController.getString(R.string.SmartMonitorSourceBypassRateLimit),
                LocaleController.getString(R.string.SmartMonitorRemoveSource)
        }, (dialog, which) -> {
            SmartMonitorConfig config = SmartMonitorStorage.getConfig();
            if (which == 0) {
                SmartMonitorSource target = SmartMonitorConfigHelper.findSource(config, dialogId);
                if (target != null) {
                    target.enabled = !target.enabled;
                }
            } else if (which == 1) {
                SmartMonitorSource target = SmartMonitorConfigHelper.findSource(config, dialogId);
                if (target != null) {
                    target.defaultSeverity = target.defaultSeverity == SmartMonitorSeverity.NORMAL ? SmartMonitorSeverity.CRITICAL : (target.defaultSeverity == SmartMonitorSeverity.CRITICAL ? SmartMonitorSeverity.SILENT : SmartMonitorSeverity.NORMAL);
                }
            } else if (which == 2) {
                SmartMonitorSource target = SmartMonitorConfigHelper.findSource(config, dialogId);
                if (target != null) {
                    target.severityBoost = target.severityBoost >= 1 ? -1 : target.severityBoost + 1;
                }
            } else if (which == 3) {
                SmartMonitorSource target = SmartMonitorConfigHelper.findSource(config, dialogId);
                if (target != null) {
                    target.bypassQuietHours = !target.bypassQuietHours;
                }
            } else if (which == 4) {
                SmartMonitorSource target = SmartMonitorConfigHelper.findSource(config, dialogId);
                if (target != null) {
                    target.bypassRateLimit = !target.bypassRateLimit;
                }
            } else if (which == 5) {
                SmartMonitorConfigHelper.removeSource(config, dialogId);
            }
            SmartMonitorStorage.saveConfig(config);
            listView.adapter.update(true);
        });
        builder.setNegativeButton(LocaleController.getString(R.string.Cancel), null);
        showDialog(builder.create());
        return true;
    }

    @Override
    protected String getActionBarTitle() {
        return LocaleController.getString(R.string.SmartMonitorSources);
    }

    @Override
    protected String getKey() {
        return "sm-sources";
    }

    private void openDialogPicker() {
        Bundle args = new Bundle();
        args.putBoolean("onlySelect", true);
        args.putBoolean("checkCanWrite", false);
        args.putBoolean("allowGlobalSearch", false);
        DialogsActivity activity = new DialogsActivity(args);
        activity.setDelegate((fragment, dids, message, param, notify, scheduleDate, scheduleRepeatPeriod, topicsFragment) -> {
            SmartMonitorConfig config = SmartMonitorStorage.getConfig();
            Set<Long> sources = new LinkedHashSet<>(config.monitoredSources);
            if (dids != null) {
                for (MessagesStorage.TopicKey did : dids) {
                    if (did != null) {
                        sources.add(did.dialogId);
                        SmartMonitorConfigHelper.getOrCreateSource(config, did.dialogId);
                    }
                }
            }
            config.monitoredSources = sources;
            SmartMonitorStorage.saveConfig(config);
            listView.adapter.update(true);
            fragment.removeSelfFromStack();
            return true;
        });
        presentFragment(activity);
    }

    private String buildDialogTitle(long dialogId) {
        if (dialogId > 0) {
            TLRPC.User user = getMessagesController().getUser(dialogId);
            if (user != null) {
                return user.first_name != null && user.last_name != null ? (user.first_name + " " + user.last_name).trim() : (user.first_name != null ? user.first_name : String.valueOf(dialogId));
            }
        } else if (dialogId < 0) {
            TLRPC.Chat chat = getMessagesController().getChat(-dialogId);
            if (chat != null && chat.title != null) {
                return chat.title;
            }
        }
        return String.valueOf(dialogId);
    }

    private String severityTitle(int severity) {
        return switch (severity) {
            case SmartMonitorSeverity.CRITICAL -> LocaleController.getString(R.string.SmartMonitorSeverityCritical);
            case SmartMonitorSeverity.SILENT -> LocaleController.getString(R.string.SmartMonitorSeveritySilent);
            default -> LocaleController.getString(R.string.SmartMonitorSeverityNormal);
        };
    }
}
