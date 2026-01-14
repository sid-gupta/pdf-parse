package org.example;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.regex.Pattern;

public class PdfExtractor {
	public static final int linesToSkip = 19;
	public static Pattern rollnumberPattern = java.util.regex.Pattern.compile("^\\d{6}$");
	public static Pattern recordParsingPattern = java.util.regex.Pattern.compile(
		"(?<rollNumber>\\d+)|(?<name>[\\w ]+)|(?<baap>[\\w ]+)|(?<category>[\\w ,]+)|(?<dob>[\\d/]+)|(?<todo>[\\w\\d ]+)|(?<catcode>[\\d]+)|");
	public static Pattern absent = Pattern.compile("absent", Pattern.CASE_INSENSITIVE);


	public static void main(String[] args) {
		String pdfPath = "a.pdf";

		try {
			String text = extractTextFromPdf(pdfPath);
			System.out.println("Extracted Text:");
			System.out.println(text);
		} catch (IOException e) {
			System.err.println("Error extracting PDF: " + e.getMessage());
		}
	}

	public static String extractTextFromPdf(String pdfPath) throws IOException {
		try (PDDocument document = PDDocument.load(new File(pdfPath))) {
			int totalPages = document.getNumberOfPages();
			var file = new File("out.txt");
			try (FileOutputStream fos = new FileOutputStream(file)) {
				for (int i = 1; i <= totalPages; i++) {
					extractTextFromPages(document, i, fos);
				}
			}
			return null;
		}
	}

	public static String extractTextFromPages(PDDocument document, int page, FileOutputStream fos) throws IOException {
		PDFTextStripper stripper = new PDFTextStripper();
		stripper.setStartPage(page);
		stripper.setEndPage(page);
		String text = stripper.getText(document);
		String[] lines = text.split("\\r?\\n");
		int limit = lines.length - 3;
		for (int i = linesToSkip; i < limit; ) {
			StringBuilder sb = new StringBuilder();
			do {
				sb.append(lines[i++].trim() + "|");
			} while (i < limit && !rollnumberPattern.matcher(lines[i].trim()).matches());
			String record = sb.toString();
			var recordComponents = record.split("\\|");
			var rollNum = recordComponents[0];
			var name = recordComponents[1];
			var baap = recordComponents[2];
			var cat = recordComponents[3];
			var dob = recordComponents[4];

			var todo = recordComponents[5];

			var general = "";
			var csat = "";
			var gender = "";
			var what = "";
			String catcode = recordComponents[6];


			if (!todo.toLowerCase().contains("absent")) {
				what = todo;
				var split = catcode.split("\\s+");
				gender = split[0];
				general = split[1];
				csat = split[2];
//				todo = todo + catcode;
				catcode = recordComponents[7];
			} else {
				var split = todo.split("\\s+");
				what = split[0];

				var absentCount = absent.matcher(todo).results().count();
				if (absentCount == 1) {
					gender = split[1].substring(6);
					csat = "ABSENT";
					general = split[2];
				} else if (absentCount == 2) {
					gender = split[1].substring(6);
					csat = "ABSENT";
					general = "ABSENT";
				}
			}
			var s = String.format("%s,%s,%s,%s,%s,%s,%s\n", rollNum, name, baap, cat, dob, gender, what, catcode, general, csat);
			fos.write(s.getBytes());
			System.out.println(sb);
		}
		return null;
	}
}