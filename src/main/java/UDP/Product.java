package UDP;

import java.io.Serial;
import java.io.Serializable;

public class Product implements Serializable {
    @Serial private static final long serialVersionUID = 20161107L;
    private String id;
    private String code;
    private String name;
    private int quantity;

    public Product() { }
    public Product(String id, String code, String name, int quantity) {
        this.id = id; this.code = code; this.name = name; this.quantity = quantity;
    }
    public String getId() { return id; }
    public void setId(String value) { id = value; }
    public String getCode() { return code; }
    public void setCode(String value) { code = value; }
    public String getName() { return name; }
    public void setName(String value) { name = value; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int value) { quantity = value; }
}
