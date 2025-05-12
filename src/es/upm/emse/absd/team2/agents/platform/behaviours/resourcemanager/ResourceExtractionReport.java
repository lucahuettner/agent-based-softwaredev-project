package es.upm.emse.absd.team2.agents.platform.behaviours.resourcemanager;
import java.io.Serializable;

public class ResourceExtractionReport implements Serializable {
    private String tribeName;
    private String resourceType;
    private int amount;

    public ResourceExtractionReport(String tribeName, String resourceType, int amount) {
        this.tribeName = tribeName;
        this.resourceType = resourceType;
        this.amount = amount;
    }

    // Getters
    public String getTribeName() {
        return tribeName;
    }

    public String getResourceType() {
        return resourceType;
    }

    public int getAmount() {
        return amount;
    }
}
