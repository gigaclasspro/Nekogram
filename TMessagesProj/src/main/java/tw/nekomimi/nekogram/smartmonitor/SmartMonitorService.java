package tw.nekomimi.nekogram.smartmonitor;

import android.text.TextUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.UserConfig;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

public final class SmartMonitorService implements NotificationCenter.NotificationCenterDelegate {

    private static volatile SmartMonitorService instance;

    private final SmartMonitorProcessor processor = new SmartMonitorProcessor();
    private final Set<String> seenMessages = new HashSet<>();
    private final ArrayDeque<String> seenOrder = new ArrayDeque<>();

    public static SmartMonitorService getInstance() {
        if (instance == null) {
            synchronized (SmartMonitorService.class) {
                if (instance == null) {
                    instance = new SmartMonitorService();
                }
            }
        }
        return instance;
    }

    private SmartMonitorService() {
        AndroidUtilities.runOnUIThread(() -> {
            for (int account = 0; account < UserConfig.MAX_ACCOUNT_COUNT; account++) {
                NotificationCenter.getInstance(account).addObserver(this, NotificationCenter.didReceiveNewMessages);
            }
        });
    }

    @Override
    @SuppressWarnings("unchecked")
    public void didReceivedNotification(int id, int account, Object... args) {
        if (id != NotificationCenter.didReceiveNewMessages || args == null || args.length < 3) {
            return;
        }

        boolean scheduled = (Boolean) args[2];
        if (scheduled) {
            return;
        }

        SmartMonitorConfig config = SmartMonitorStorage.getConfig();
        if (!config.enabled) {
            return;
        }

        ArrayList<MessageObject> messages = (ArrayList<MessageObject>) args[1];
        if (messages == null || messages.isEmpty()) {
            return;
        }

        for (MessageObject messageObject : messages) {
            if (messageObject == null) {
                continue;
            }
            if (messageObject.isOut()) {
                continue;
            }

            String dedupeKey = account + ":" + messageObject.getDialogId() + ":" + messageObject.getId();
            if (isSeen(dedupeKey)) {
                continue;
            }

            SmartMonitorEvent event = processor.process(account, messageObject, config);
            if (event == null) {
                continue;
            }

            SmartMonitorStorage.addEvent(event);
            SmartMonitorSource source = SmartMonitorConfigHelper.findSource(config, event.sourceId);
            SmartMonitorNotifier.notifyEvent(ApplicationLoader.applicationContext, event, config, source);

            if (config.debugLog) {
                FileLog.d("SmartMonitor matched: source=" + event.sourceId + " messageId=" + event.messageId + " rule=" + event.matchedRuleId + " severity=" + event.severity + " snippet=" + safeSnippet(event.snippet));
            }
        }
    }

    private boolean isSeen(String key) {
        if (TextUtils.isEmpty(key)) {
            return true;
        }
        if (seenMessages.contains(key)) {
            return true;
        }
        seenMessages.add(key);
        seenOrder.addLast(key);
        if (seenOrder.size() > 2000) {
            String removed = seenOrder.removeFirst();
            seenMessages.remove(removed);
        }
        return false;
    }

    private String safeSnippet(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.replace('\n', ' ').replace('\r', ' ');
    }
}
