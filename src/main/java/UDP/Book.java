package UDP;

import java.io.Serial;
import java.io.Serializable;

public class Book implements Serializable {
    @Serial private static final long serialVersionUID = 20251107L;
    private String id;
    private String title;
    private String author;
    private String isbn;
    private String publishDate;

    public Book() { }
    public Book(String id, String title, String author, String isbn, String publishDate) {
        this.id = id; this.title = title; this.author = author;
        this.isbn = isbn; this.publishDate = publishDate;
    }
    public String getId() { return id; }
    public void setId(String value) { id = value; }
    public String getTitle() { return title; }
    public void setTitle(String value) { title = value; }
    public String getAuthor() { return author; }
    public void setAuthor(String value) { author = value; }
    public String getIsbn() { return isbn; }
    public void setIsbn(String value) { isbn = value; }
    public String getPublishDate() { return publishDate; }
    public void setPublishDate(String value) { publishDate = value; }
}
