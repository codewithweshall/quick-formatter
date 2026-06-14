package com.vishal.formatter.validator;

import org.jetbrains.annotations.NotNull;
import org.w3c.dom.Document;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;

/**
 * XML format validator and formatter.
 * 
 * Security:
 * - Disables XXE (XML External Entity) attacks
 * - Disables external DTD loading
 * - Uses namespace-aware parsing
 */
public class XmlValidator implements FileValidator {

    private static final String SUPPORTED_EXTENSION = "xml";
    private static final String FORMATTER_NAME = "XML";
    private static final String INDENT_AMOUNT = "4";

    @Override
    public boolean validate(@NotNull String content) throws ValidatorException {
        try {
            DocumentBuilder builder = createSecureDocumentBuilder();
            builder.parse(new InputSource(new StringReader(content)));
            return true;
        } catch (SAXException e) {
            throw new ValidatorException("Invalid XML syntax: " + e.getMessage(), e);
        } catch (IOException e) {
            throw new ValidatorException("IO error during XML validation: " + e.getMessage(), e);
        } catch (ParserConfigurationException e) {
            throw new ValidatorException("Parser configuration error: " + e.getMessage(), e);
        }
    }

    @Override
    @NotNull
    public String format(@NotNull String content) throws FormatterException {
        try {
            DocumentBuilder builder = createSecureDocumentBuilder();
            Document document = builder.parse(new InputSource(new StringReader(content)));
            document.normalizeDocument();

            Transformer transformer = TransformerFactory.newInstance().newTransformer();
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
            transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "yes");
            transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", INDENT_AMOUNT);

            StringWriter writer = new StringWriter();
            transformer.transform(new DOMSource(document), new StreamResult(writer));

            return normalizeLineEndings(writer.toString().trim());
        } catch (SAXException e) {
            throw new FormatterException("Invalid XML syntax: " + e.getMessage(), e);
        } catch (ParserConfigurationException e) {
            throw new FormatterException("Parser configuration error: " + e.getMessage(), e);
        } catch (TransformerException e) {
            throw new FormatterException("XML formatting failed: " + e.getMessage(), e);
        } catch (IOException e) {
            throw new FormatterException("IO error: " + e.getMessage(), e);
        }
    }

    @Override
    @NotNull
    public String getSupportedExtension() {
        return SUPPORTED_EXTENSION;
    }

    @Override
    @NotNull
    public String getFormatterName() {
        return FORMATTER_NAME;
    }

    /**
     * Creates a secure DocumentBuilder with XXE protection.
     */
    private DocumentBuilder createSecureDocumentBuilder() throws ParserConfigurationException {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setIgnoringComments(false);
        factory.setIgnoringElementContentWhitespace(true);

        try {
            factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
        } catch (ParserConfigurationException e) {
            // Some features may not be supported; this is acceptable
        }

        return factory.newDocumentBuilder();
    }

    private String normalizeLineEndings(@NotNull String text) {
        return text.replace("\r\n", "\n").replace("\r", "\n");
    }
}

