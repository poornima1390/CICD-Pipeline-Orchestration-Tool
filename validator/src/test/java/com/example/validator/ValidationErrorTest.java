package com.example.validator;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ValidationErrorTest {

    @Test
    void shouldFormatErrorCorrectly() {
        // Given
        ValidationError error = new ValidationError("test.yaml", 5, 10, "Test error message");
        
        // When
        String formatted = error.format();
        
        // Then
        assertEquals("test.yaml:5:10: Test error message", formatted);
    }

    @Test
    void shouldHandleDifferentFilePaths() {
        // Given
        ValidationError error = new ValidationError(".pipelines/config.yaml", 1, 1, "Missing pipeline");
        
        // When
        String formatted = error.format();
        
        // Then
        assertEquals(".pipelines/config.yaml:1:1: Missing pipeline", formatted);
    }

    @Test
    void shouldHandleLargeLineNumbers() {
        // Given
        ValidationError error = new ValidationError("file.yaml", 999, 50, "Line too long");
        
        // When
        String formatted = error.format();
        
        // Then
        assertEquals("file.yaml:999:50: Line too long", formatted);
    }
}