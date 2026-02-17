package tw.nekomimi.nekogram.settings;

import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.DialogsActivity;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import tw.nekomimi.nekogram.smartmonitor.SmartMonitorConfig;
import tw.nekomimi.nekogram.smartmonitor.SmartMonitorConfigHelper;
import tw.nekomimi.nekogram.smartmonitor.SmartMonitorRule;
import tw.nekomimi.nekogram.smartmonitor.SmartMonitorSource;
import tw.nekomimi.nekogram.smartmonitor.SmartMonitorStorage;

public class SmartMonitorSettingsActivity extends BaseNekoSettingsActivity {

    private final int enableRow = rowId++;
    private final int debugRow = rowId++;
    private final int privacyRow = rowId++;
    private final int sourcesRow = rowId++;
    private final int selectSourcesRow = rowId++;
    private final int manageSourcesRow = rowId++;
    private final int keywordsRow = rowId++;
    private final int regexRow = rowId++;
    private final int manageRulesRow = rowId++;
    private final int llmRuleRow = rowId++;
    private final int llmProviderRow = rowId++;
    private final int llmApiKeyRow = rowId++;
    private final int llmQuotaRow = rowId++;
    private final int llmFallbackRow = rowId++;
    private final int notificationsLimitRow = rowId++;
    private final int quietHoursRow = rowId++;
    private final int quietHoursRangeRow = rowId++;
    private final int inboxRow = rowId++;
    private final int exportRow = rowId++;
    private final int importRow = rowId++;

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        SmartMonitorConfig config = SmartMonitorStorage.getConfig();

        items.add(UItem.asHeader(LocaleController.getString(R.string.SmartMonitor)));
        items.add(UItem.asCheck(enableRow, LocaleController.getString(R.string.SmartMonitorEnable)).slug("enable").setChecked(config.enabled));
        items.add(UItem.asCheck(debugRow, LocaleController.getString(R.string.SmartMonitorDebugLog)).slug("debugLog").setChecked(config.debugLog));
        items.add(UItem.asCheck(privacyRow, LocaleController.getString(R.string.SmartMonitorPrivacyMode), LocaleController.getString(R.string.SmartMonitorPrivacyModeDesc)).slug("privacy").setChecked(config.privacyMode));
        items.add(TextSettingsCellFactory.of(sourcesRow, LocaleController.getString(R.string.SmartMonitorSources), buildSourcesValue(config.monitoredSources)).slug("sources"));
        items.add(TextSettingsCellFactory.of(selectSourcesRow, LocaleController.getString(R.string.SmartMonitorSelectSources)).slug("selectSources"));
        items.add(TextSettingsCellFactory.of(manageSourcesRow, LocaleController.getString(R.string.SmartMonitorManageSources)).slug("manageSources"));
        items.add(TextSettingsCellFactory.of(keywordsRow, LocaleController.getString(R.string.SmartMonitorKeywords), buildKeywordsValue(config)).slug("keywords"));
        items.add(TextSettingsCellFactory.of(regexRow, LocaleController.getString(R.string.SmartMonitorRegex), buildRegexValue(config)).slug("regex"));
        items.add(UItem.asCheck(llmRuleRow, LocaleController.getString(R.string.SmartMonitorLlmRule)).slug("llmRule").setChecked(isLlmRuleEnabled(config)));
        items.add(TextSettingsCellFactory.of(manageRulesRow, LocaleController.getString(R.string.SmartMonitorManageRules)).slug("manageRules"));
        items.add(UItem.asShadow(LocaleController.getString(R.string.SmartMonitorRulesHint)));

        items.add(UItem.asHeader(LocaleController.getString(R.string.SmartMonitorAIProviders)));
        items.add(TextSettingsCellFactory.of(llmProviderRow, LocaleController.getString(R.string.SmartMonitorLlmProvider), buildLlmProviderValue(config)).slug("llmProvider"));
        items.add(TextSettingsCellFactory.of(llmApiKeyRow, LocaleController.getString(R.string.SmartMonitorApiKey), buildMaskedApiKey(config.llmApiKeyEncrypted)).slug("llmApiKey"));
        items.add(TextSettingsCellFactory.of(llmQuotaRow, LocaleController.getString(R.string.SmartMonitorLlmQuota), buildQuotaValue(config)).slug("llmQuota"));
        items.add(TextSettingsCellFactory.of(llmFallbackRow, LocaleController.getString(R.string.SmartMonitorLlmFallback), buildFallbackValue(config)).slug("llmFallback"));
        items.add(UItem.asShadow(LocaleController.getString(R.string.SmartMonitorLlmHint)));

