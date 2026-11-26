package com.neurotalk.backend.resume;

import com.neurotalk.backend.common.DomainException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.IOException;

@Component
public class ResumeTextExtractor {
    public String extract(String fileName, byte[] bytes) {
        String lower = fileName.toLowerCase();
        try {
            String text;
            if (lower.endsWith(".pdf")) {
                try (PDDocument document = Loader.loadPDF(bytes)) {
                    text = new PDFTextStripper().getText(document);
                }
            } else if (lower.endsWith(".docx")) {
                try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(bytes));
                     XWPFWordExtractor extractor = new XWPFWordExtractor(document)) {
                    text = extractor.getText();
                }
            } else {
                throw DomainException.badRequest("RESUME_INVALID", "Only PDF and DOCX resume files are supported.");
            }
            text = text == null ? "" : text.replace('\u0000', ' ').trim();
            if (text.isBlank()) {
                throw DomainException.badRequest("RESUME_TEXT_EMPTY", "No readable text was found. Upload a text-based PDF or DOCX file.");
            }
            return text;
        } catch (IOException exception) {
            throw DomainException.badRequest("RESUME_INVALID", "The resume could not be read. Check that the file is valid and not password-protected.");
        }
    }
}
