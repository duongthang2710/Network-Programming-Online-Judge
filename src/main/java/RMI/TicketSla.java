package RMI;

import java.io.Serial;
import java.io.Serializable;

public class TicketSla implements Serializable {
    @Serial private static final long serialVersionUID = 20260517L;
    private String ticketId;
    private String priority;
    private int openedHoursAgo;
    private boolean breached;
    private String action;

    public TicketSla() { }
    public TicketSla(String ticketId, String priority, int openedHoursAgo) {
        this.ticketId = ticketId; this.priority = priority; this.openedHoursAgo = openedHoursAgo;
    }
    public String getTicketId() { return ticketId; }
    public void setTicketId(String value) { ticketId = value; }
    public String getPriority() { return priority; }
    public void setPriority(String value) { priority = value; }
    public int getOpenedHoursAgo() { return openedHoursAgo; }
    public void setOpenedHoursAgo(int value) { openedHoursAgo = value; }
    public boolean isBreached() { return breached; }
    public void setBreached(boolean value) { breached = value; }
    public String getAction() { return action; }
    public void setAction(String value) { action = value; }
}
