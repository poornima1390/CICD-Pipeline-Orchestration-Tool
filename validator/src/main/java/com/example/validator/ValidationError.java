package com.example.validator;

/**
 * Represents a single validation error found during pipeline configuration validation.
 * This class captures detailed information about validation failures including the file location
 * and a descriptive error message. The formatted output is designed to be easily parsable
 * by IDEs and development tools for quick navigation to the problematic code.
 * 
 * Each validation error contains:
 * - The file path where the error occurred
 * - The line number in the file
 * - The column position on that line
 * - A human-readable error message explaining the issue
 * 
 * The format method produces output compatible with common IDE error format standards,
 * allowing developers to click on errors and jump directly to the problematic configuration.
 */
public class ValidationError {
    private String filePath;
    private int line;
    private int column;
    private String message;
    
    /**
     * Creates a new validation error with complete location and description information.
     * This constructor initializes all the details needed to precisely identify where
     * and why a validation rule was violated in the pipeline configuration file.
     * 
     * @param filePath the path to the configuration file where the error was found
     * @param line the line number within the file where the error occurs
     * @param column the column position on the line where the error begins
     * @param message a clear description of what validation rule was violated
     */
    public ValidationError(String filePath, int line, int column, String message) {
        this.filePath = filePath;
        this.line = line;
        this.column = column;
        this.message = message;
    }
    /**
     * Constructor without line/column (defaults to 1,1)
     * @param filePath
     * @param message
     */

    public ValidationError(String filePath, String message) {
        this(filePath, 1, 1, message);
    }
    
    /**
     * Formats the validation error into a standardized string representation.
     * The output follows the pattern "file:line:column: message" which is widely
     * recognized by development tools and IDEs. This format enables quick navigation
     * to the exact location of configuration errors when displayed in terminal output
     * or integrated development environments.
     * 
     * Example output: ".pipelines/config.yaml:5:12: missing required 'stages' section"
     * 
     * @return a formatted error string that includes file location and error description
     */
    public String format() {
        return String.format("%s:%d:%d: %s", filePath, line, column, message);
    }
}