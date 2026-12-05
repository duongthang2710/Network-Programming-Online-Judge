package RMI;
import java.io.Serial; import java.io.Serializable;
public class Ticket implements Serializable {
 @Serial private static final long serialVersionUID=20241133L;
 private String id,eventName,saleDate,ticketCode;
 public Ticket(){} public Ticket(String id,String eventName,String saleDate){this.id=id;this.eventName=eventName;this.saleDate=saleDate;}
 public String getId(){return id;} public void setId(String v){id=v;} public String getEventName(){return eventName;} public void setEventName(String v){eventName=v;} public String getSaleDate(){return saleDate;} public void setSaleDate(String v){saleDate=v;} public String getTicketCode(){return ticketCode;} public void setTicketCode(String v){ticketCode=v;}
}
