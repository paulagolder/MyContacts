package org.lerot.mycontacts;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

// changing or removing a value's qualifier, such as the "home" on a phone number
class QualifierTest
{
	@TempDir
	Path folder;
	mcDataSource ds;

	@BeforeEach
	void setUp() throws Exception
	{
		ds = TestDatabase.create(folder);
		new mcContacts().doExecute("delete from attributeValues where cid = 1 and root = 'phone'");
		new mcContacts().doExecute("insert into attributeValues (cid, root, qualifier, value)"
				+ " values (1, 'phone', 'home', '01543000000')");
	}

	@AfterEach
	void tearDown()
	{
		ds.close();
	}

	@Test
	void aQualifierCanBeRemoved()
	{
		mcAttribute phone = mcContact.getContact("1").getAttribute("phone", "home");
		phone.setValue("01543111111", "now");
		phone.dbupdateAttribute("");
		assertEquals("", qualifier(1));
		assertEquals("+441543111111", TestDatabase.value("select value from attributeValues where cid = 1 and root = 'phone'"));
	}

	@Test
	void aQualifierCanBeChanged()
	{
		mcContact.getContact("1").getAttribute("phone", "home").dbupdateAttribute("work");
		assertEquals("work", qualifier(1));
	}

	private static String qualifier(int cid)
	{
		return TestDatabase.value("select qualifier from attributeValues where cid = ? and root = 'phone'", cid);
	}
}
