package RMI;
import java.io.Serial; import java.io.Serializable;
public class ProductX implements Serializable {
 @Serial private static final long serialVersionUID=20171107L;
 private String id,code,discountCode; private int discount;
 public ProductX(){} public ProductX(String id,String code,String discountCode,int discount){this.id=id;this.code=code;this.discountCode=discountCode;this.discount=discount;}
 public String getId(){return id;} public void setId(String v){id=v;} public String getCode(){return code;} public void setCode(String v){code=v;}
 public String getDiscountCode(){return discountCode;} public void setDiscountCode(String v){discountCode=v;} public int getDiscount(){return discount;} public void setDiscount(int v){discount=v;}
}
