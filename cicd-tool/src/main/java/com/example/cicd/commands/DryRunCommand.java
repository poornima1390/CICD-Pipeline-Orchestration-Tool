package com.example.cicd.commands;

import picocli.CommandLine.Command;
import picocli.CommandLine.Parameters;
import com.example.validator.PipelineValidator;
import org.yaml.snakeyaml.Yaml;

import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;

/**
 * A command-line command for displaying the execution plan of a pipeline without actually running it.
 * This command validates the pipeline configuration and shows the order in which stages and jobs would execute.
 * 
 * <p>Example usage:
 * <pre>{@code
 * cicd dryrun .pipelines/pipeline.yaml
 * cicd dryrun custom-pipeline.yml
 * }</pre>
 * 
 * <p>The output shows the execution order in YAML format, including stages, jobs, and their configurations.
 */
@Command(
    name = "dryrun",
    description = "Show pipeline execution plan without running it"
)
public class DryRunCommand implements Callable<Integer> {
    
    @Parameters(
        index = "0",
        description = "Path to pipeline configuration file",
        defaultValue = ".pipelines/pipeline.yaml"
    )
    private File configFile;

    void setConfigPath(File configFile) {
        this.configFile = configFile;
    }
    
    /**
     * Executes the dry-run operation to display pipeline execution plan.
     * 
     * <p>This method:
     * <ol>
     *   <li>Validates the pipeline configuration file</li>
     *   <li>Parses the pipeline structure</li>
     *   <li>Calculates execution order based on stages</li>
     *   <li>Prints the execution plan in the specified YAML format</li>
     * </ol>
     * 
     * @return 0 if the dry-run completed successfully, 1 if validation failed or error occurred
     */
    @Override
    public Integer call() {
        try {
            // First validate the pipeline
            PipelineValidator validator = new PipelineValidator();
            if (!validator.validate(configFile)) {
                System.err.println("Pipeline validation failed. Cannot generate execution plan.");
                return 1;
            }
            
            // Parse the pipeline configuration with proper resource management
            Yaml yaml = new Yaml();
            Map<String, Object> pipelineData;
            
            try (FileInputStream inputStream = new FileInputStream(configFile)) {
                pipelineData = yaml.load(inputStream);
            }
            
            if (pipelineData == null) {
                System.err.println("Error: Could not parse pipeline configuration");
                return 1;
            }
            
            // Generate and print execution plan in the exact format from spec
            generateExecutionPlan(pipelineData);
            return 0;
            
        } catch (Exception e) {
            System.err.println("Error during dry-run: " + e.getMessage());
            return 1;
        }
    }
    
    /**
     * Generates and prints the execution plan in the exact format specified.
     * Uses manual YAML generation to match the example output format exactly.
     * 
     * @param pipelineData the parsed YAML data representing the pipeline configuration
     */
    private void generateExecutionPlan(Map<String, Object> pipelineData) {
        // Extract stages in order
        @SuppressWarnings("unchecked")
        List<String> stages = (List<String>) pipelineData.get("stages");
        
        if (stages == null || stages.isEmpty()) {
            System.err.println("Error: No stages defined in pipeline");
            return;
        }
        
        // Extract jobs and organize by stage
        Map<String, List<JobInfo>> jobsByStage = organizeJobsByStage(pipelineData, stages);
        
        // Generate output in the exact format from the specification
        printExecutionPlan(stages, jobsByStage);
    }
    
    /**
     * Organizes all jobs in the pipeline by their assigned stages.
     * 
     * @param pipelineData the parsed pipeline configuration
     * @param stages the list of stages in execution order
     * @return a map of stage names to lists of jobs in that stage
     */
    private Map<String, List<JobInfo>> organizeJobsByStage(Map<String, Object> pipelineData, List<String> stages) {
        Map<String, List<JobInfo>> jobsByStage = new LinkedHashMap<>();
        
        // Initialize empty lists for each stage
        for (String stage : stages) {
            jobsByStage.put(stage, new ArrayList<>());
        }
        
        // Process each job in the pipeline
        for (Map.Entry<String, Object> entry : pipelineData.entrySet()) {
            String key = entry.getKey();
            
            // Skip non-job entries (pipeline, stages)
            if (key.equals("pipeline") || key.equals("stages")) {
                continue;
            }
            
            Object jobData = entry.getValue();
            JobInfo jobInfo = extractJobInfo(key, jobData);
            
            if (jobInfo != null && jobInfo.stage != null) {
                List<JobInfo> stageJobs = jobsByStage.get(jobInfo.stage);
                if (stageJobs != null) {
                    stageJobs.add(jobInfo);
                }
            }
        }
        
        return jobsByStage;
    }
    
