package org.lerot.mycontacts;

import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;

public class mcDateDataType extends mcKeyValueDataType
{

	static String[] Datefields = { "year", "month", "day" };
	
	public mcDateDataType()
	{
		super("date", "date");
	}

	private static List<SimpleDateFormat>

	dateFormats = new ArrayList<SimpleDateFormat>()
	{

		private static final long serialVersionUID = 1L;

		{
			add(new SimpleDateFormat("yyyy-MM-dd"));
			add(new SimpleDateFormat("M/dd/yyyy"));
			add(new SimpleDateFormat("dd.M.yyyy"));
			add(new SimpleDateFormat("dd.MMM.yyyy"));
			add(new SimpleDateFormat("dd-MMM-yyyy"));
		}
	};

	
	public static Date convertToDate(String input)
	{
		Date date = null;
		if (null == input) { return null; }
		for (SimpleDateFormat format : dateFormats)
		{
			try
			{
				format.setLenient(false);
				date = format.parse(input);
			} catch (ParseException e)
			{
				// Shhh.. try other formats
			}
			if (date != null)
			{
				break;
			}
		}
		return date;
	}

	public Date getDate(String value)
	{
		return getDate(value, "yyyy-mm-dd");
	}
	
	public Date getDate(String value, String fmt)
	{
		String fdate;
		if (!isArray(value))
		{
			fdate = value;
		} else
		{
			Map<String, String> darry = getKeyValueMap(value);
			String year = darry.get("year");
			String month = darry.get("month");
			String day = darry.get("day");
			fdate = year + "-" + month + "-" + day;
		}
		SimpleDateFormat df = new SimpleDateFormat(fmt);
		try
		{
			Date adate = df.parse(fdate);
			return adate;
		} catch (ParseException e)
		{
			return null;
		}
	}

	public String getFormattedDate(String value, String sep)
	{
		if (sep == null) sep = "-";
		if (isArray(value))
		{
			Map<String, String> darry = getKeyValueMap(value);
			if (darry == null)
			{
				System.out.println(" date array empty " + value);
				return null;
			}
			String year = darry.get("year");
			String month = darry.get("month");
			if (month == null || month.length() == 0)
				month = "00";
			else if (month.length() == 1) month = "0" + month;
			String day = darry.get("day");
			
			if (day == null || day.length() == 0)
				day = "00";
			else if (day.length() == 1) day = "0" + day;
			String fdate = year + sep + month + sep + day;
			return fdate;
		} else
		{
			Vector<String> datearry = mcUtilities.datetoVector(value);
			if (datearry.size() == 3)
			{
				String year = datearry.get(0);

				String month = datearry.get(1);
				if (month.length() == 0)
					month = "00";
				else if (month.length() == 1) month = "0" + month;
				String day = datearry.get(2);
				if (day.length() == 0)
					day = "00";
				else if (day.length() == 1) day = "0" + day;
				String fdate = year + sep + month + sep + day;
				return fdate;
			}
			return null;
		}
	}

	

	static boolean isValidDate(String dt)
	{
		Date date = convertToDate(dt);
		if (date == null)
			return false;
		else
			return true;
	}

	@Override
	public String toVcardValue(String value)
	{
		DateFormat df = new SimpleDateFormat("yyyyMMdd");
		Date adate;
		try
		{
			adate = df.parse(value);
		} catch (ParseException e)
		{
			return "date error";
		}
		return df.format(adate);
	}

	public static String getNow(String fmt)
	{
		DateFormat dateFormat = new SimpleDateFormat(fmt);
		Date date = new Date();
		return dateFormat.format(date);

	}

	public static String getNow()
	{
		return getNow("yyyy-MM-dd");
	}

	@Override
	public boolean valueContained(String testvalue, String attvalue)
	{
		Date adate = getDate(attvalue);
		Date testdate = getDate(testvalue);
		if (testdate != null && testdate.compareTo(adate) == 0) return true;
		return false;
	}

	@Override
	protected String toXMLnonArray(String svalue)
	{
		String outxml = "";
		Date adate = convertToDate(svalue);
		GregorianCalendar calendar = new GregorianCalendar();
		// Calendar calendar = Calendar.getInstance();
		calendar.setTime(adate);
		int iyear = calendar.get(Calendar.YEAR);
		int imonth = calendar.get(Calendar.MONTH) + 1;
		int iday = calendar.get(Calendar.DAY_OF_MONTH);

		outxml += "  <field key='year' value='" + iyear + "' />\n";
		outxml += "  <field key='month' value='" + imonth + "' />\n";
		outxml += "  <field key='day' value='" + iday + "' />\n";
		return outxml;
	}

	// shown on the pages ("7 January 1946"); asked for with a separator, the
	// sortable yyyy-mm-dd form
	@Override
	public String getFormattedValue(String value,String fmt)
	{
		if (fmt == null) return inWords(value);
		return getFormattedDate(value,"-");
	}

	private static final String[] MONTHS = { "January", "February", "March", "April", "May", "June", "July",
			"August", "September", "October", "November", "December" };

