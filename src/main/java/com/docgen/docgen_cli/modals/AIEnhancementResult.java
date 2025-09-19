package com.docgen.docgen_cli.modals;


import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Result class for AI enhancement operations.
 * Contains all information about the enhancement process including
 * statistics, costs, errors, and enhanced content.
 */
public class AIEnhancementResult {

    private String provider;
    private String model;
    private int enhancedMethods;
    private int enhancedClasses;
    private double confidence;
    private List<String> enhancements;
    private int totalTokensUsed;
    private double costEstimate;
    private boolean successful;
    private String errorMessage;
    private long processingTimeMs;
    private LocalDateTime timestamp;

    // Constructor
    public AIEnhancementResult() {
        this.enhancements = new ArrayList<>();
        this.timestamp = LocalDateTime.now();
    }

    // Static builder method
    public static Builder builder() {
        return new Builder();
    }

    // Getters and setters
    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }

    public int getEnhancedMethods() { return enhancedMethods; }
    public void setEnhancedMethods(int enhancedMethods) { this.enhancedMethods = enhancedMethods; }

    public int getEnhancedClasses() { return enhancedClasses; }
    public void setEnhancedClasses(int enhancedClasses) { this.enhancedClasses = enhancedClasses; }

    public double getConfidence() { return confidence; }
    public void setConfidence(double confidence) { this.confidence = confidence; }

    public List<String> getEnhancements() { return enhancements; }
    public void setEnhancements(List<String> enhancements) { this.enhancements = enhancements; }

    public int getTotalTokensUsed() { return totalTokensUsed; }
    public void setTotalTokensUsed(int totalTokensUsed) { this.totalTokensUsed = totalTokensUsed; }

    public double getCostEstimate() { return costEstimate; }
    public void setCostEstimate(double costEstimate) { this.costEstimate = costEstimate; }

    public boolean isSuccessful() { return successful; }
    public void setSuccessful(boolean successful) { this.successful = successful; }

    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }

    public long getProcessingTimeMs() { return processingTimeMs; }
    public void setProcessingTimeMs(long processingTimeMs) { this.processingTimeMs = processingTimeMs; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }

    // Builder pattern implementation
    public static class Builder {
        private final AIEnhancementResult result;

        public Builder() {
            this.result = new AIEnhancementResult();
        }

        public Builder provider(String provider) {
            result.setProvider(provider);
            return this;
        }

        public Builder model(String model) {
            result.setModel(model);
            return this;
        }

        public Builder enhancedMethods(int enhancedMethods) {
            result.setEnhancedMethods(enhancedMethods);
            return this;
        }

        public Builder enhancedClasses(int enhancedClasses) {
            result.setEnhancedClasses(enhancedClasses);
            return this;
        }

        public Builder confidence(double confidence) {
            result.setConfidence(confidence);
            return this;
        }

        public Builder enhancements(List<String> enhancements) {
            result.setEnhancements(enhancements);
            return this;
        }

        public Builder totalTokensUsed(int totalTokensUsed) {
            result.setTotalTokensUsed(totalTokensUsed);
            return this;
        }

        public Builder costEstimate(double costEstimate) {
            result.setCostEstimate(costEstimate);
            return this;
        }

        public Builder successful(boolean successful) {
            result.setSuccessful(successful);
            return this;
        }

        public Builder errorMessage(String errorMessage) {
            result.setErrorMessage(errorMessage);
            return this;
        }

        public AIEnhancementResult build() {
            return result;
        }
    }
}