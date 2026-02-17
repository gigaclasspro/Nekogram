package tw.nekomimi.nekogram.smartmonitor;

public class SmartMonitorEvent {
    public static final int STATUS_UNREAD = 0;
    public static final int STATUS_READ = 1;

    public String eventId;
    public long timestamp;
    public int account;
    public long sourceId;
    public int messageId;
    public String matchedRuleId;
    public int severity;
    public String title;
    public String snippet;
    public int status = STATUS_UNREAD;
}
