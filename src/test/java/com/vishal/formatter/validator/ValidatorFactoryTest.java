package com.vishal.formatter.validator;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for ValidatorFactory.
 * Validates factory behavior and validator registration.
 */
class ValidatorFactoryTest {

    @Test
    void testGetValidatorForJson() {
        FileValidator validator = ValidatorFactory.getValidator("json");
        assertNotNull(validator, "Should return a validator for json extension");
        assertTrue(validator instanceof JsonValidator);
        assertEquals("JSON", validator.getFormatterName());
    }

    @Test
    void testGetValidatorForXml() {
        FileValidator validator = ValidatorFactory.getValidator("xml");
        assertNotNull(validator, "Should return a validator for xml extension");
        assertTrue(validator instanceof XmlValidator);
        assertEquals("XML", validator.getFormatterName());
    }

    @Test
    void testGetValidatorForYaml() {
        FileValidator validator = ValidatorFactory.getValidator("yaml");
        assertNotNull(validator, "Should return a validator for yaml extension");
        assertTrue(validator instanceof YamlValidator);
        assertEquals("YAML", validator.getFormatterName());
    }

    @Test
    void testGetValidatorForYml() {
        FileValidator validator = ValidatorFactory.getValidator("yml");
        assertNotNull(validator, "Should return a validator for yml extension");
        assertTrue(validator instanceof YamlValidator);
    }

    @Test
    void testGetValidatorForUnsupportedExtension() {
        FileValidator validator = ValidatorFactory.getValidator("toml");
        assertNull(validator, "Should return null for unsupported extension");
    }

    @Test
    void testIsSupportedExtensionJson() {
        assertTrue(ValidatorFactory.isSupportedExtension("json"));
        assertTrue(ValidatorFactory.isSupportedExtension("JSON"));
        assertTrue(ValidatorFactory.isSupportedExtension(".json"));
    }

    @Test
    void testIsSupportedExtensionXml() {
        assertTrue(ValidatorFactory.isSupportedExtension("xml"));
        assertTrue(ValidatorFactory.isSupportedExtension("XML"));
    }

    @Test
    void testIsSupportedExtensionYaml() {
        assertTrue(ValidatorFactory.isSupportedExtension("yaml"));
        assertTrue(ValidatorFactory.isSupportedExtension("yml"));
        assertTrue(ValidatorFactory.isSupportedExtension("YAML"));
    }

    @Test
    void testIsSupportedExtensionUnsupported() {
        assertFalse(ValidatorFactory.isSupportedExtension("toml"));
        assertFalse(ValidatorFactory.isSupportedExtension("csv"));
        assertFalse(ValidatorFactory.isSupportedExtension(""));
    }

    @Test
    void testExtensionNormalization() {
        // Test case-insensitivity
        FileValidator validator1 = ValidatorFactory.getValidator("JSON");
        FileValidator validator2 = ValidatorFactory.getValidator("json");
        assertNotNull(validator1);
        assertNotNull(validator2);
        assertEquals(validator1.getClass(), validator2.getClass());

        // Test dot removal
        FileValidator validator3 = ValidatorFactory.getValidator(".json");
        assertNotNull(validator3);
        assertEquals(validator1.getClass(), validator3.getClass());

        // Test whitespace trimming
        FileValidator validator4 = ValidatorFactory.getValidator("  json  ");
        assertNotNull(validator4);
    }
}

