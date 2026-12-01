package UDP;

import java.io.Serial;
import java.io.Serializable;

public class PricedProduct implements Serializable {
    @Serial private static final long serialVersionUID = 20260517L;

    private String id;
    private String name;
    private double basePrice;
    private double taxRate;
    private double discountRate;
    private double finalPrice;

    public PricedProduct() { }

    public PricedProduct(String id, String name, double basePrice,
                         double taxRate, double discountRate) {
        this.id = id;
        this.name = name;
        this.basePrice = basePrice;
        this.taxRate = taxRate;
        this.discountRate = discountRate;
    }

    public String getId() { return id; }
    public void setId(String value) { id = value; }
    public String getName() { return name; }
    public void setName(String value) { name = value; }
    public double getBasePrice() { return basePrice; }
    public void setBasePrice(double value) { basePrice = value; }
    public double getTaxRate() { return taxRate; }
    public void setTaxRate(double value) { taxRate = value; }
    public double getDiscountRate() { return discountRate; }
    public void setDiscountRate(double value) { discountRate = value; }
    public double getFinalPrice() { return finalPrice; }
    public void setFinalPrice(double value) { finalPrice = value; }
}
