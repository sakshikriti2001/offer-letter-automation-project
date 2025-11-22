package com.oit.skillportal.utility;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Component;

@Component
public class CommonUtils {

	
	private static final long ONE_DAY_MILLI_SECONDS = 24 * 60 * 60 * 1000;

	/**
	 * 
	 * @param original
	 * @return
	 */
	
	private CommonUtils() {
		
	}
	
	public static String capitalizeFirstLetter(String original) {
	    if (original == null || original.length() == 0) {
	        return original;
	    }
	    return original.substring(0, 1).toUpperCase() + original.substring(1).toLowerCase();
	}
	
	
	/**
	 * 	
	 * @param userName
	 * @return
	 */

	public static String convertToUpperCase(String userName) {
		return userName.substring(0, 1).toUpperCase() + userName.substring(1).toLowerCase();
       

	}

	  /**
     * 
     * @param inputList
     * @return
     */
	public static String convertArrayToString(List<String> inputList) {
		StringBuilder str = new StringBuilder("");

		for (String eachstring : inputList) {
			str.append(eachstring).append(",");
		}
		String val=str.toString();
		str.replace(val.lastIndexOf(","), 
				val.lastIndexOf(",") + 1, "" );
	
		return str.toString();
	}
	
	/**
	 * 
	 */
	public static String removeLastCommaFromString(StringBuilder inputList) {
		
		if(inputList.length()>0)
		{
		StringBuilder b = new StringBuilder(inputList);
		
            
       b.replace(inputList.lastIndexOf(","), 
    		   inputList.lastIndexOf(",") + 1, "" );
      
        return b.toString();
		}
		
		else
			return "";
	
		
	}
	
	
	
	/**
	 * 
	 * @param input
	 * @return
	 */
	public static List<String> convertStringToArray(String input) {
		String[] strParts = input.split(",");
		return Arrays.asList(strParts);

		
	}
	/**
	 * 
	 * @param startDate
	 * @param endDate
	 * @return
	 */
	public static boolean validateDate(Date startDate, Date endDate) {

		LocalDate startDate1 = startDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();

		LocalDate endDate1 = endDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();

		return endDate1.isAfter(startDate1);
		

	}
	/**
	 * 
	 * @return
	 */
	 public static String getUUID(){
	    	UUID uuid = UUID.randomUUID();
	    	return uuid.toString();
	    }
	 
	 public static Date getNextDate(Date input) throws ParseException
	 {
		
		 long nextDayMilliSeconds = input.getTime() + ONE_DAY_MILLI_SECONDS;
		 Date nextDate = new Date(nextDayMilliSeconds);	
		 SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
		 String nextDateStr = dateFormat.format(nextDate);
		 System.out.println("nextDateStr = "+nextDateStr);
		 return dateFormat.parse(nextDateStr);
	 }
	 
	 public static Date getPreviousDate(Date input) throws ParseException
	 {
		 
		 long nextDayMilliSeconds = input.getTime() - ONE_DAY_MILLI_SECONDS;
		 Date nextDate = new Date(nextDayMilliSeconds);	
		 SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
		 String prevDateStr = dateFormat.format(nextDate);
		 System.out.println("prevDateStr = "+prevDateStr);
		 return dateFormat.parse(prevDateStr);
	 }
	 public static String capitalizeStringRemoveSpace(String input)
	 {
		 return input.replaceAll("\\s", "").toUpperCase();
		 
	 }
	 
	    
}
