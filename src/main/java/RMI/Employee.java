package RMI;
import java.io.Serial; import java.io.Serializable;
public class Employee implements Serializable {
 @Serial private static final long serialVersionUID=20241119L;
 private String id,name; private double baseSalary,finalSalary; private int experienceYears;
 public Employee(){} public Employee(String id,String name,double baseSalary,int experienceYears){this.id=id;this.name=name;this.baseSalary=baseSalary;this.experienceYears=experienceYears;}
 public String getId(){return id;} public void setId(String v){id=v;} public String getName(){return name;} public void setName(String v){name=v;}
 public double getBaseSalary(){return baseSalary;} public void setBaseSalary(double v){baseSalary=v;} public int getExperienceYears(){return experienceYears;} public void setExperienceYears(int v){experienceYears=v;}
 public double getFinalSalary(){return finalSalary;} public void setFinalSalary(double v){finalSalary=v;}
}
