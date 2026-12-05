package TCP;

import java.io.Serial;
import java.io.Serializable;

public class Customer implements Serializable {
    @Serial private static final long serialVersionUID = 20170711L;
    private int id;
    private String code;
    private String name;
    private String dayOfBirth;
    private String userName;

    public Customer() { }
    public Customer(int id, String code, String name, String dayOfBirth, String userName) {
        this.id = id; this.code = code; this.name = name;
        this.dayOfBirth = dayOfBirth; this.userName = userName;
    }
    public int getId() { return id; }
    public void setId(int value) { id = value; }
    public String getCode() { return code; }
    public void setCode(String value) { code = value; }
    public String getName() { return name; }
    public void setName(String value) { name = value; }
    public String getDayOfBirth() { return dayOfBirth; }
    public void setDayOfBirth(String value) { dayOfBirth = value; }
    public String getUserName() { return userName; }
    public void setUserName(String value) { userName = value; }
}
