package tw.nekomimi.nekogram.smartmonitor;

public class SmartMonitorSource {
    public long sourceId;
    public String title;
    public boolean enabled = true;
    public int defaultSeverity = SmartMonitorSeverity.NORMAL;
    public int severityBoost = 0;
    public boolean bypassQuietHours = false;
    public boolean bypassRateLimit = false;
}
