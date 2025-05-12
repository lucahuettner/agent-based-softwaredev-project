package es.upm.emse.absd.team2.agents.platform.behaviours.resourcemanager;
import java.io.Serializable;
import java.util.Map;

public class ResourceExtractionReport implements Serializable {
    private String tribeName;
    private Map<String, Integer> extractedResources;

    public ResourceExtractionReport(String tribeName, Map<String, Integer> extractedResources) {
        this.tribeName = tribeName;
        this.extractedResources = extractedResources;
    }

    public String getTribeName() {
        return tribeName;
    }

    public Map<String, Integer> getExtractedResources() {
        return extractedResources;
    }
}

