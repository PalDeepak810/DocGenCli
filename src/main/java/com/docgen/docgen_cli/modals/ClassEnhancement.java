package com.docgen.docgen_cli.modals;



import java.util.ArrayList;
import java.util.List;

/**
 * Information about a class enhancement operation.
 * Contains the enhanced description and metadata about the enhancement process.
 */
public class ClassEnhancement {

    private String className;
    private String originalDescription;
    private String enhancedDescription;
    private double confidence;
    private String provider;
    private int tokensUsed;
    private double cost;
    private List<String> tags;
    private List<String> recommendations;
    private List<String> designPatterns;

    // Constructors
    public ClassEnhancement() {
        this.tags = new ArrayList<>();
        this.recommendations = new ArrayList<>();
        this.designPatterns = new ArrayList<>();
    }

    public ClassEnhancement(String className, String enhancedDescription, double confidence,
                            String provider, int tokensUsed, double cost) {
        this();
        this.className = className;
        this.enhancedDescription = enhancedDescription;
        this.confidence = confidence;
        this.provider = provider;
        this.tokensUsed = tokensUsed;
        this.cost = cost;
    }

    // Getters and setters
    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }

    public String getOriginalDescription() { return originalDescription; }
    public void setOriginalDescription(String originalDescription) { this.originalDescription = originalDescription; }

    public String getEnhancedDescription() { return enhancedDescription; }
    public void setEnhancedDescription(String enhancedDescription) { this.enhancedDescription = enhancedDescription; }

    public double getConfidence() { return confidence; }
    public void setConfidence(double confidence) { this.confidence = confidence; }

    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }

    public int getTokensUsed() { return tokensUsed; }
    public void setTokensUsed(int tokensUsed) { this.tokensUsed = tokensUsed; }

    public double getCost() { return cost; }
    public void setCost(double cost) { this.cost = cost; }

    public List<String> getTags() { return tags; }
    public void setTags(List<String> tags) { this.tags = tags; }

    public List<String> getRecommendations() { return recommendations; }
    public void setRecommendations(List<String> recommendations) { this.recommendations = recommendations; }

    public List<String> getDesignPatterns() { return designPatterns; }
    public void setDesignPatterns(List<String> designPatterns) { this.designPatterns = designPatterns; }
}