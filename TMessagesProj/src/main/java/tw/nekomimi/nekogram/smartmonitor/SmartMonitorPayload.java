package tw.nekomimi.nekogram.smartmonitor;

import java.util.ArrayList;
import java.util.List;

class SmartMonitorPayload {
    SmartMonitorConfig config;
    List<SmartMonitorEvent> events = new ArrayList<>();
}
