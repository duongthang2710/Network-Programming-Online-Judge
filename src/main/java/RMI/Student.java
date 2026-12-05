package RMI;
import java.io.Serial; import java.io.Serializable;
public class Student implements Serializable {
 @Serial private static final long serialVersionUID=20241130L;
 private String id,name,code; private int enrollmentYear;
 public Student(){} public Student(String id,String name,int enrollmentYear){this.id=id;this.name=name;this.enrollmentYear=enrollmentYear;}
 public String getId(){return id;} public void setId(String v){id=v;} public String getName(){return name;} public void setName(String v){name=v;} public int getEnrollmentYear(){return enrollmentYear;} public void setEnrollmentYear(int v){enrollmentYear=v;} public String getCode(){return code;} public void setCode(String v){code=v;}
}
