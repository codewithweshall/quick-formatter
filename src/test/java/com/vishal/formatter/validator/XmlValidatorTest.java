package com.vishal.formatter.validator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for XmlValidator.
 * Tests XML validation and formatting functionality.
 */
class XmlValidatorTest {

    private XmlValidator validator;

    @BeforeEach
    void setUp() {
        validator = new XmlValidator();
    }

    @Test
    void testValidateValidXml() throws FileValidator.ValidatorException {
        assertTrue(validator.validate("<root/>"));
        assertTrue(validator.validate("<root><child/></root>"));
        assertTrue(validator.validate("<root attr=\"value\"><child>text</child></root>"));
    }

    @Test
    void testValidateInvalidXml() {
        assertThrows(FileValidator.ValidatorException.class, 
            () -> validator.validate("<root>"));
        assertThrows(FileValidator.ValidatorException.class, 
            () -> validator.validate("<root><child></root>"));
        assertThrows(FileValidator.ValidatorException.class, 
            () -> validator.validate("not xml"));
    }

    @Test
    void testFormatValidXml() throws Exception {
        String minified = "<root><child>text</child></root>";
        String formatted = validator.format(minified);
        
        assertNotNull(formatted);
        assertTrue(formatted.contains("root"));
        assertTrue(formatted.contains("child"));
        assertTrue(formatted.contains("text"));
        // Should have proper indentation
        assertTrue(formatted.contains("\n"));
    }

    @Test
    void testFormatSelfClosingTag() throws Exception {
        String xml = "<root/>";
        String formatted = validator.format(xml);
        
        assertNotNull(formatted);
        assertTrue(formatted.contains("root"));
    }

    @Test
    void testFormatWithAttributes() throws Exception {
        String xml = "<root version=\"1.0\"><child id=\"1\">content</child></root>";
        String formatted = validator.format(xml);
        
        assertNotNull(formatted);
        assertTrue(formatted.contains("version"));
        assertTrue(formatted.contains("id"));
    }

    @Test
    void testFormatInvalidXmlThrowsException() {
        String invalid = "<root>";
        assertThrows(FileValidator.FormatterException.class, 
            () -> validator.format(invalid));
    }

    @Test
    void testLineNormalization() throws Exception {
        String xml = "<root><child>text</child></root>";
        String formatted = validator.format(xml);
        
        assertFalse(formatted.contains("\r\n"), "Should not contain Windows line endings");
        assertFalse(formatted.contains("\r"), "Should not contain Mac line endings");
    }

    @Test
    void testSupportedExtension() {
        assertEquals("xml", validator.getSupportedExtension());
    }

    @Test
    void testFormatterName() {
        assertEquals("XML", validator.getFormatterName());
    }

    @Test
    void testFormatNestedElements() throws Exception {
        String xml = "<root><level1><level2><level3>data</level3></level2></level1></root>";
        String formatted = validator.format(xml);
        
        assertNotNull(formatted);
        assertTrue(formatted.contains("level1"));
        assertTrue(formatted.contains("level2"));
        assertTrue(formatted.contains("level3"));
        assertTrue(formatted.contains("data"));
    }

    @Test
    void testFormatXmlWithNamespace() throws Exception {
        String xml = "<root xmlns=\"http://example.com\"><child>text</child></root>";
        String formatted = validator.format(xml);
        
        assertNotNull(formatted);
        assertTrue(formatted.contains("root"));
    }
}

