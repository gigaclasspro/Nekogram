package tw.nekomimi.nekogram.settings;

import android.text.InputType;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import tw.nekomimi.nekogram.smartmonitor.SmartMonitorConfig;
import tw.nekomimi.nekogram.smartmonitor.SmartMonitorRule;
import tw.nekomimi.nekogram.smartmonitor.SmartMonitorSeverity;
import tw.nekomimi.nekogram.smartmonitor.SmartMonitorStorage;

public class SmartMonitorRulesActivity extends BaseNekoSettingsActivity {

    private final int addRuleRow = rowId++;
    private static final int RULE_ROW_BASE = 20000;

    private final List<SmartMonitorRule> sortedRules = new ArrayList<>();

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        SmartMonitorConfig config = SmartMonitorStorage.getConfig();
        sortedRules.clear();
        if (config.rules != null) {
            for (SmartMonitorRule rule : config.rules) {
                if (rule != null) {
                    sortedRules.add(rule);
                }
            }
            sortedRules.sort(Comparator.comparingInt(r -> r.order));
        }

        items.add(UItem.asHeader(LocaleController.getString(R.string.SmartMonitorRules)));
        items.add(TextSettingsCellFactory.of(addRuleRow, LocaleController.getString(R.string.SmartMonitorAddRule)).slug("addRule"));
        items.add(UItem.asShadow(null));

        if (sortedRules.isEmpty()) {
            items.add(TextDetailSettingsCellFactory.of(RULE_ROW_BASE, LocaleController.getString(R.string.SmartMonitorNoRules), LocaleController.getString(R.string.SmartMonitorNoRulesDesc)).setEnabled(false));
            items.add(UItem.asShadow(null));
            return;
        }

