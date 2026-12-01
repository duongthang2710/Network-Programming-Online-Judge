package SOAP;

public class ProductY {
    private String name;
    private double price;
    private double taxRate;
    private double discount;
    private double finalPrice;

    public ProductY() { }

    public String getName() { return name; }
    public void setName(String value) { name = value; }
    public double getPrice() { return price; }
    public void setPrice(double value) { price = value; }
    public double getTaxRate() { return taxRate; }
    public void setTaxRate(double value) { taxRate = value; }
    public double getDiscount() { return discount; }
    public void setDiscount(double value) { discount = value; }
    public double getFinalPrice() { return finalPrice; }
    public void setFinalPrice(double value) { finalPrice = value; }
}
