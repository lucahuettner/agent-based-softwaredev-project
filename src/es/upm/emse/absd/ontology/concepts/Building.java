package es.upm.emse.absd.ontology.concepts;

import jade.content.Concept;
import lombok.Data;

@Data
public class Building implements Concept {
    private String type;

    public static class BuildingTypes {
        private static final String TOWN_HALL = "TownHall";
        private static final String STORE = "Store";
    }
}
