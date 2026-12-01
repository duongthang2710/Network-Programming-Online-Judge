package RMI;

import java.io.Serial;
import java.io.Serializable;

public class OrderTotal implements Serializable {
    @Serial private static final long serialVersionUID = 20260517L;
    private String orderId;
    private double itemsSubtotal;
    private double shippingFee;
    private double discountRate;
    private double total;
    private String status;

    public OrderTotal() { }
    public OrderTotal(String orderId, double itemsSubtotal, double shippingFee, double discountRate) {
        this.orderId = orderId; this.itemsSubtotal = itemsSubtotal;
        this.shippingFee = shippingFee; this.discountRate = discountRate;
    }
    public String getOrderId() { return orderId; }
    public void setOrderId(String value) { orderId = value; }
    public double getItemsSubtotal() { return itemsSubtotal; }
    public void setItemsSubtotal(double value) { itemsSubtotal = value; }
    public double getShippingFee() { return shippingFee; }
    public void setShippingFee(double value) { shippingFee = value; }
    public double getDiscountRate() { return discountRate; }
    public void setDiscountRate(double value) { discountRate = value; }
    public double getTotal() { return total; }
    public void setTotal(double value) { total = value; }
    public String getStatus() { return status; }
    public void setStatus(String value) { status = value; }
}
