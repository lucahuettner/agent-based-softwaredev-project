package es.upm.emse.absd.ontology.concepts;

import jade.content.Concept;
import lombok.Data;

@Data
public class Building implements Concept {
    private String type;

    public static class BuildingTypes {
        public static final String TOWN_HALL = "Town Hall";
        public static final String STORE = "Store";
    }
}
