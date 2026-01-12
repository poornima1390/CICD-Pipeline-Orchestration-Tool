package com.example.validator;

import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.nodes.MappingNode;
import org.yaml.snakeyaml.nodes.Node;
import org.yaml.snakeyaml.nodes.NodeTuple;
import org.yaml.snakeyaml.nodes.ScalarNode;

import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Validates CI/CD pipeline configuration files against the required schema and rules.
 * This class performs comprehensive validation including dependency graph analysis
 * and cross-file pipeline name uniqueness checks.
 */
public class PipelineValidator {
    private final Yaml yaml;

    public PipelineValidator() {
        this.yaml = new Yaml();
    }

    /**
     * Validates a single pipeline configuration file
     */
    public boolean validate(File configFile) {
        return validate(configFile, false);
    }

    /**
     * Validates a single pipeline configuration file with optional uniqueness check
     */
    public boolean validate(File configFile, boolean checkNameUniqueness) {
        List<ValidationError> errors = new ArrayList<>();

        try (FileReader reader = new FileReader(configFile, StandardCharsets.UTF_8)) {
            Node rootNode = yaml.compose(reader);

            if (rootNode == null) {
                errors.add(new ValidationError(
                        configFile.getPath(),
                        1,
                        1,
                        "Invalid YAML structure or empty file"
                ));
                printErrors(errors);
                return false;
            }

            Map<String, Object> pipelineData = yaml.load(Files.readString(configFile.toPath()));

            // Perform comprehensive validation
            validatePipelineStructure(pipelineData, configFile.getPath(), errors, rootNode);

            if (errors.isEmpty()) {
                System.out.println(configFile.getPath() + ": Pipeline configuration is valid");
                return true;
            } else {
                printErrors(errors);
                return false;
            }

        } catch (Exception e) {
            System.err.println(configFile.getPath() + ":1:1: " + e.getMessage());
            return false;
        }
    }

    /**
     * Validates all YAML files in a directory
     */
    public boolean validateDirectory(File directory, boolean checkNameUniqueness) {
        List<ValidationError> allErrors = new ArrayList<>();
        boolean allValid = true;

        try (Stream<Path> paths = Files.walk(directory.toPath())) {
            List<File> yamlFiles = paths
                    .filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".yaml") || path.toString().endsWith(".yml"))
                    .map(Path::toFile)
                    .collect(Collectors.toList());

            if (yamlFiles.isEmpty()) {
                System.err.println(directory.getPath() + ": No YAML files found");
                return false;
            }

            // First pass: validate individual files and collect pipeline names
            Map<File, String> filePipelineNames = new HashMap<>();
            for (File file : yamlFiles) {
                List<ValidationError> fileErrors = new ArrayList<>();
                try (FileReader reader = new FileReader(file, StandardCharsets.UTF_8)) {
                    Node rootNode = yaml.compose(reader);
                    if (rootNode == null) {
                        fileErrors.add(new ValidationError(
                                file.getPath(),
                                1,
                                1,
                                "Invalid YAML structure or empty file"
                        ));
                    } else {
                        Map<String, Object> pipelineData = yaml.load(Files.readString(file.toPath()));
                        validatePipelineStructure(pipelineData, file.getPath(), fileErrors, rootNode);

                        if (fileErrors.isEmpty() && pipelineData.containsKey("pipeline")) {
                            Object pipelineObj = pipelineData.get("pipeline");
                            if (pipelineObj instanceof Map) {
                                Map<?, ?> pipelineMap = (Map<?, ?>) pipelineObj;
                                if (pipelineMap.containsKey("name")) {
                                    String pipelineName = pipelineMap.get("name").toString();
                                    filePipelineNames.put(file, pipelineName);
                                }
                            }
                        }
                    }
                } catch (Exception e) {
                    fileErrors.add(new ValidationError(file.getPath(), 1, 1, e.getMessage()));
                }

                allErrors.addAll(fileErrors);
                if (!fileErrors.isEmpty()) {
                    allValid = false;
                }
            }

