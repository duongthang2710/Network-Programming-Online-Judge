package TCP;

import java.io.Serial;
import java.io.Serializable;

public class Address implements Serializable {
    @Serial private static final long serialVersionUID = 20180801L;
    private int id;
    private String code;
    private String addressLine;
    private String city;
    private String postalCode;

    public Address() { }
    public Address(int id, String code, String addressLine, String city, String postalCode) {
        this.id = id; this.code = code; this.addressLine = addressLine;
        this.city = city; this.postalCode = postalCode;
    }
    public int getId() { return id; }
    public void setId(int value) { id = value; }
    public String getCode() { return code; }
    public void setCode(String value) { code = value; }
    public String getAddressLine() { return addressLine; }
    public void setAddressLine(String value) { addressLine = value; }
    public String getCity() { return city; }
    public void setCity(String value) { city = value; }
    public String getPostalCode() { return postalCode; }
    public void setPostalCode(String value) { postalCode = value; }
}
