package com.wafermind.ai;

import java.util.List;
import java.util.Map;

public final class AiDtos {
    private AiDtos() {
    }

    public record LocalizedDefect(String label, double x, double y, double width, double height,
                                  double intensity, double sizeMicrons, String severity, double confidence) {
    }

    public record Classification(String modelVersion, String featureVersion, String predictedClass,
                                 double confidence, boolean uncertain, boolean requiresReview, String decision,
                                 Map<String, Double> probabilities, String severity, double severityScore,
                                 List<LocalizedDefect> localization, Map<String, Object> imageQuality,
                                 List<String> warnings, String disclaimer) {
    }

    public record Factor(String name, double impact, String direction, String explanation) {
    }

    public record YieldResult(String modelVersion, double predictedYieldPercent, double lowerBoundPercent,
                              double upperBoundPercent, double confidence, boolean advisoryOnly,
                              String uncertaintyLevel, List<Factor> factors, String summary,
                              List<String> warnings, String disclaimer) {
    }

    public record Driver(String feature, double contribution, String explanation) {
    }

    public record RiskResult(String modelVersion, double riskScore, String riskBand, double failureProbability30d,
                             double confidence, List<Driver> drivers, String recommendedAction, String disclaimer) {
    }

    public record RecommendationItem(String parameter, double currentValue, double recommendedValue, String unit,
                                     String reason, String expectedImpact, Map<String, Object> bounds,
                                     List<String> evidence, boolean withinConstraints) {
    }

    public record RecommendationResult(String modelVersion, String summary, boolean approvalRequired,
                                       List<RecommendationItem> recommendations, String disclaimer) {
    }
}
