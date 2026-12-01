package SOAP;

public class Customer {
    private String customerId;
    private int purchaseCount;
    private double totalSpent;

    public Customer() { }

    public String getCustomerId() { return customerId; }
    public void setCustomerId(String value) { customerId = value; }
    public int getPurchaseCount() { return purchaseCount; }
    public void setPurchaseCount(int value) { purchaseCount = value; }
    public double getTotalSpent() { return totalSpent; }
    public void setTotalSpent(double value) { totalSpent = value; }
}
