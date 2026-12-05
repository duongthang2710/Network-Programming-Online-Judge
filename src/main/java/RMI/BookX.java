package RMI;
import java.io.Serial; import java.io.Serializable;
public class BookX implements Serializable {
 @Serial private static final long serialVersionUID=20241124L;
 private String id,title,author,genre,code; private int yearPublished;
 public BookX(){} public BookX(String id,String title,String author,int yearPublished,String genre){this.id=id;this.title=title;this.author=author;this.yearPublished=yearPublished;this.genre=genre;}
 public String getId(){return id;} public void setId(String v){id=v;} public String getTitle(){return title;} public void setTitle(String v){title=v;} public String getAuthor(){return author;} public void setAuthor(String v){author=v;}
 public int getYearPublished(){return yearPublished;} public void setYearPublished(int v){yearPublished=v;} public String getGenre(){return genre;} public void setGenre(String v){genre=v;} public String getCode(){return code;} public void setCode(String v){code=v;}
}
