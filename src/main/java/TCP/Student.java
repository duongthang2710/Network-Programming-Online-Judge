package TCP;

import java.io.Serial;
import java.io.Serializable;

public class Student implements Serializable {
    @Serial private static final long serialVersionUID = 20151107L;

    private int id;
    private String code;
    private float gpa;
    private String gpaLetter;

    public Student() { }

    public Student(int id, String code, float gpa, String gpaLetter) {
        this.id = id;
        this.code = code;
        this.gpa = gpa;
        this.gpaLetter = gpaLetter;
    }

    public int getId() { return id; }
    public void setId(int value) { id = value; }
    public String getCode() { return code; }
    public void setCode(String value) { code = value; }
    public float getGpa() { return gpa; }
    public void setGpa(float value) { gpa = value; }
    public String getGpaLetter() { return gpaLetter; }
    public void setGpaLetter(String value) { gpaLetter = value; }
}
