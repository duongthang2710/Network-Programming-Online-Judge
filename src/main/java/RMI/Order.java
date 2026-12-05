package RMI;
import java.io.Serial; import java.io.Serializable;
public class Order implements Serializable {
 @Serial private static final long serialVersionUID=20241132L;
 private String id,customerCode,orderDate,shippingType,orderCode;
 public Order(){} public Order(String id,String customerCode,String orderDate,String shippingType){this.id=id;this.customerCode=customerCode;this.orderDate=orderDate;this.shippingType=shippingType;}
 public String getId(){return id;} public void setId(String v){id=v;} public String getCustomerCode(){return customerCode;} public void setCustomerCode(String v){customerCode=v;} public String getOrderDate(){return orderDate;} public void setOrderDate(String v){orderDate=v;} public String getShippingType(){return shippingType;} public void setShippingType(String v){shippingType=v;} public String getOrderCode(){return orderCode;} public void setOrderCode(String v){orderCode=v;}
}