        items.add(UItem.asHeader(LocaleController.getString(R.string.SmartMonitorNotificationPolicy)));
        items.add(TextSettingsCellFactory.of(notificationsLimitRow, LocaleController.getString(R.string.SmartMonitorRateLimit), String.format(Locale.US, "%d", config.maxNotificationsPerMinute)).slug("rateLimit"));
        items.add(UItem.asCheck(quietHoursRow, LocaleController.getString(R.string.SmartMonitorQuietHours), buildQuietHoursValue(config)).slug("quietHours").setChecked(config.quietHoursEnabled));
        items.add(TextSettingsCellFactory.of(quietHoursRangeRow, LocaleController.getString(R.string.SmartMonitorQuietHoursRange), buildQuietHoursValue(config)).slug("quietHoursRange"));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(LocaleController.getString(R.string.SmartMonitorAlertsInbox)));
        items.add(TextSettingsCellFactory.of(inboxRow, LocaleController.getString(R.string.SmartMonitorOpenInbox)).slug("openInbox"));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(LocaleController.getString(R.string.Settings)));
        items.add(TextSettingsCellFactory.of(exportRow, LocaleController.getString(R.string.SmartMonitorExportConfig)).slug("export"));
        items.add(TextSettingsCellFactory.of(importRow, LocaleController.getString(R.string.SmartMonitorImportConfig)).slug("import"));
        items.add(UItem.asShadow(LocaleController.getString(R.string.SmartMonitorImportExportHint)));
    }

    @Override
    protected void onItemClick(UItem item, View view, int position, float x, float y) {
        SmartMonitorConfig config = SmartMonitorStorage.getConfig();
        if (item.id == enableRow) {
            config.enabled = !config.enabled;
            SmartMonitorStorage.saveConfig(config);
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(config.enabled);
            }
        } else if (item.id == debugRow) {
            config.debugLog = !config.debugLog;
            SmartMonitorStorage.saveConfig(config);
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(config.debugLog);
            }
        } else if (item.id == privacyRow) {
            config.privacyMode = !config.privacyMode;
            SmartMonitorStorage.saveConfig(config);
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(config.privacyMode);
            }
        } else if (item.id == sourcesRow) {
            showInputDialog(
                    LocaleController.getString(R.string.SmartMonitorSources),
                    joinLongs(config.monitoredSources),
                    LocaleController.getString(R.string.SmartMonitorSourcesHint),
                    value -> {
                        config.monitoredSources = parseLongCsv(value);
                        config.sources = new ArrayList<>();
                        if (config.monitoredSources != null) {
                            for (Long sourceId : config.monitoredSources) {
                                if (sourceId != null) {
                                    SmartMonitorSource source = new SmartMonitorSource();
                                    source.sourceId = sourceId;
                                    config.sources.add(source);
                                }
                            }
                        }
                        SmartMonitorStorage.saveConfig(config);
                        item.textValue = buildSourcesValue(config.monitoredSources);
                        listView.adapter.notifyItemChanged(position, PARTIAL);
                    }
            );
        } else if (item.id == selectSourcesRow) {
            Bundle args = new Bundle();
            args.putBoolean("onlySelect", true);
            args.putBoolean("checkCanWrite", false);
            args.putBoolean("allowGlobalSearch", false);
            DialogsActivity activity = new DialogsActivity(args);
            activity.setDelegate((fragment, dids, message, param, notify, scheduleDate, scheduleRepeatPeriod, topicsFragment) -> {
                if (dids == null || dids.isEmpty()) {
                    return true;
                }
                Set<Long> sources = new LinkedHashSet<>(config.monitoredSources);
                for (MessagesStorage.TopicKey did : dids) {
                    if (did != null) {
                        sources.add(did.dialogId);
                        SmartMonitorConfigHelper.getOrCreateSource(config, did.dialogId);
                    }
                }
                config.monitoredSources = sources;
                SmartMonitorStorage.saveConfig(config);
                listView.adapter.update(true);
                fragment.removeSelfFromStack();
                return true;
            });
            presentFragment(activity);
        } else if (item.id == manageSourcesRow) {
            presentFragment(new SmartMonitorSourcesActivity());
        } else if (item.id == keywordsRow) {
            SmartMonitorRule rule = getOrCreateRule(config, SmartMonitorRule.TYPE_KEYWORD);
            showInputDialog(
                    LocaleController.getString(R.string.SmartMonitorKeywords),
                    joinStrings(rule.includeKeywords),
                    LocaleController.getString(R.string.SmartMonitorKeywordsHint),
                    value -> {
                        rule.includeKeywords = parseStringCsv(value);
                        SmartMonitorStorage.saveConfig(config);
                        item.textValue = buildKeywordsValue(config);
                        listView.adapter.notifyItemChanged(position, PARTIAL);
                    }
            );
        } else if (item.id == regexRow) {
            SmartMonitorRule rule = getOrCreateRule(config, SmartMonitorRule.TYPE_REGEX);
            showInputDialog(
                    LocaleController.getString(R.string.SmartMonitorRegex),
                    joinStrings(rule.regexList),
                    LocaleController.getString(R.string.SmartMonitorRegexHint),
                    value -> {
                        rule.regexList = parseStringCsv(value);
                        SmartMonitorStorage.saveConfig(config);
                        item.textValue = buildRegexValue(config);
                        listView.adapter.notifyItemChanged(position, PARTIAL);
                    }
            );
        } else if (item.id == llmRuleRow) {
            SmartMonitorRule rule = getOrCreateRule(config, SmartMonitorRule.TYPE_LLM_TOPIC);
            rule.enabled = !rule.enabled;
            SmartMonitorStorage.saveConfig(config);
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(rule.enabled);
            }
        } else if (item.id == manageRulesRow) {
            presentFragment(new SmartMonitorRulesActivity());
        } else if (item.id == llmProviderRow) {
            showSimpleSelectDialog(
                    LocaleController.getString(R.string.SmartMonitorLlmProvider),
                    new CharSequence[]{
                            LocaleController.getString(R.string.SmartMonitorProviderNone),
                            LocaleController.getString(R.string.SmartMonitorProviderBuiltIn),
                            LocaleController.getString(R.string.SmartMonitorProviderExternal)
                    },
                    which -> {
                        config.llmProvider = switch (which) {
                            case 1 -> SmartMonitorConfig.LLM_PROVIDER_BUILTIN;
                            case 2 -> SmartMonitorConfig.LLM_PROVIDER_EXTERNAL;
                            default -> SmartMonitorConfig.LLM_PROVIDER_NONE;
                        };
                        SmartMonitorStorage.saveConfig(config);
                        item.textValue = buildLlmProviderValue(config);
                        listView.adapter.notifyItemChanged(position, PARTIAL);
                    });
        } else if (item.id == llmApiKeyRow) {
            showInputDialog(
                    LocaleController.getString(R.string.SmartMonitorApiKey),
                    config.llmApiKeyEncrypted,
                    LocaleController.getString(R.string.SmartMonitorLlmApiKeyHint),
                    value -> {
                        config.llmApiKeyEncrypted = value.trim();
                        SmartMonitorStorage.saveConfig(config);
                        item.textValue = buildMaskedApiKey(config.llmApiKeyEncrypted);
                        listView.adapter.notifyItemChanged(position, PARTIAL);
                    }
            );
        } else if (item.id == llmQuotaRow) {
            showInputDialog(
                    LocaleController.getString(R.string.SmartMonitorLlmQuota),
                    String.valueOf(config.llmMaxCallsPerDay),
                    LocaleController.getString(R.string.SmartMonitorLlmQuotaHint),
                    value -> {
                        try {
                            config.llmMaxCallsPerDay = Math.max(1, Integer.parseInt(value.trim()));
                        } catch (Exception ignore) {
                            config.llmMaxCallsPerDay = 20;
                        }
                        SmartMonitorStorage.saveConfig(config);
                        item.textValue = buildQuotaValue(config);
                        listView.adapter.notifyItemChanged(position, PARTIAL);
                    }
            );
        } else if (item.id == llmFallbackRow) {
            showSimpleSelectDialog(
                    LocaleController.getString(R.string.SmartMonitorLlmFallback),
                    new CharSequence[]{
                            LocaleController.getString(R.string.SmartMonitorFallbackRulesOnly),
                            LocaleController.getString(R.string.SmartMonitorFallbackSkipSilent)
                    },
                    which -> {
                        config.llmFallback = which == 1 ? SmartMonitorConfig.LLM_FALLBACK_SKIP_SILENT : SmartMonitorConfig.LLM_FALLBACK_RULES_ONLY;
                        SmartMonitorStorage.saveConfig(config);
                        item.textValue = buildFallbackValue(config);
                        listView.adapter.notifyItemChanged(position, PARTIAL);
                    });
        } else if (item.id == notificationsLimitRow) {
            showInputDialog(
                    LocaleController.getString(R.string.SmartMonitorRateLimit),
                    String.valueOf(config.maxNotificationsPerMinute),
                    LocaleController.getString(R.string.SmartMonitorRateLimitHint),
                    value -> {
                        try {
                            config.maxNotificationsPerMinute = Math.max(0, Integer.parseInt(value.trim()));
                        } catch (Exception ignore) {
                            config.maxNotificationsPerMinute = 10;
                        }
                        SmartMonitorStorage.saveConfig(config);
                        item.textValue = String.format(Locale.US, "%d", config.maxNotificationsPerMinute);
                        listView.adapter.notifyItemChanged(position, PARTIAL);
                    }
            );
        } else if (item.id == quietHoursRow) {
            config.quietHoursEnabled = !config.quietHoursEnabled;
            SmartMonitorStorage.saveConfig(config);
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(config.quietHoursEnabled);
            }
            item.subtext = buildQuietHoursValue(config);
            listView.adapter.notifyItemChanged(position, PARTIAL);
        } else if (item.id == quietHoursRangeRow) {
            showInputDialog(
                    LocaleController.getString(R.string.SmartMonitorQuietHoursRange),
                    config.quietHoursStart + "," + config.quietHoursEnd,
                    LocaleController.getString(R.string.SmartMonitorQuietHoursRangeHint),
                    value -> {
                        String[] parts = value.split(",");
                        if (parts.length == 2) {
                            try {
                                int start = Math.max(0, Math.min(23, Integer.parseInt(parts[0].trim())));
                                int end = Math.max(0, Math.min(23, Integer.parseInt(parts[1].trim())));
                                config.quietHoursStart = start;
                                config.quietHoursEnd = end;
                                SmartMonitorStorage.saveConfig(config);
                                item.textValue = buildQuietHoursValue(config);
                                notifyItemChanged(quietHoursRow, PARTIAL);
                                listView.adapter.notifyItemChanged(position, PARTIAL);
                            } catch (Exception ignore) {
                            }
                        }
                    }
            );
        } else if (item.id == inboxRow) {
            presentFragment(new SmartMonitorInboxActivity());
        } else if (item.id == exportRow) {
            AndroidUtilities.addToClipboard(SmartMonitorStorage.exportJson());
        } else if (item.id == importRow) {
            showInputDialog(
                    LocaleController.getString(R.string.SmartMonitorImportConfig),
                    "",
                    LocaleController.getString(R.string.SmartMonitorImportConfigHint),
                    value -> {
                        if (SmartMonitorStorage.importJson(value)) {
                            listView.adapter.update(true);
                        }
                    }
            );
        }
    }

    @Override
    protected String getActionBarTitle() {
        return LocaleController.getString(R.string.SmartMonitor);
    }

    @Override
    protected String getKey() {
        return "sm";
    }

    private void showInputDialog(String title, String initialValue, String hint, OnValueSaved onValueSaved) {
        if (getParentActivity() == null) {
            return;
        }
        EditText editText = new EditText(getParentActivity());
        editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        editText.setText(initialValue);
        editText.setHint(hint);
        editText.setMinLines(2);
        editText.setMaxLines(6);
        editText.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(12), AndroidUtilities.dp(16), AndroidUtilities.dp(12));

        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity(), resourcesProvider);
        builder.setTitle(title);
        builder.setView(editText);
        builder.setPositiveButton(LocaleController.getString(R.string.OK), (dialog, which) -> onValueSaved.onSaved(editText.getText().toString()));
        builder.setNegativeButton(LocaleController.getString(R.string.Cancel), null);
        showDialog(builder.create());
    }

    private String buildSourcesValue(Set<Long> sourceIds) {
        SmartMonitorConfig config = SmartMonitorStorage.getConfig();
        if (config.sources == null || config.sources.isEmpty()) {
            return LocaleController.getString(R.string.SmartMonitorNotConfigured);
        }
        int enabled = 0;
        for (SmartMonitorSource source : config.sources) {
            if (source != null && source.enabled) {
                enabled++;
            }
        }
        return String.format(Locale.US, "%d (%d on)", config.sources.size(), enabled);
    }

    private String buildKeywordsValue(SmartMonitorConfig config) {
        SmartMonitorRule rule = findRule(config, SmartMonitorRule.TYPE_KEYWORD);
        int count = rule == null || rule.includeKeywords == null ? 0 : rule.includeKeywords.size();
        return count == 0 ? LocaleController.getString(R.string.SmartMonitorNotConfigured) : String.format(Locale.US, "%d", count);
    }

    private String buildRegexValue(SmartMonitorConfig config) {
        SmartMonitorRule rule = findRule(config, SmartMonitorRule.TYPE_REGEX);
        int count = rule == null || rule.regexList == null ? 0 : rule.regexList.size();
        return count == 0 ? LocaleController.getString(R.string.SmartMonitorNotConfigured) : String.format(Locale.US, "%d", count);
    }

    private boolean isLlmRuleEnabled(SmartMonitorConfig config) {
        SmartMonitorRule llm = findRule(config, SmartMonitorRule.TYPE_LLM_TOPIC);
        return llm != null && llm.enabled;
    }

    private String buildLlmProviderValue(SmartMonitorConfig config) {
        return switch (config.llmProvider) {
            case SmartMonitorConfig.LLM_PROVIDER_BUILTIN -> LocaleController.getString(R.string.SmartMonitorProviderBuiltIn);
            case SmartMonitorConfig.LLM_PROVIDER_EXTERNAL -> LocaleController.getString(R.string.SmartMonitorProviderExternal);
            default -> LocaleController.getString(R.string.SmartMonitorProviderNone);
        };
    }

    private String buildMaskedApiKey(String value) {
        if (TextUtils.isEmpty(value)) {
            return LocaleController.getString(R.string.SmartMonitorNotConfigured);
        }
        int len = value.length();
        if (len <= 8) {
            return "********";
        }
        return value.substring(0, 4) + "..." + value.substring(len - 4);
    }

    private String buildQuotaValue(SmartMonitorConfig config) {
        return String.format(Locale.US, "%d/day (%d used)", config.llmMaxCallsPerDay, Math.max(0, config.llmCallsToday));
    }

    private String buildFallbackValue(SmartMonitorConfig config) {
        if (SmartMonitorConfig.LLM_FALLBACK_SKIP_SILENT.equals(config.llmFallback)) {
            return LocaleController.getString(R.string.SmartMonitorFallbackSkipSilent);
        }
        return LocaleController.getString(R.string.SmartMonitorFallbackRulesOnly);
    }

    private String buildQuietHoursValue(SmartMonitorConfig config) {
        return String.format(Locale.US, "%02d:00-%02d:00", config.quietHoursStart, config.quietHoursEnd);
    }

    private SmartMonitorRule getOrCreateRule(SmartMonitorConfig config, int type) {
        SmartMonitorRule existing = findRule(config, type);
        if (existing != null) {
            return existing;
        }
        SmartMonitorRule created = new SmartMonitorRule();
        created.type = type;
        created.enabled = true;
        if (type == SmartMonitorRule.TYPE_REGEX) {
            created.ruleId = "regex-rule";
            created.name = "Regex Rule";
        } else if (type == SmartMonitorRule.TYPE_LLM_TOPIC) {
            created.ruleId = "llm-topic-rule";
            created.name = "LLM Topic Rule";
        } else {
            created.ruleId = "keyword-rule";
            created.name = "Keyword Rule";
        }
        created.order = config.rules.size();
        config.rules.add(created);
        return created;
    }

    private SmartMonitorRule findRule(SmartMonitorConfig config, int type) {
        if (config.rules == null) {
            return null;
        }
        for (SmartMonitorRule rule : config.rules) {
            if (rule != null && rule.type == type) {
                return rule;
            }
        }
        return null;
    }

    private Set<Long> parseLongCsv(String value) {
        Set<Long> ids = new LinkedHashSet<>();
        if (TextUtils.isEmpty(value)) {
            return ids;
        }
        String[] parts = value.split(",");
        for (String part : parts) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            try {
                ids.add(Long.parseLong(trimmed));
            } catch (NumberFormatException ignore) {
            }
        }
        return ids;
    }

    private String joinLongs(Set<Long> values) {
        if (values == null || values.isEmpty()) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        for (Long value : values) {
            if (value == null) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append(",");
            }
            builder.append(value);
        }
        return builder.toString();
    }

    private List<String> parseStringCsv(String value) {
        List<String> parsed = new ArrayList<>();
        if (TextUtils.isEmpty(value)) {
            return parsed;
        }
        String[] parts = value.split(",");
        for (String part : parts) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                parsed.add(trimmed);
            }
        }
        return parsed;
    }

    private String joinStrings(List<String> values) {
        if (values == null || values.isEmpty()) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        for (String value : values) {
            if (TextUtils.isEmpty(value)) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append(",");
            }
            builder.append(value);
        }
        return builder.toString();
    }

    private interface OnValueSaved {
        void onSaved(String value);
    }

    private interface OnIndexSelected {
        void onSelected(int which);
    }

    private void showSimpleSelectDialog(String title, CharSequence[] values, OnIndexSelected selected) {
        if (getParentActivity() == null) {
            return;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity(), resourcesProvider);
        builder.setTitle(title);
        builder.setItems(values, (dialog, which) -> selected.onSelected(which));
        builder.setNegativeButton(LocaleController.getString(R.string.Cancel), null);
        showDialog(builder.create());
    }
}
