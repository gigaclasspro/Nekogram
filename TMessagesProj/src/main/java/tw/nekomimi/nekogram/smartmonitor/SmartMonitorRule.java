package tw.nekomimi.nekogram.smartmonitor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

public class SmartMonitorRule {
    public static final int TYPE_KEYWORD = 0;
    public static final int TYPE_REGEX = 1;
    public static final int TYPE_LLM_TOPIC = 2;

    public String ruleId;
    public String name;
    public boolean enabled = true;
    public int order;
    public int type = TYPE_KEYWORD;
    public int severity = SmartMonitorSeverity.NORMAL;
    public boolean stopOnMatch = true;
    public List<String> includeKeywords = new ArrayList<>();
    public List<String> excludeKeywords = new ArrayList<>();
    public List<String> regexList = new ArrayList<>();
    public List<Long> includeSourceIds = new ArrayList<>();
    public List<Long> excludeSourceIds = new ArrayList<>();

    public boolean matches(String text) {
        if (!enabled || isEmpty(text)) {
            return false;
        }
        return switch (type) {
            case TYPE_REGEX -> matchesRegex(text);
            case TYPE_KEYWORD -> matchesKeywords(text);
            default -> false;
        };
    }

    private boolean matchesKeywords(String text) {
        if (includeKeywords == null || includeKeywords.isEmpty()) {
            return false;
        }
        String lower = text.toLowerCase(Locale.US);
        for (String excluded : excludeKeywords) {
            if (!isEmpty(excluded) && lower.contains(excluded.toLowerCase(Locale.US))) {
                return false;
            }
        }
        for (String included : includeKeywords) {
            if (!isEmpty(included) && lower.contains(included.toLowerCase(Locale.US))) {
                return true;
            }
        }
        return false;
    }

    private boolean matchesRegex(String text) {
        if (regexList == null || regexList.isEmpty()) {
            return false;
        }
        for (String regex : regexList) {
            if (isEmpty(regex)) {
                continue;
            }
            try {
                if (Pattern.compile(regex, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(text).find()) {
                    return true;
                }
            } catch (PatternSyntaxException ignore) {
            }
        }
        return false;
    }

    public boolean appliesToSource(long sourceId) {
        if (excludeSourceIds != null) {
            for (Long excluded : excludeSourceIds) {
                if (excluded != null && excluded == sourceId) {
                    return false;
                }
            }
        }
        if (includeSourceIds == null || includeSourceIds.isEmpty()) {
            return true;
        }
        for (Long included : includeSourceIds) {
            if (included != null && included == sourceId) {
                return true;
            }
        }
        return false;
    }

    private static boolean isEmpty(String value) {
        return value == null || value.isEmpty();
    }
}