        for (int i = 0; i < sortedRules.size(); i++) {
            SmartMonitorRule rule = sortedRules.get(i);
            String subtitle = String.format(Locale.US, "%s | %s | %s | #%d",
                    getRuleTypeTitle(rule.type),
                    getSeverityTitle(rule.severity),
                    buildScopeSummary(rule),
                    i + 1);
            items.add(UItem.asCheck(RULE_ROW_BASE + i, rule.name, subtitle).setChecked(rule.enabled));
        }
        items.add(UItem.asShadow(LocaleController.getString(R.string.SmartMonitorRulesLongPressHint)));
    }

    @Override
    protected void onItemClick(UItem item, View view, int position, float x, float y) {
        if (item.id == addRuleRow) {
            showAddRuleDialog();
            return;
        }
        if (item.id < RULE_ROW_BASE) {
            return;
        }
        int index = item.id - RULE_ROW_BASE;
        if (index < 0 || index >= sortedRules.size()) {
            return;
        }

        SmartMonitorRule rule = sortedRules.get(index);
        rule.enabled = !rule.enabled;
        persistRules();
        if (view instanceof TextCheckCell) {
            ((TextCheckCell) view).setChecked(rule.enabled);
        } else {
            listView.adapter.update(true);
        }
    }

    @Override
    protected boolean onItemLongClick(UItem item, View view, int position, float x, float y) {
        if (item.id < RULE_ROW_BASE || getParentActivity() == null) {
            return false;
        }
        int index = item.id - RULE_ROW_BASE;
        if (index < 0 || index >= sortedRules.size()) {
            return false;
        }
        SmartMonitorRule rule = sortedRules.get(index);
        showRuleActions(rule, index);
        return true;
    }

    @Override
    protected String getActionBarTitle() {
        return LocaleController.getString(R.string.SmartMonitorRules);
    }

    @Override
    protected String getKey() {
        return "sm-rules";
    }

    private void showAddRuleDialog() {
        if (getParentActivity() == null) {
            return;
        }
        CharSequence[] values = new CharSequence[]{
                LocaleController.getString(R.string.SmartMonitorRuleKeyword),
                LocaleController.getString(R.string.SmartMonitorRuleRegex),
                LocaleController.getString(R.string.SmartMonitorLlmRule)
        };
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity(), resourcesProvider);
        builder.setTitle(LocaleController.getString(R.string.SmartMonitorAddRule));
        builder.setItems(values, (dialog, which) -> {
            SmartMonitorConfig config = SmartMonitorStorage.getConfig();
            if (config.rules == null) {
                config.rules = new ArrayList<>();
            }
            SmartMonitorRule rule = new SmartMonitorRule();
            rule.type = which == 1 ? SmartMonitorRule.TYPE_REGEX : (which == 2 ? SmartMonitorRule.TYPE_LLM_TOPIC : SmartMonitorRule.TYPE_KEYWORD);
            rule.name = which == 1 ? "Regex Rule" : (which == 2 ? "LLM Topic Rule" : "Keyword Rule");
            rule.ruleId = "rule-" + System.currentTimeMillis();
            rule.enabled = true;
            rule.order = config.rules.size();
            if (rule.type == SmartMonitorRule.TYPE_KEYWORD) {
                rule.includeKeywords.add("alert");
            } else if (rule.type == SmartMonitorRule.TYPE_REGEX) {
                rule.regexList.add("error");
            }
            config.rules.add(rule);
            SmartMonitorStorage.saveConfig(config);
            listView.adapter.update(true);
        });
        builder.setNegativeButton(LocaleController.getString(R.string.Cancel), null);
        showDialog(builder.create());
    }

    private void showRuleActions(SmartMonitorRule rule, int index) {
        CharSequence[] actions = new CharSequence[]{
                LocaleController.getString(R.string.SmartMonitorEditRuleName),
                LocaleController.getString(R.string.SmartMonitorEditCondition),
                LocaleController.getString(R.string.SmartMonitorEditScope),
                LocaleController.getString(R.string.SmartMonitorChangeSeverity),
                LocaleController.getString(R.string.SmartMonitorMoveUp),
                LocaleController.getString(R.string.SmartMonitorMoveDown),
                LocaleController.getString(R.string.Delete)
        };
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity(), resourcesProvider);
        builder.setTitle(rule.name);
        builder.setItems(actions, (dialog, which) -> {
            if (which == 0) {
                editRuleName(rule);
            } else if (which == 1) {
                editRuleCondition(rule);
            } else if (which == 2) {
                editRuleScope(rule);
            } else if (which == 3) {
                selectSeverity(rule);
            } else if (which == 4) {
                moveRule(index, -1);
            } else if (which == 5) {
                moveRule(index, 1);
            } else if (which == 6) {
                removeRule(index);
            }
        });
        builder.setNegativeButton(LocaleController.getString(R.string.Cancel), null);
        showDialog(builder.create());
    }

    private void editRuleName(SmartMonitorRule rule) {
        showInputDialog(LocaleController.getString(R.string.SmartMonitorEditRuleName), rule.name, LocaleController.getString(R.string.SmartMonitorRuleNameHint), updated -> {
            String trimmed = updated == null ? "" : updated.trim();
            if (!trimmed.isEmpty()) {
                rule.name = trimmed;
                persistRules();
                listView.adapter.update(true);
            }
        });
    }

    private void editRuleCondition(SmartMonitorRule rule) {
        if (rule.type == SmartMonitorRule.TYPE_LLM_TOPIC) {
            return;
        }
        String title = rule.type == SmartMonitorRule.TYPE_REGEX ? LocaleController.getString(R.string.SmartMonitorRegexHint) : LocaleController.getString(R.string.SmartMonitorKeywordsHint);
        String value = rule.type == SmartMonitorRule.TYPE_REGEX ? joinCsv(rule.regexList) : joinCsv(rule.includeKeywords);
        showInputDialog(LocaleController.getString(R.string.SmartMonitorEditCondition), value, title, updated -> {
            List<String> parsed = parseCsv(updated);
            if (rule.type == SmartMonitorRule.TYPE_REGEX) {
                rule.regexList = parsed;
            } else {
                rule.includeKeywords = parsed;
            }
            persistRules();
            listView.adapter.update(true);
        });
    }

    private void editRuleScope(SmartMonitorRule rule) {
        showInputDialog(
                LocaleController.getString(R.string.SmartMonitorScopeIncludeTitle),
                joinLongCsv(rule.includeSourceIds),
                LocaleController.getString(R.string.SmartMonitorScopeIncludeHint),
                includeValue -> {
                    rule.includeSourceIds = parseLongCsv(includeValue);
                    showInputDialog(
                            LocaleController.getString(R.string.SmartMonitorScopeExcludeTitle),
                            joinLongCsv(rule.excludeSourceIds),
                            LocaleController.getString(R.string.SmartMonitorScopeExcludeHint),
                            excludeValue -> {
                                rule.excludeSourceIds = parseLongCsv(excludeValue);
                                persistRules();
                                listView.adapter.update(true);
                            }
                    );
                }
        );
    }

    private void selectSeverity(SmartMonitorRule rule) {
        if (getParentActivity() == null) {
            return;
        }
        CharSequence[] values = new CharSequence[]{
                LocaleController.getString(R.string.SmartMonitorSeveritySilent),
                LocaleController.getString(R.string.SmartMonitorSeverityNormal),
                LocaleController.getString(R.string.SmartMonitorSeverityCritical)
        };
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity(), resourcesProvider);
        builder.setTitle(LocaleController.getString(R.string.SmartMonitorChangeSeverity));
        builder.setItems(values, (dialog, which) -> {
            rule.severity = switch (which) {
                case 0 -> SmartMonitorSeverity.SILENT;
                case 2 -> SmartMonitorSeverity.CRITICAL;
                default -> SmartMonitorSeverity.NORMAL;
            };
            persistRules();
            listView.adapter.update(true);
        });
        builder.setNegativeButton(LocaleController.getString(R.string.Cancel), null);
        showDialog(builder.create());
    }

    private void moveRule(int index, int direction) {
        SmartMonitorConfig config = SmartMonitorStorage.getConfig();
        if (config.rules == null) {
            return;
        }
        List<SmartMonitorRule> rules = new ArrayList<>();
        for (SmartMonitorRule rule : config.rules) {
            if (rule != null) {
                rules.add(rule);
            }
        }
        rules.sort(Comparator.comparingInt(r -> r.order));
        int newIndex = index + direction;
        if (index < 0 || index >= rules.size() || newIndex < 0 || newIndex >= rules.size()) {
            return;
        }
        SmartMonitorRule moved = rules.remove(index);
        rules.add(newIndex, moved);
        normalizeOrder(rules);
        config.rules = rules;
        SmartMonitorStorage.saveConfig(config);
        listView.adapter.update(true);
    }

    private void removeRule(int index) {
        SmartMonitorConfig config = SmartMonitorStorage.getConfig();
        if (config.rules == null) {
            return;
        }
        List<SmartMonitorRule> rules = new ArrayList<>();
        for (SmartMonitorRule rule : config.rules) {
            if (rule != null) {
                rules.add(rule);
            }
        }
        rules.sort(Comparator.comparingInt(r -> r.order));
        if (index < 0 || index >= rules.size()) {
            return;
        }
        rules.remove(index);
        normalizeOrder(rules);
        config.rules = rules;
        SmartMonitorStorage.saveConfig(config);
        listView.adapter.update(true);
    }

    private void persistRules() {
        SmartMonitorConfig config = SmartMonitorStorage.getConfig();
        List<SmartMonitorRule> rules = new ArrayList<>(sortedRules);
        normalizeOrder(rules);
        config.rules = rules;
        SmartMonitorStorage.saveConfig(config);
    }

    private void normalizeOrder(List<SmartMonitorRule> rules) {
        for (int i = 0; i < rules.size(); i++) {
            rules.get(i).order = i;
        }
    }

    private String getRuleTypeTitle(int type) {
        return switch (type) {
            case SmartMonitorRule.TYPE_REGEX -> LocaleController.getString(R.string.SmartMonitorRuleRegex);
            case SmartMonitorRule.TYPE_LLM_TOPIC -> LocaleController.getString(R.string.SmartMonitorLlmRule);
            default -> LocaleController.getString(R.string.SmartMonitorRuleKeyword);
        };
    }

    private String getSeverityTitle(int severity) {
        return switch (severity) {
            case SmartMonitorSeverity.CRITICAL -> LocaleController.getString(R.string.SmartMonitorSeverityCritical);
            case SmartMonitorSeverity.SILENT -> LocaleController.getString(R.string.SmartMonitorSeveritySilent);
            default -> LocaleController.getString(R.string.SmartMonitorSeverityNormal);
        };
    }

    private void showInputDialog(String title, String initialValue, String hint, OnValueSaved onValueSaved) {
        if (getParentActivity() == null) {
            return;
        }
        EditText editText = new EditText(getParentActivity());
        editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        editText.setText(initialValue);
        editText.setHint(hint);

        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity(), resourcesProvider);
        builder.setTitle(title);
        builder.setView(editText);
        builder.setPositiveButton(LocaleController.getString(R.string.OK), (dialog, which) -> onValueSaved.onSaved(editText.getText().toString()));
        builder.setNegativeButton(LocaleController.getString(R.string.Cancel), null);
        showDialog(builder.create());
    }

    private List<String> parseCsv(String value) {
        List<String> list = new ArrayList<>();
        if (TextUtils.isEmpty(value)) {
            return list;
        }
        String[] parts = value.split(",");
        for (String part : parts) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                list.add(trimmed);
            }
        }
        return list;
    }

    private String joinCsv(List<String> value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        for (String item : value) {
            if (TextUtils.isEmpty(item)) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append(",");
            }
            builder.append(item);
        }
        return builder.toString();
    }

    private List<Long> parseLongCsv(String value) {
        List<Long> list = new ArrayList<>();
        if (TextUtils.isEmpty(value)) {
            return list;
        }
        String[] parts = value.split(",");
        for (String part : parts) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            try {
                list.add(Long.parseLong(trimmed));
            } catch (Exception ignore) {
            }
        }
        return list;
    }

    private String joinLongCsv(List<Long> value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        for (Long item : value) {
            if (item == null) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append(",");
            }
            builder.append(item);
        }
        return builder.toString();
    }

    private String buildScopeSummary(SmartMonitorRule rule) {
        int includeCount = rule.includeSourceIds == null ? 0 : rule.includeSourceIds.size();
        int excludeCount = rule.excludeSourceIds == null ? 0 : rule.excludeSourceIds.size();
        if (includeCount == 0 && excludeCount == 0) {
            return LocaleController.getString(R.string.SmartMonitorScopeGlobal);
        }
        return String.format(Locale.US, "in:%d ex:%d", includeCount, excludeCount);
    }

    private interface OnValueSaved {
        void onSaved(String value);
    }
}