    /**
     * Extracts job information from the job configuration data.
     * Supports both list format and map format for job definitions.
     * 
     * @param jobName the name of the job
     * @param jobData the job configuration data (either List or Map)
     * @return JobInfo object containing job details, or null if invalid
     */
    private JobInfo extractJobInfo(String jobName, Object jobData) {
        JobInfo jobInfo = new JobInfo();
        jobInfo.setName(jobName);  // Use setter instead of direct field access
        
        if (jobData instanceof List) {
            // List format: job properties as separate map entries
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> jobList = (List<Map<String, Object>>) jobData;
            
            for (Map<String, Object> property : jobList) {
                if (property.containsKey("stage")) {
                    jobInfo.setStage((String) property.get("stage"));  // Use setter
                }
                if (property.containsKey("image")) {
                    jobInfo.setImage((String) property.get("image"));  // Use setter
                }
                if (property.containsKey("script")) {
                    jobInfo.setScript(property.get("script"));  // Use setter
                }
            }
        } else if (jobData instanceof Map) {
            // Map format: job properties as key-value pairs
            @SuppressWarnings("unchecked")
            Map<String, Object> jobMap = (Map<String, Object>) jobData;
            
            jobInfo.setStage((String) jobMap.get("stage"));  // Use setter
            jobInfo.setImage((String) jobMap.get("image"));  // Use setter
            jobInfo.setScript(jobMap.get("script"));  // Use setter
        }
        
        return jobInfo;
    }
    
    /**
     * Prints the execution plan in the exact YAML format specified in the requirements.
     * Uses manual formatting to match the example output exactly.
     * 
     * @param stages the list of stages in execution order
     * @param jobsByStage jobs organized by their stages
     */
    private void printExecutionPlan(List<String> stages, Map<String, List<JobInfo>> jobsByStage) {
        StringBuilder output = new StringBuilder();
        
        for (String stage : stages) {
            List<JobInfo> stageJobs = jobsByStage.get(stage);
            if (stageJobs != null && !stageJobs.isEmpty()) {
                // Stage name (no indentation)
                output.append(stage).append(":\n");
                
                for (JobInfo job : stageJobs) {
                    // Job name (4 spaces indentation)
                    output.append("    ").append(job.getName()).append(":\n");  // Use getter
                    
                    // Image (8 spaces indentation)
                    if (job.getImage() != null) {  // Use getter
                        output.append("        image: ").append(job.getImage()).append("\n");  // Use getter
                    }
                    
                    // Script (8 spaces indentation)
                    if (job.getScript() != null) {  // Use getter
                        output.append("        script:\n");
                        if (job.getScript() instanceof String) {  // Use getter
                            // Single command as string
                            output.append("        - ").append(job.getScript()).append("\n");  // Use getter
                        } else if (job.getScript() instanceof List) {  // Use getter
                            // Multiple commands as list
                            @SuppressWarnings("unchecked")
                            List<String> scripts = (List<String>) job.getScript();  // Use getter
                            for (String scriptLine : scripts) {
                                output.append("        - ").append(scriptLine).append("\n");
                            }
                        }
                    }
                }
            }
        }
        
        System.out.print(output.toString());
    }
    
    /**
 * Helper class to store job information for execution planning.
 * Encapsulates job details with proper accessor methods.
 */
private static class JobInfo {
    private String name;
    private String stage;
    private String image;
    private Object script;
    
    /**
     * Gets the job name.
     * @return the job name
     */
    public String getName() {
        return name;
    }
    
    /**
     * Sets the job name.
     * @param name the job name to set
     */
    public void setName(String name) {
        this.name = name;
    }
    
    /**
     * Gets the stage this job belongs to.
     * @return the stage name
     */
    public String getStage() {
        return stage;
    }
    
    /**
     * Sets the stage for this job.
     * @param stage the stage name to set
     */
    public void setStage(String stage) {
        this.stage = stage;
    }
    
    /**
     * Gets the Docker image for this job.
     * @return the Docker image name
     */
    public String getImage() {
        return image;
    }
    
    /**
     * Sets the Docker image for this job.
     * @param image the Docker image name to set
     */
    public void setImage(String image) {
        this.image = image;
    }
    
    /**
     * Gets the script commands for this job.
     * @return the script commands as String or List
     */
    public Object getScript() {
        return script;
    }
    
    /**
     * Sets the script commands for this job.
     * @param script the script commands to set
     */
    public void setScript(Object script) {
        this.script = script;
    }
}
}