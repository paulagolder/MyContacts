package org.lerot.mycontacts;

import com.itextpdf.text.pdf.PdfReader;
import com.itextpdf.text.pdf.parser.PdfTextExtractor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

// Printing address labels to PDF (iText)
class PdfLabelsTest
{
	@TempDir
	Path folder;

	@Test
	void printsAnAddressLabel() throws Exception
	{
		MyContacts.settingsdir = TestDatabase.settingsFolder() + File.separator;
		MyContacts.labeltemplates = mcPDF.readTemplates();
		File out = folder.resolve("labels.pdf").toFile();

		mcPDF pdf = new mcPDF(out, "test labels");
		pdf.setLayout("3by7c");
		pdf.makeLabelPage("Alice Smith\n1 High Street\nTesttown TT1 1AA", 1);

		PdfReader reader = new PdfReader(out.getPath());
		try
		{
			assertTrue(reader.getNumberOfPages() >= 1);
			String text = PdfTextExtractor.getTextFromPage(reader, reader.getNumberOfPages());
			assertTrue(text.contains("1 High Street"), text);
			assertTrue(text.contains("3by7c"), "the template's name in the margin: " + text);
		} finally
		{
			reader.close();
		}
	}

	// Avery L7160 in mm: the fifth label is the middle of row two, so the
	// address starts one pitch across and down from the first label, plus
	// the padding (left 6, top 5 mm)
	@Test
	void anAveryL7160LabelLandsWhereTheSheetHasIt() throws Exception
	{
		MyContacts.settingsdir = TestDatabase.settingsFolder() + File.separator;
		MyContacts.labeltemplates = mcPDF.readTemplates();
		File out = folder.resolve("l7160.pdf").toFile();
		mcPDF pdf = new mcPDF(out, "test labels");
		pdf.setLayout("Avery L7160");
		pdf.makeLabelPage("Alice Smith\n1 High Street\nTesttown TT1 1AA", 5);

		PdfReader reader = new PdfReader(out.getPath());
		try
		{
			float[] first = new float[] { -1, -1 };
			new com.itextpdf.text.pdf.parser.PdfReaderContentParser(reader).processContent(1,
					new com.itextpdf.text.pdf.parser.RenderListener()
					{
						public void renderText(com.itextpdf.text.pdf.parser.TextRenderInfo info)
						{
							if (first[0] >= 0 || info.getText().isBlank()) return;
							com.itextpdf.text.pdf.parser.Vector start = info.getAscentLine().getStartPoint();
							first[0] = start.get(0);
							first[1] = start.get(1);
						}
						public void beginTextBlock() {}
						public void endTextBlock() {}
						public void renderImage(com.itextpdf.text.pdf.parser.ImageRenderInfo info) {}
					});
			float mm = 72f / 25.4f;
			float pageHeight = reader.getPageSize(1).getHeight();
			assertEquals(7.21 + 66.04 + 6, first[0] / mm, 0.5, "from the left edge, mm");
			assertEquals(15.15 + 38.1 + 5, (pageHeight - first[1]) / mm, 1.5, "from the top edge, mm");
		} finally
		{
			reader.close();
		}
	}
}
