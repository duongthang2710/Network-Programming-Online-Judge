package RMI;
import java.io.Serial; import java.io.Serializable;
public class Event implements Serializable {
 @Serial private static final long serialVersionUID=20241131L;
 private String id,eventName,eventDate,eventCode; private int expectedAttendance;
 public Event(){} public Event(String id,String eventName,String eventDate,int expectedAttendance){this.id=id;this.eventName=eventName;this.eventDate=eventDate;this.expectedAttendance=expectedAttendance;}
 public String getId(){return id;} public void setId(String v){id=v;} public String getEventName(){return eventName;} public void setEventName(String v){eventName=v;} public String getEventDate(){return eventDate;} public void setEventDate(String v){eventDate=v;} public int getExpectedAttendance(){return expectedAttendance;} public void setExpectedAttendance(int v){expectedAttendance=v;} public String getEventCode(){return eventCode;} public void setEventCode(String v){eventCode=v;}
}