	// the month 1-12 from "3", "03", "March", "mar" or "Sept"; null if it is none
	public static Integer month(String text)
	{
		if (text == null) return null;
		String t = text.trim().toLowerCase(Locale.ROOT).replaceAll("\\.$", "");
		if (t.matches("\\d{1,2}"))
		{
			int m = Integer.parseInt(t);
			return m >= 1 && m <= 12 ? m : null;
		}
		if (t.length() < 3) return null;
		for (int i = 0; i < 12; i++)
			if (MONTHS[i].toLowerCase(Locale.ROOT).startsWith(t)) return i + 1;
		return null;
	}

	public static String monthName(String text)
	{
		Integer m = month(text);
		return m == null ? text : MONTHS[m - 1];
	}

	// a stored date's year, month and day, as digits without leading zeros
	// ("" where not known). A year and day stored the wrong way round
	// (year 14, day 2007) are swapped. Null if it cannot be read as a date
	public static Map<String, String> fields(String value)
	{
		if (value == null || value.isBlank()) return null;
		Map<String, String> in = new HashMap<String, String>();
		if (isArray(value))
		{
			Map<String, String> parsed = parseArray(value);
			if (parsed == null) return null;
			for (Map.Entry<String, String> e : parsed.entrySet())
				in.put(e.getKey().trim().toLowerCase(Locale.ROOT),
						e.getValue() == null ? "" : e.getValue().replaceAll("['\"]", "").trim());
		} else
		{
			Vector<String> parts = mcUtilities.datetoVector(value);
			if (parts == null || parts.size() != 3) return null;
			in.put("year", parts.get(0).trim());
			in.put("month", parts.get(1).trim());
			in.put("day", parts.get(2).trim());
		}
		String year = number(in.get("year")), day = number(in.get("day"));
		String month = in.getOrDefault("month", "").trim();
		Integer m = month(month);
		if (!month.isEmpty() && m == null) return null;
		if (year == null || day == null) return null;
		if (day.length() == 4 && year.length() <= 2)
		{
			String swap = year;
			year = day;
			day = swap;
		}
		Map<String, String> out = new LinkedHashMap<String, String>();
		out.put("year", year);
		out.put("month", m == null ? "" : String.valueOf(m));
		out.put("day", day);
		return out;
	}

	// digits without leading zeros, "" if empty, null if not a number
	private static String number(String text)
	{
		if (text == null || text.isBlank()) return "";
		String t = text.trim();
		if (!t.matches("\\d+")) return null;
		t = t.replaceFirst("^0+(?=\\d)", "");
		return t.equals("0") ? "" : t;
	}

	// the date as stored: "{year:1946, month:1, day:7, }"; a value that is not
	// a readable date is left as it is
	public static String normalise(String value)
	{
		Map<String, String> f = fields(value);
		return f == null ? value : mcTextListDataType.makestring(f);
	}

	// "7 January 1946", "25 September" (year unknown), "March 1950" or "1946"
	public static String inWords(String value)
	{
		Map<String, String> f = fields(value);
		if (f == null) return value;
		StringBuilder out = new StringBuilder();
		if (!f.get("month").isEmpty())
		{
			if (!f.get("day").isEmpty()) out.append(f.get("day")).append(' ');
			out.append(MONTHS[Integer.parseInt(f.get("month")) - 1]);
		}
		if (!f.get("year").isEmpty()) out.append(out.length() > 0 ? " " : "").append(f.get("year"));
		return out.toString();
	}

	@Override
	public String getFormattedValue(String value)
	{
		return getFormattedDate(value,":");
	}
	
	@Override
	public int compareTo(String aarray, String barray)
	{
		Map<String, String> avaluemap = parseArray(aarray);
		Map<String, String> bvaluemap = parseArray(barray);
		// an empty value ("" or "{ }") has no fields
		if (avaluemap == null) avaluemap = Map.of();
		if (bvaluemap == null) return 0;
		for (Map.Entry<String, String> bfield : bvaluemap.entrySet())
		{
			String bkey = bfield.getKey();
			String bvalue = bfield.getValue();
			if (!bvalue.isEmpty())
			{
				String avalue = avaluemap.get(bkey);
				//System.out.println( " array date compare "+bkey+ " cf " + bvalue+ " with "+avalue);
				if(avalue==null || avalue.isEmpty() ) return 1;
				if(isNumeric(bvalue) && isNumeric(avalue))
				{
				if(Integer.parseInt(avalue)!=Integer.parseInt(bvalue)) return 1;
				}
			}
		}
		return 0;
	}

	
	@Override
	public String makeArray(String value)
	{
		return makeArray(Datefields, "year", value,"-");
	}

	public static String makeArrayStringfromVcard(String invalue)
	{
		    String sep ="-";
			String[] split = invalue.split(sep);
			String out = "{ ";
			int k = 0;
			int j = 0;
			String onlytoken = "";
			//paul fix insert quaotes round data?
			for (String atoken : split)
			{
				if (atoken != null && !atoken.trim().isEmpty() && mcUtilities.IsInteger(atoken))
				{
					if (!onlytoken.isEmpty()) out = out + ", ";
					out = out + Datefields[k] + ": \"" + atoken.trim() + "\"";
					onlytoken = atoken;
					j++;
				}
				k++;
				if (k >= Datefields.length) break;
			}
			out = out + "}";
		//	if (j == 1) return onlytoken;
			return out;
		
	}
	
}
