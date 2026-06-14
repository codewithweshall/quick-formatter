package com.vishal.formatter.validator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for YamlValidator.
 * Tests YAML validation and formatting functionality.
 */
class YamlValidatorTest {

    private YamlValidator validator;

    @BeforeEach
    void setUp() {
        validator = new YamlValidator();
    }

    @Test
    void testValidateValidYaml() throws FileValidator.ValidatorException {
        assertTrue(validator.validate("key: value"));
        assertTrue(validator.validate("list:\n  - item1\n  - item2"));
        assertTrue(validator.validate("nested:\n  key: value"));
        assertTrue(validator.validate("database:\n  host: localhost\n  port: 5432"));
    }

    @Test
    void testValidateInvalidYaml() {
        // YAML is very permissive, but these should fail
        assertThrows(FileValidator.ValidatorException.class,
            () -> validator.validate("{\ninvalid yaml syntax"));
    }

    @Test
    void testFormatValidYaml() throws Exception {
        String minified = "key: value\nlist: [1, 2, 3]";
        String formatted = validator.format(minified);
        
        assertNotNull(formatted);
        assertTrue(formatted.contains("key"));
        assertTrue(formatted.contains("value"));
    }

    @Test
    void testFormatSimpleKeyValue() throws Exception {
        String yaml = "name: John";
        String formatted = validator.format(yaml);
        
        assertNotNull(formatted);
        assertTrue(formatted.contains("name"));
        assertTrue(formatted.contains("John"));
    }

    @Test
    void testFormatNestedStructure() throws Exception {
        String yaml = "person:\n  name: John\n  age: 30";
        String formatted = validator.format(yaml);
        
        assertNotNull(formatted);
        assertTrue(formatted.contains("person"));
        assertTrue(formatted.contains("name"));
        assertTrue(formatted.contains("age"));
    }

    @Test
    void testFormatList() throws Exception {
        String yaml = "items:\n  - apple\n  - banana\n  - orange";
        String formatted = validator.format(yaml);
        
        assertNotNull(formatted);
        assertTrue(formatted.contains("items"));
    }

    @Test
    void testFormatComplexStructure() throws Exception {
        String yaml = "database:\n  host: localhost\n  port: 5432\n  credentials:\n    user: admin\n    pass: secret";
        String formatted = validator.format(yaml);
        
        assertNotNull(formatted);
        assertTrue(formatted.contains("database"));
        assertTrue(formatted.contains("credentials"));
    }

    @Test
    void testLineNormalization() throws Exception {
        String yaml = "key: value";
        String formatted = validator.format(yaml);
        
        assertFalse(formatted.contains("\r\n"), "Should not contain Windows line endings");
        assertFalse(formatted.contains("\r"), "Should not contain Mac line endings");
    }

    @Test
    void testSupportedExtension() {
        assertEquals("yaml", validator.getSupportedExtension());
    }

    @Test
    void testFormatterName() {
        assertEquals("YAML", validator.getFormatterName());
    }

    @Test
    void testSupportsYmlExtension() {
        assertTrue(validator.supports("yml"));
        assertTrue(validator.supports("yaml"));
        assertTrue(validator.supports("YML"));
        assertTrue(validator.supports("YAML"));
    }

    @Test
    void testDoesNotSupportOtherExtensions() {
        assertFalse(validator.supports("json"));
        assertFalse(validator.supports("xml"));
    }

    @Test
    void testFormatEmptyYaml() throws Exception {
        String formatted = validator.format("");
        assertNotNull(formatted);
        assertTrue(formatted.isEmpty() || formatted.trim().isEmpty());
    }

    @Test
    void testFormatMultilineString() throws Exception {
        String yaml = "description: |\n  This is a\n  multiline string";
        String formatted = validator.format(yaml);
        
        assertNotNull(formatted);
        assertTrue(formatted.contains("description"));
    }
}

