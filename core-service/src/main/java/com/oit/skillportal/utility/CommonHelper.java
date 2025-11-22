package com.oit.skillportal.utility;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import java.util.*;


import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;


@Slf4j
@Component
public class CommonHelper {

	 public static String TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

	 
	    static String SHEET = "Employees_";

	    public static ByteArrayInputStream exportInExcel(List<Map<String,String>> mapList,String[] colList) {
	        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream();) {
	        
	        	
	        	// DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy/MM/dd");  
	        	//   LocalDate now = LocalDate.now();  
	        	//   String SHEET_NAME = "Employees_"+now;
                	Sheet sheet = workbook.createSheet(SHEET);


	            Font headerFont = workbook.createFont();
	            headerFont.setBold(true);
	            headerFont.setColor(IndexedColors.BLUE.getIndex());
	            CellStyle headerCellStyle = workbook.createCellStyle();
	            headerCellStyle.setFont(headerFont);


	            Row headerRow = sheet.createRow(0);
	            for (int col = 0; col < colList.length; col++) {
	                Cell cell = headerRow.createCell(col);
	                cell.setCellValue(camelToHeading(colList[col]));
	                cell.setCellStyle(headerCellStyle);
	            }
	            int rowIdx = 1;
	            for(int k = 0; k < mapList.size(); k++){
	                Row row =sheet.createRow(rowIdx++);
	                for (Map.Entry<String , String> entry : mapList.get(k).entrySet()){
	                    Object key = entry.getKey();
	                    Object value = entry.getValue();
	                    for (int col = 0; col < colList.length; col++) {
	                        if(key.toString().equalsIgnoreCase(colList[col].toString())) {
	                            row.createCell(col).setCellValue(value.toString());
	                        }
	                    }
	                }
	            }
	            workbook.write(out);
	            return new ByteArrayInputStream(out.toByteArray());
	        } catch (IOException e) {
	            throw new RuntimeException("fail to import data to Excel file: " + e.getMessage());
	        }
	    }
	    
	    public static String modify(String colName)
	    {
	    	//String col = colName.replaceAll("\\s","").toLowerCase();
	    	//System.out.println("col is "+col);
	    	return null;
	    }
	    public static   String camelToHeading(String str)
	    {
	        // Regular Expression
	        String regex = "([a-z])([A-Z]+)";
	 
	        // Replacement string
	        String replacement = "$1_$2";
	 
	        // Replace the given regex
	        // with replacement string
	        // and convert it to lower case.
	        str = str
	                  .replaceAll(
	                      regex, replacement).toUpperCase();
	 
	        
	        // return string
	        return str.replaceAll("_", " ");
	    }

	public static <T> String objectToJson(T source, Class<T> targetClass) {
		try {
			if(source != null) {
				GsonBuilder b = new GsonBuilder();
				b.registerTypeAdapterFactory(HibernateProxyTypeAdapter.FACTORY);
				Gson gson = b.create();
				return gson.toJson(source);
				//return new Gson().toJson(source);
			}
		}catch (Exception ex) {
			log.error("Object To Jason : auditTrail : error", ex.fillInStackTrace());
		}
		return "";
	}
	
}
