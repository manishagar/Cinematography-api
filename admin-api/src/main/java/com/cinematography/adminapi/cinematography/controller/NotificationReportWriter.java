package com.cinematography.adminapi.cinematography.controller;
import java.util.*;import java.io.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.pdfbox.pdmodel.*;import org.apache.pdfbox.pdmodel.font.*;import org.apache.pdfbox.pdmodel.common.PDRectangle;
final class NotificationReportWriter {
 static byte[] write(String kind,String format,List<?> rows)throws IOException{
 String[] cols=switch(kind){case "history"->new String[]{"delivery_id","event_type","recipient_masked","subject_label","delivery_status","created_at"};case "audit"->new String[]{"audit_id","action_type","object_code","actor_id","created_at"};default->new String[]{"queue_id","request_id","event_type","status","attempts","due_at","updated_at"};};
 ByteArrayOutputStream out=new ByteArrayOutputStream();
 if(format.equals("xlsx")){try(var book=new XSSFWorkbook()){var sheet=book.createSheet(kind);var title=sheet.createRow(0);title.createCell(0).setCellValue("SHREE VANI | Notification "+kind+" | UTC");sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(0,0,0,cols.length-1));var style=book.createCellStyle();var bold=book.createFont();bold.setBold(true);style.setFont(bold);title.getCell(0).setCellStyle(style);var header=sheet.createRow(1);for(int j=0;j<cols.length;j++){var cell=header.createCell(j);cell.setCellValue(cols[j]);cell.setCellStyle(style);sheet.setColumnWidth(j,7000);}int i=2;for(Object item:rows){var row=sheet.createRow(i++);for(int j=0;j<cols.length;j++)row.createCell(j).setCellValue(value(item,cols[j]));}sheet.createFreezePane(0,2);book.write(out);}}
 else {try(var doc=new PDDocument()){var font=new PDType1Font(Standard14Fonts.FontName.HELVETICA);for(int start=0;start<Math.max(1,rows.size());start+=35){var page=new PDPage(new PDRectangle(842,595));doc.addPage(page);try(var c=new PDPageContentStream(doc,page)){line(c,new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD),575,"SHREE VANI | Notification "+kind.toUpperCase(java.util.Locale.ROOT));line(c,font,560,"UTC | Records: "+rows.size()+" | page "+(start/35+1));line(c,font,542,String.join(" | ",cols));for(int i=start;i<Math.min(start+35,rows.size());i++){var vals=new ArrayList<String>();for(String col:cols)vals.add(value(rows.get(i),col));line(c,font,525-(i-start)*14,String.join(" | ",vals));}}}doc.save(out);}}
 return out.toByteArray();}
 static String value(Object row,String col){Object v=((Map<?,?>)row).get(col);return v==null?"":v.toString();}
 static void line(PDPageContentStream c,PDFont font,int y,String text)throws IOException{String safe=text.replaceAll("[^ -~]","?");float size=8;while(font.getStringWidth(safe)*size/1000>800&&safe.length()>0)safe=safe.substring(0,safe.length()-1);c.beginText();c.setFont(font,size);c.newLineAtOffset(20,y);c.showText(safe);c.endText();}
}
