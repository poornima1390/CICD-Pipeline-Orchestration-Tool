package com.example.worker.model;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * Represents the outcome of a job execution within the CI/CD worker system.
 * This immutable result object captures both the success status and a descriptive
 * message for each job execution, providing a standardized way to communicate
 * job outcomes between different components of the worker execution pipeline.
 * 
 * The class includes convenient factory methods for creating success and failure
 * results with appropriate messaging, ensuring consistent result creation patterns
 * throughout the job execution workflow. Job results are used for status reporting,
 * error handling, and determining pipeline progression logic.
 */
@Data
@AllArgsConstructor
public class JobResult {
    private boolean success;
    private String message;

    /**
     * Creates a successful job result with the specified completion message.
     * This factory method ensures that successful job outcomes are consistently
     * represented with positive status and informative messages for logging
     * and reporting purposes.
     * 
     * @param msg Descriptive message indicating job completion details or
     *            successful operation summary for monitoring and debugging
     * @return JobResult instance with success status set to true and the
     *         provided message
     */
    public static JobResult success(String msg) {
        return new JobResult(true, msg);
    }

    /**
     * Creates a failed job result with the specified error message.
     * This factory method standardizes the creation of failure results
     * with clear error descriptions that help in troubleshooting and
     * understanding the root cause of job execution problems.
     * 
     * @param msg Descriptive error message explaining the failure reason,
     *            exception details, or specific condition that caused the
     *            job to fail for effective debugging and user notification
     * @return JobResult instance with success status set to false and the
     *         provided error message
     */
    public static JobResult failed(String msg) {
        return new JobResult(false, msg);
    }
}