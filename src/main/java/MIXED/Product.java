package MIXED;

import java.io.Serial;
import java.io.Serializable;

import jakarta.xml.bind.annotation.XmlElement;

public class Product implements Serializable {
    @Serial private static final long serialVersionUID = 20261130L;
    private String studentCode;
    private String qCode;
    private String requestId;
    private String profile;
    private String id;
    private String code;
    private String discountCode;
    private int discount;

    public Product() { }
    public String getStudentCode() { return studentCode; }
    public void setStudentCode(String value) { studentCode = value; }
    @XmlElement(name = "qCode")
    public String getQCode() { return qCode; }
    public void setQCode(String value) { qCode = value; }
    public String getRequestId() { return requestId; }
    public void setRequestId(String value) { requestId = value; }
    public String getProfile() { return profile; }
    public void setProfile(String value) { profile = value; }
    public String getId() { return id; }
    public void setId(String value) { id = value; }
    public String getCode() { return code; }
    public void setCode(String value) { code = value; }
    public String getDiscountCode() { return discountCode; }
    public void setDiscountCode(String value) { discountCode = value; }
    public int getDiscount() { return discount; }
    public void setDiscount(int value) { discount = value; }
}
