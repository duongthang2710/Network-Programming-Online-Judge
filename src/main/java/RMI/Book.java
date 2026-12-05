package RMI;
import java.io.Serial; import java.io.Serializable;
public class Book implements Serializable {
 @Serial private static final long serialVersionUID=20241123L;
 private String id,title,author,code; private int yearPublished,pageCount;
 public Book(){} public Book(String id,String title,String author,int yearPublished,int pageCount){this.id=id;this.title=title;this.author=author;this.yearPublished=yearPublished;this.pageCount=pageCount;}
 public String getId(){return id;} public void setId(String v){id=v;} public String getTitle(){return title;} public void setTitle(String v){title=v;} public String getAuthor(){return author;} public void setAuthor(String v){author=v;}
 public int getYearPublished(){return yearPublished;} public void setYearPublished(int v){yearPublished=v;} public int getPageCount(){return pageCount;} public void setPageCount(int v){pageCount=v;} public String getCode(){return code;} public void setCode(String v){code=v;}
}
