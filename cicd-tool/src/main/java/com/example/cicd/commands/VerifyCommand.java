package com.example.cicd.commands;

import picocli.CommandLine.Command;
import picocli.CommandLine.Parameters;
import com.example.validator.PipelineValidator;
import java.io.File;
import java.util.concurrent.Callable;

/**
 * A command-line command for validating CI/CD pipeline configuration files.
 * This command checks the syntax and structure of pipeline configuration files
 * against the required schema and validation rules.
 * 
 * Supports both file and directory validation as per requirements.
 * 
 * @see PipelineValidator
 * @see picocli.CommandLine
 */
@Command(
    name = "verify",
    description = "Validate pipeline configuration file or directory"
)
public class VerifyCommand implements Callable<Integer> {
    
    /**
     * The pipeline configuration file or directory to validate.
     * If no path is provided, defaults to ".pipelines/pipeline.yaml".
     * The path can be absolute or relative to the current working directory.
     * 
     */
    @Parameters(
        index = "0",
        description = "Path to pipeline configuration file or directory",
        defaultValue = ".pipelines/pipeline.yaml"
    )
    private File configPath;
    
    // Package-private setter for testing
    void setConfigPath(File configPath) {
        this.configPath = configPath;
    }
    
    /**
     * Executes the pipeline configuration validation.
     * 
     * This method:
     * - Validates single file or all YAML files in directory
     * - Checks for pipeline name uniqueness when validating directories
     * - Returns appropriate exit code based on validation result
     * 
     * @return 0 if all pipeline configurations are valid, 1 otherwise
     */
    @Override
    public Integer call() {
        try {
            PipelineValidator validator = new PipelineValidator();
            boolean isValid;
            
            if (configPath.isDirectory()) {
                // Validate all YAML files in directory with uniqueness check
                isValid = validator.validateDirectory(configPath, true);
            } else {
                // Validate single file (skip uniqueness check for pipeline names)
                isValid = validator.validate(configPath, false);
            }
            
            return isValid ? 0 : 1;
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            return 1;
        }
    }
}