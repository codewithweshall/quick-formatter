package com.vishal.formatter.validator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for JsonValidator.
 * Tests JSON validation and formatting functionality.
 */
class JsonValidatorTest {

    private JsonValidator validator;

    @BeforeEach
    void setUp() {
        validator = new JsonValidator();
    }

    @Test
    void testValidateValidJson() throws FileValidator.ValidatorException {
        assertTrue(validator.validate("{}"));
        assertTrue(validator.validate("[]"));
        assertTrue(validator.validate("{\"key\": \"value\"}"));
        assertTrue(validator.validate("[1, 2, 3]"));
        assertTrue(validator.validate("{\"nested\": {\"key\": \"value\"}}"));
    }

    @Test
    void testValidateInvalidJson() {
        assertThrows(FileValidator.ValidatorException.class, 
            () -> validator.validate("{invalid}"));
        assertThrows(FileValidator.ValidatorException.class, 
            () -> validator.validate("[1, 2,]"));
        assertThrows(FileValidator.ValidatorException.class, 
            () -> validator.validate("{key: value}"));
    }

    @Test
    void testFormatValidJson() throws Exception {
        String minified = "{\"name\":\"John\",\"age\":30}";
        String formatted = validator.format(minified);
        
        assertNotNull(formatted);
        assertTrue(formatted.contains("\"name\""));
        assertTrue(formatted.contains("\"John\""));
        // Should have newlines for proper formatting
        assertTrue(formatted.contains("\n"));
    }

    @Test
    void testFormatArray() throws Exception {
        String minified = "[1,2,3]";
        String formatted = validator.format(minified);
        
        assertNotNull(formatted);
        assertTrue(formatted.contains("1"));
        assertTrue(formatted.contains("2"));
        assertTrue(formatted.contains("3"));
    }

    @Test
    void testFormatInvalidJsonThrowsException() {
        String invalid = "{invalid}";
        assertThrows(FileValidator.FormatterException.class, 
            () -> validator.format(invalid));
    }

    @Test
    void testLineNormalization() throws Exception {
        // Test CRLF normalization
        String json = "{\"key\": \"value\"}";
        String formatted = validator.format(json);
        
        assertFalse(formatted.contains("\r\n"), "Should not contain Windows line endings");
        assertFalse(formatted.contains("\r"), "Should not contain Mac line endings");
    }

    @Test
    void testSupportedExtension() {
        assertEquals("json", validator.getSupportedExtension());
    }

    @Test
    void testFormatterName() {
        assertEquals("JSON", validator.getFormatterName());
    }

    @Test
    void testFormatEmptyObject() throws Exception {
        String formatted = validator.format("{}");
        assertNotNull(formatted);
        assertTrue(formatted.isEmpty() || formatted.equals("{}"));
    }

    @Test
    void testFormatComplexObject() throws Exception {
        String complex = "{\"users\":[{\"id\":1,\"name\":\"Alice\"},{\"id\":2,\"name\":\"Bob\"}]}";
        String formatted = validator.format(complex);
        
        assertNotNull(formatted);
        assertTrue(formatted.contains("Alice"));
        assertTrue(formatted.contains("Bob"));
        assertTrue(formatted.contains("\n"));
    }
}

