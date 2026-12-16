package com.library.model;

public class RecentActivity {
    private final String ticketId;
    private final String readerName;
    private final String bookTitle;
    private final String borrowDate;
    private final String dueDate;
    private final String status;

    public RecentActivity(String ticketId, String readerName, String bookTitle,
                          String borrowDate, String dueDate, String status) {
        this.ticketId = ticketId;
        this.readerName = readerName;
        this.bookTitle = bookTitle;
        this.borrowDate = borrowDate;
        this.dueDate = dueDate;
        this.status = status;
    }

    public String getTicketId() { return ticketId; }
    public String getReaderName() { return readerName; }
    public String getBookTitle() { return bookTitle; }
    public String getBorrowDate() { return borrowDate; }
    public String getDueDate() { return dueDate; }
    public String getStatus() { return status; }
}
