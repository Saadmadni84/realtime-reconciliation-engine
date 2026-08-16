package com.reconciliation.engine.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

@Configuration
@ConfigurationProperties(prefix = "reconciliation")
public class SourceReliabilityConfig {

    private Map<String, Integer> sourceReliability = new HashMap<>();

    public SourceReliabilityConfig() {
        // Sensible default values if configuration is missing
        sourceReliability.put("PAYMENT_GATEWAY", 100);
        sourceReliability.put("PARTNER_BANK", 80);
        sourceReliability.put("MOBILE_APP", 60);
    }

    public Map<String, Integer> getSourceReliability() {
        return sourceReliability;
    }

    public void setSourceReliability(Map<String, Integer> sourceReliability) {
        if (sourceReliability != null) {
            this.sourceReliability.putAll(sourceReliability);
        }
    }

    public int getReliability(String source) {
        if (source == null) {
            return 0;
        }
        return sourceReliability.getOrDefault(source.toUpperCase(), 50);
    }
}
