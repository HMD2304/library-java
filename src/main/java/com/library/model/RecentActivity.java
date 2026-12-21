package com.library.model;
public class RecentActivity {
  private final String ticketId,readerId,readerName,bookId,bookTitle,borrowDate,dueDate,status;
  public RecentActivity(String ticketId,String readerId,String readerName,String bookId,String bookTitle,String borrowDate,String dueDate,String status){
    this.ticketId=ticketId;this.readerId=readerId;this.readerName=readerName;this.bookId=bookId;this.bookTitle=bookTitle;
    this.borrowDate=borrowDate;this.dueDate=dueDate;this.status=status;
  }
  public String getTicketId(){return ticketId;} public String getReaderId(){return readerId;}
  public String getReaderName(){return readerName;} public String getBookId(){return bookId;}
  public String getBookTitle(){return bookTitle;} public String getBorrowDate(){return borrowDate;}
  public String getDueDate(){return dueDate;} public String getStatus(){return status;}
}
