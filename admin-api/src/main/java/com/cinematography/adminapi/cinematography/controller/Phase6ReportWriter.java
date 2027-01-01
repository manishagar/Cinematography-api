package com.cinematography.adminapi.cinematography.controller;
import java.util.*;
import java.io.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.font.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
final class Phase6ReportWriter {
 static String value(String k,Object v){if(v==null)return "";if(k.equals("created_at")){try{return java.time.Instant.parse(v.toString()).atZone(java.time.ZoneId.of("Asia/Kolkata")).toLocalDateTime().toString()+" IST";}catch(Exception ignored){}}return v.toString();}
 static byte[] write(String format,String[] cols,List<Map<String,Object>> rows)throws IOException{
 var out=new ByteArrayOutputStream();
 if(format.equals("xlsx")){try(var wb=new XSSFWorkbook()){var sheet=wb.createSheet("Audit");var h=sheet.createRow(0);for(int i=0;i<cols.length;i++){h.createCell(i).setCellValue(cols[i]);sheet.setColumnWidth(i,7000);}int n=1;for(var item:rows){var row=sheet.createRow(n++);for(int i=0;i<cols.length;i++)row.createCell(i).setCellValue(value(cols[i],item.get(cols[i])));}sheet.createFreezePane(0,1);wb.write(out);}}
 else {try(var doc=new PDDocument()){var font=new PDType1Font(Standard14Fonts.FontName.HELVETICA);for(int start=0;start<Math.max(1,rows.size());start+=8){var page=new PDPage(PDRectangle.A4);doc.addPage(page);try(var s=new PDPageContentStream(doc,page)){s.beginText();s.setFont(font,10);s.setLeading(12);s.newLineAtOffset(35,800);s.showText("Authentication audit report - IST");s.newLine();for(int i=start;i<Math.min(start+8,rows.size());i++){for(String k:cols){String line=(k+": "+value(k,rows.get(i).get(k))).replaceAll("[^ -~]","?");s.showText(line.substring(0,Math.min(100,line.length())));s.newLine();}s.newLine();}s.endText();}}doc.save(out);}}
 return out.toByteArray();}
}