            // Check pipeline name uniqueness across files
            if (checkNameUniqueness) {
                Set<String> seenNames = new HashSet<>();
                for (Map.Entry<File, String> entry : filePipelineNames.entrySet()) {
                    if (!seenNames.add(entry.getValue())) {
                        allErrors.add(new ValidationError(
                                entry.getKey().getPath(),
                                1,
                                1,
                                "Duplicate pipeline name '" + entry.getValue() +
                                        "'. Pipeline names must be unique across repository"
                        ));
                        allValid = false;
                    }
                }
            }

        } catch (IOException e) {
            System.err.println("Error reading directory: " + e.getMessage());
            return false;
        }

        if (!allErrors.isEmpty()) {
            printErrors(allErrors);
        } else if (allValid) {
            System.out.println("All pipeline configurations in " + directory.getPath() + " are valid");
        }

        return allValid;
    }

    /**
     * Comprehensive pipeline structure validation
     */
    private void validatePipelineStructure(Map<String, Object> pipelineData,
                                           String filePath,
                                           List<ValidationError> errors,
                                           Node rootNode) {
        if (!pipelineData.containsKey("pipeline")) {
            int line = getLineForKey(rootNode, "pipeline");
            int col = getColumnForKey(rootNode, "pipeline");
            errors.add(new ValidationError(filePath, line, col,
                    "missing required 'pipeline' section"));
            return;
        }

        Object pipelineObj = pipelineData.get("pipeline");
        if (!(pipelineObj instanceof Map)) {
            int line = getLineForKey(rootNode, "pipeline");
            int col = getColumnForKey(rootNode, "pipeline");
            errors.add(new ValidationError(filePath, line, col, "'pipeline' must be a mapping"));
            return;
        }

        Map<?, ?> pipelineMap = (Map<?, ?>) pipelineObj;
        if (!pipelineMap.containsKey("name")) {
            int line = getLineForKey(rootNode, "pipeline");
            int col = getColumnForKey(rootNode, "pipeline");
            errors.add(new ValidationError(filePath, line, col, "pipeline must have a 'name'"));
        }

        List<String> definedStages = validateStages(pipelineData, filePath, errors, rootNode);
        Map<String, JobDefinition> jobs = validateJobs(pipelineData, filePath, definedStages, errors, rootNode);

        if (!errors.isEmpty()) {
            return;
        }

        validateNoEmptyStages(definedStages, jobs, filePath, errors, rootNode);
        if (!errors.isEmpty()) {
            return;
        }

        validateDependencies(jobs, filePath, errors, rootNode);
    }

    /**
     * Validates stages definition
     */
    private List<String> validateStages(Map<String, Object> pipelineData,
                                        String filePath,
                                        List<ValidationError> errors,
                                        Node rootNode) {
        List<String> stages = new ArrayList<>();

        if (!pipelineData.containsKey("stages")) {
            // Use default stages if not defined
            Collections.addAll(stages, "build", "test", "docs");
        } else {
            Object stagesObj = pipelineData.get("stages");
            int line = getLineForKey(rootNode, "stages");
            int col = getColumnForKey(rootNode, "stages");

            if (!(stagesObj instanceof List)) {
                errors.add(new ValidationError(filePath, line, col, "'stages' must be a list"));
                return stages;
            }

            List<?> stagesList = (List<?>) stagesObj;
            if (stagesList.isEmpty()) {
                errors.add(new ValidationError(filePath, line, col,
                        "pipeline must define at least one stage"));
                return stages;
            }

            Set<String> stageNames = new HashSet<>();
            for (Object stage : stagesList) {
                if (stage instanceof String) {
                    String stageName = (String) stage;
                    if (!stageNames.add(stageName)) {
                        errors.add(new ValidationError(filePath, line, col,
                                "duplicate stage name '" + stageName + "'"));
                    } else {
                        stages.add(stageName);
                    }
                } else {
                    errors.add(new ValidationError(filePath, line, col,
                            "stage names must be strings"));
                }
            }
        }

        return stages;
    }

    /**
     * Validates all job definitions
     */
    private Map<String, JobDefinition> validateJobs(Map<String, Object> pipelineData,
                                                    String filePath,
                                                    List<String> definedStages,
                                                    List<ValidationError> errors,
                                                    Node rootNode) {
        Map<String, JobDefinition> jobs = new HashMap<>();
        Set<String> jobNames = new HashSet<>();
        boolean hasJobs = false;

        for (Map.Entry<String, Object> entry : pipelineData.entrySet()) {
            String key = entry.getKey();
            Object jobObj = entry.getValue();

            if (!key.equals("pipeline") && !key.equals("stages")) {
                hasJobs = true;

                int line = getLineForKey(rootNode, key);
                int col = getColumnForKey(rootNode, key);

                if (!jobNames.add(key)) {
                    errors.add(new ValidationError(filePath, line, col,
                            "duplicate job name '" + key + "'"));
                    continue;
                }

                JobDefinition jobDef = validateJobStructure(jobObj, key, filePath,
                        definedStages, errors, rootNode);
                if (jobDef != null) {
                    jobs.put(key, jobDef);
                }
            }
        }

        if (!hasJobs) {
            errors.add(new ValidationError(filePath, 1, 1,
                    "pipeline must define at least one job"));
        }

        return jobs;
    }

    /**
     * Validates individual job structure
     */
    private JobDefinition validateJobStructure(Object jobObj,
                                               String jobName,
                                               String filePath,
                                               List<String> definedStages,
                                               List<ValidationError> errors,
                                               Node rootNode) {
        int line = getLineForKey(rootNode, jobName);
        int col = getColumnForKey(rootNode, jobName);

        JobDefinition jobDef = new JobDefinition(jobName);
        boolean hasStage = false, hasImage = false, hasScript = false;
        String stageName = null;
        List<String> needs = new ArrayList<>();

        if (jobObj instanceof List) {
            // List format: - stage: build, - image: ..., - script: ...
            List<?> jobList = (List<?>) jobObj;
            for (Object item : jobList) {
                if (item instanceof Map) {
                    Map<?, ?> itemMap = (Map<?, ?>) item;
                    for (Map.Entry<?, ?> field : itemMap.entrySet()) {
                        String fieldName = field.getKey().toString();
                        Object value = field.getValue();

                        switch (fieldName) {
                            case "stage":
                                hasStage = true;
                                stageName = value.toString();
                                if (!definedStages.contains(stageName)) {
                                    errors.add(new ValidationError(
                                            filePath,
                                            line,
                                            col,
                                            "job '" + jobName + "' references undefined stage '" + stageName +
                                                    "'. Must be one of: " + definedStages
                                    ));
                                }
                                jobDef.setStage(stageName);
                                break;
                            case "image":
                                hasImage = true;
                                jobDef.setImage(value.toString());
                                break;
                            case "script":
                                hasScript = true;
                                jobDef.setScript(value);
                                break;
                            case "needs":
                                if (value instanceof List) {
                                    List<?> needsList = (List<?>) value;
                                    for (Object need : needsList) {
                                        if (need instanceof String) {
                                            needs.add((String) need);
                                        }
                                    }
                                    jobDef.setNeeds(needs);
                                }
                                break;
                            case "working_dir":
                                jobDef.setWorkingDir(value.toString());
                                break;
                            case "failures":
                                if (value instanceof Boolean) {
                                    jobDef.setFailureAllowed((Boolean) value);
                                } else {
                                    errors.add(new ValidationError(
                                            filePath,
                                            line,
                                            col,
                                            "job '" + jobName + "' has invalid 'failures' value — must be boolean (true/false)"
                                    ));
                                }
                                break;
                            default:
                                errors.add(new ValidationError(
                                        filePath,
                                        line,
                                        col,
                                        "job '" + jobName + "' has unknown field '" + fieldName +
                                                "'. Supported fields are: stage, image, script, needs, working_dir, failures"
                                ));
                                break;
                        }
                    }
                }
            }
        } else if (jobObj instanceof Map) {
            // Map format: stage: build, image: ..., script: ...
            Map<?, ?> jobMap = (Map<?, ?>) jobObj;
            for (Map.Entry<?, ?> field : jobMap.entrySet()) {
                String fieldName = field.getKey().toString();
                Object value = field.getValue();

                switch (fieldName) {
                    case "stage":
                        hasStage = true;
                        stageName = value.toString();
                        if (!definedStages.contains(stageName)) {
                            errors.add(new ValidationError(
                                    filePath,
                                    line,
                                    col,
                                    "job '" + jobName + "' references undefined stage '" + stageName +
                                            "'. Must be one of: " + definedStages
                            ));
                        }
                        jobDef.setStage(stageName);
                        break;
                    case "image":
                        hasImage = true;
                        jobDef.setImage(value.toString());
                        break;
                    case "script":
                        hasScript = true;
                        jobDef.setScript(value);
                        break;
                    case "needs":
                        if (value instanceof List) {
                            List<?> needsList = (List<?>) value;
                            for (Object need : needsList) {
                                if (need instanceof String) {
                                    needs.add((String) need);
                                }
                            }
                            jobDef.setNeeds(needs);
                        }
                        break;
                    case "working_dir":
                        jobDef.setWorkingDir(value.toString());
                        break;
                    case "failures":
                        if (value instanceof Boolean) {
                            jobDef.setFailureAllowed((Boolean) value);
                        } else {
                            errors.add(new ValidationError(
                                    filePath,
                                    line,
                                    col,
                                    "job '" + jobName + "' has invalid 'failures' value — must be boolean (true/false)"
                            ));
                        }
                        break;
                    default:
                        errors.add(new ValidationError(
                                filePath,
                                line,
                                col,
                                "job '" + jobName + "' has unknown field '" + fieldName +
                                        "'. Supported fields are: stage, image, script, needs, working_dir, failures"
                        ));
                        break;
                }
            }
        } else {
            errors.add(new ValidationError(
                    filePath,
                    line,
                    col,
                    "job '" + jobName + "' must be defined as a list or mapping"
            ));
            return null;
        }

        // Check required fields
        if (!hasStage) {
            errors.add(new ValidationError(
                    filePath,
                    line,
                    col,
                    "job '" + jobName + "' must have a 'stage' defined"
            ));
        }
        if (!hasImage) {
            errors.add(new ValidationError(
                    filePath,
                    line,
                    col,
                    "job '" + jobName + "' must have an 'image' defined"
            ));
        }
        if (!hasScript) {
            errors.add(new ValidationError(
                    filePath,
                    line,
                    col,
                    "job '" + jobName + "' must have a 'script' defined"
            ));
        }

        return jobDef;
    }

    /**
     * Validates that no stages are empty
     */
    private void validateNoEmptyStages(List<String> definedStages,
                                       Map<String, JobDefinition> jobs,
                                       String filePath,
                                       List<ValidationError> errors,
                                       Node rootNode) {
        Set<String> stagesWithJobs = jobs.values().stream()
                .map(JobDefinition::getStage)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        for (String stage : definedStages) {
            if (!stagesWithJobs.contains(stage)) {
                int line = getLineForKey(rootNode, "stages");
                int col = getColumnForKey(rootNode, "stages");
                errors.add(new ValidationError(
                        filePath,
                        line,
                        col,
                        "stage '" + stage + "' has no jobs assigned. There must be at least one job per stage"
                ));
            }
        }
    }

    /**
     * Validates job dependencies and checks for cycles
     */
    private void validateDependencies(Map<String, JobDefinition> jobs,
                                      String filePath,
                                      List<ValidationError> errors,
                                      Node rootNode) {
        // Validate needs references
        for (JobDefinition job : jobs.values()) {
            for (String neededJob : job.getNeeds()) {
                int line = getLineForKey(rootNode, job.getName());
                int col = getColumnForKey(rootNode, job.getName());
                if (!jobs.containsKey(neededJob)) {
                    errors.add(new ValidationError(
                            filePath,
                            line,
                            col,
                            "job '" + job.getName() + "' needs undefined job '" + neededJob + "'"
                    ));
                } else {
                    JobDefinition neededJobDef = jobs.get(neededJob);
                    if (!job.getStage().equals(neededJobDef.getStage())) {
                        errors.add(new ValidationError(
                                filePath,
                                line,
                                col,
                                "job '" + job.getName() + "' cannot depend on job '" + neededJob +
                                        "' from different stage '" + neededJobDef.getStage() + "'"
                        ));
                    }
                }
            }
        }

        if (!errors.isEmpty()) {
            return;
        }

        // Check for circular dependencies
        for (String jobName : jobs.keySet()) {
            List<String> cycle = detectCycle(jobName, jobs, new HashSet<>(), new ArrayList<>());
            if (cycle != null) {
                cycle.add(jobName); // close the cycle visually
                String cycleStr = String.join(" → ", cycle);
                int line = getLineForKey(rootNode, cycle.get(0));
                int col = getColumnForKey(rootNode, cycle.get(0));
                errors.add(new ValidationError(
                        filePath,
                        line,
                        col,
                        "circular dependency detected: " + cycleStr
                ));
                break;
            }
        }
    }

    /**
     * DFS cycle detection in dependency graph
     */
    private List<String> detectCycle(String currentJob,
                                     Map<String, JobDefinition> jobs,
                                     Set<String> visited,
                                     List<String> path) {
        if (path.contains(currentJob)) {
            int startIndex = path.indexOf(currentJob);
            return new ArrayList<>(path.subList(startIndex, path.size()));
        }

        if (visited.contains(currentJob)) {
            return null;
        }

        visited.add(currentJob);
        path.add(currentJob);

        JobDefinition job = jobs.get(currentJob);
        if (job != null) {
            for (String neighbor : job.getNeeds()) {
                List<String> cycle = detectCycle(neighbor, jobs, visited, path);
                if (cycle != null) {
                    return cycle;
                }
            }
        }

        path.remove(path.size() - 1);
        return null;
    }

        /**
     * Validates a YAML pipeline configuration supplied as a raw string.
     * This method is required when the CLI passes inline YAML content
     * instead of a file (using --file).
     *
     * @param yamlContent YAML text to validate
     * @return true if valid, false if invalid
     */
    public boolean validateYamlContent(String yamlContent) {
        return validateYamlContent(yamlContent, "inline-pipeline.yaml");
    }

    /**
     * Validates YAML content with a custom pseudo-file name used for errors.
     */
    public boolean validateYamlContent(String yamlContent, String virtualFileName) {
        List<ValidationError> errors = new ArrayList<>();

        try {
            if (yamlContent == null || yamlContent.isBlank()) {
                errors.add(new ValidationError(
                        virtualFileName, 1, 1, "YAML content is empty"
                ));
                printErrors(errors);
                return false;
            }

            // Compose full YAML AST with line numbers
            Node rootNode = yaml.compose(new java.io.StringReader(yamlContent));

            if (rootNode == null) {
                errors.add(new ValidationError(
                        virtualFileName, 1, 1, "Invalid YAML structure or empty document"
                ));
                printErrors(errors);
                return false;
            }

            // Parse into a map
            Map<String, Object> pipelineData = yaml.load(yamlContent);

            validatePipelineStructure(pipelineData, virtualFileName, errors, rootNode);

            if (!errors.isEmpty()) {
                printErrors(errors);
                return false;
            }

            System.out.println(virtualFileName + ": Inline YAML pipeline validated successfully");
            return true;

        } catch (Exception ex) {
            errors.add(new ValidationError(virtualFileName, 1, 1,
                    "YAML parsing failed: " + ex.getMessage()));
            printErrors(errors);
            return false;
        }
    }


    // --------- NEW: recursive location lookup for better line+column ---------

    private int[] findLocation(Node node, String key) {
        if (node instanceof MappingNode mapping) {
            for (NodeTuple tuple : mapping.getValue()) {
                Node keyNode = tuple.getKeyNode();
                Node valueNode = tuple.getValueNode();

                if (keyNode instanceof ScalarNode scalar) {
                    if (scalar.getValue().equals(key)) {
                        return new int[]{
                                scalar.getStartMark().getLine() + 1,
                                scalar.getStartMark().getColumn() + 1
                        };
                    }
                }

                int[] deeper = findLocation(valueNode, key);
                if (deeper != null) {
                    return deeper;
                }
            }
        }
        return null;
    }

    private int getLineForKey(Node rootNode, String key) {
        int[] loc = findLocation(rootNode, key);
        return (loc != null) ? loc[0] : 1;
    }

    private int getColumnForKey(Node rootNode, String key) {
        int[] loc = findLocation(rootNode, key);
        return (loc != null) ? loc[1] : 1;
    }

    // ------------------------------------------------------------------------

    private void printErrors(List<ValidationError> errors) {
        errors.forEach(error -> System.err.println(error.format()));
    }

    /**
     * Internal class to represent job definitions for dependency analysis
     * NOTE: extended to track `failures` flag.
     */
    private static class JobDefinition {
        private final String name;
        private String stage;
        private String image;
        private Object script;
        private String workingDir;
        private List<String> needs = new ArrayList<>();
        private boolean failureAllowed = false; // NEW: failures: true/false

        public JobDefinition(String name) {
            this.name = name;
        }

        public String getName() {
            return name;
        }

        public String getStage() {
            return stage;
        }

        public void setStage(String stage) {
            this.stage = stage;
        }

        public String getImage() {
            return image;
        }

        public void setImage(String image) {
            this.image = image;
        }

        public Object getScript() {
            return script;
        }

        public void setScript(Object script) {
            this.script = script;
        }

        public List<String> getNeeds() {
            return needs;
        }

        public void setNeeds(List<String> needs) {
            this.needs = (needs != null) ? needs : new ArrayList<>();
        }

        public String getWorkingDir() {
            return workingDir;
        }

        public void setWorkingDir(String workingDir) {
            this.workingDir = workingDir;
        }

        public boolean isFailureAllowed() {
            return failureAllowed;
        }

        public void setFailureAllowed(boolean failureAllowed) {
            this.failureAllowed = failureAllowed;
        }
    }
}
