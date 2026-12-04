package org.lerot.mycontacts;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

// birthdays and anniversaries: stored with the month as 1-12, shown in words
class DatesTest
{
	@TempDir
	Path folder;
	mcDataSource ds;

	@BeforeEach
	void setUp() throws Exception
	{
		ds = TestDatabase.create(folder);
	}

	@AfterEach
	void tearDown()
	{
		ds.close();
	}

	@Test
	void aMonthCanBeTypedAsANumberOrAName()
	{
		assertEquals(3, mcDateDataType.month("3"));
		assertEquals(3, mcDateDataType.month("03"));
		assertEquals(3, mcDateDataType.month("March"));
		assertEquals(3, mcDateDataType.month("mar"));
		assertEquals(9, mcDateDataType.month("Sept."));
		assertNull(mcDateDataType.month("13"));
		assertNull(mcDateDataType.month("ju")); // June or July?
		assertNull(mcDateDataType.month("Smarch"));
	}

	@Test
	void everyOldFormIsStoredTheSameWay()
	{
		String want = "{year:1946, month:1, day:7, }";
		assertEquals(want, mcDateDataType.normalise(" { year:'1946' , month:'01' , day:'07' ,  }"));
		assertEquals(want, mcDateDataType.normalise("{year:1946, month:1, day:7, }"));
		assertEquals(want, mcDateDataType.normalise(" { day:'7' , month:'1' , year:'1946' ,  }"));
		assertEquals(want, mcDateDataType.normalise("{year:1946, month:January, day:07, }"));
		assertEquals(want, mcDateDataType.normalise("1946-01-07"));
		// fields left by an old editing bug are dropped
		assertEquals("{year:1970, month:2, day:13, }",
				mcDateDataType.normalise("{year:1970, month:02, day:13, sn:Blin, }"));
		// year and day the wrong way round
		assertEquals("{year:1988, month:3, day:19, }", mcDateDataType.normalise("{year:19, month:3, day:1988, }"));
		assertEquals("{year:, month:9, day:25, }", mcDateDataType.normalise("{year:, month:09, day:25, }"));
		// not a date: left alone
		assertEquals("{year:1990, month:Smarch, day:1, }",
				mcDateDataType.normalise("{year:1990, month:Smarch, day:1, }"));
	}

	@Test
	void datesAreShownInWords()
	{
		assertEquals("7 January 1946", mcDateDataType.inWords("{year:1946, month:01, day:07, }"));
		assertEquals("25 September", mcDateDataType.inWords("{year:, month:09, day:25, }"));
		assertEquals("March 1950", mcDateDataType.inWords("{year:1950, month:3, day:, }"));
		assertEquals("1950", mcDateDataType.inWords("{year:1950, month:, day:, }"));
	}

	@Test
	void savingADateStoresItTidily() throws Exception
	{
		mcContact alice = mcContact.getContact("1");
		mcAttribute att = alice.getAttribute("birthday", "");
		att.setValue(java.util.Map.of("year", "1950", "month", "Mar", "day", "02"), "now");
		att.dbupdateAttribute();
		assertEquals("{year:1950, month:3, day:2, }", birthday(1));
		assertEquals("2 March 1950", mcContact.getContact("1").getAttribute("birthday", "").getFormattedValue());
	}

	@Test
	void oldDatesAreTidiedWhenTheDatabaseOpens() throws Exception
	{
		new mcContacts().doExecute("update attributeValues set value = '{year:19, month:03, day:1988, sn:Smith, }'"
				+ " where cid = 1 and root = 'birthday'");
		mcAttributeTypes.loadAttributeTypes();
		assertEquals("{year:1988, month:3, day:19, }", birthday(1));
	}

	private static String birthday(int cid)
	{
		return TestDatabase.value("select value from attributeValues where cid = ? and root = 'birthday'", cid);
	}
}
