package org.example.quanliphieumuon.model;
import java.time.LocalDate;
public class MuonTraItem {
  private final long ticketKey; private final String maDocGia,tenDocGia,maSach,tenSach,soDienThoai,cccd,trangThai;
  private final LocalDate ngayMuon,hanTra,ngayTraThucTe; private final long soNgayQuaHan;
  public MuonTraItem(long ticketKey,String reader,String name,String book,String title,String phone,String cccd,LocalDate start,LocalDate due,LocalDate returned,String status,long overdue) {
    this.ticketKey=ticketKey; maDocGia=reader; tenDocGia=name; maSach=book; tenSach=title; soDienThoai=phone; this.cccd=cccd; ngayMuon=start; hanTra=due; ngayTraThucTe=returned; trangThai=status; soNgayQuaHan=overdue;
  }
  public long getTicketKey(){return ticketKey;}
  public String getMaPhieu(){return isReturned()?"":"PM-"+ticketKey;}
  public boolean isReturned(){return ngayTraThucTe!=null;}
  public String getMaDocGia(){return maDocGia;} public String getTenDocGia(){return tenDocGia;}
  public String getMaSach(){return maSach;} public String getTenSach(){return tenSach;}
  public String getSoDienThoai(){return soDienThoai;} public String getCccd(){return cccd;}
  public int getSoLuong(){return 1;} public LocalDate getNgayMuon(){return ngayMuon;}
  public LocalDate getHanTra(){return hanTra;} public LocalDate getNgayTraThucTe(){return ngayTraThucTe;}
  public String getTrangThai(){return trangThai;} public long getSoNgayQuaHan(){return soNgayQuaHan;}
}
