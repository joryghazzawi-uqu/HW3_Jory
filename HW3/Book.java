/**
 * @brief Represents a book entity in the system.
 */
public class Book implements Comparable<Book> {
    private String title, author, isbn;
    private int copies;

    /**
     * @param title Book title
     * @param author Book author
     * @param isbn 13-digit ISBN
     * @param copies Positive integer of copies
     */
    public Book(String title, String author, String isbn, int copies) {
        this.title = title;
        this.author = author;
        this.isbn = isbn;
        this.copies = copies;
    }

    public String getTitle() { return title; }
    public String getAuthor() { return author; }
    public String getIsbn() { return isbn; }
    public int getCopies() { return copies; }

    @Override
    public String toString() { return title + ":" + author + ":" + isbn + ":" + copies; }

    @Override
    public int compareTo(Book other) { return this.title.compareToIgnoreCase(other.title); }
}



