package es.upm.emse.absd.ontology.concepts;

import jade.content.Concept;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Data
public class Cell implements Concept {

    private Coordinate coord;
    private String content;

    public static class CellContentTypes {
        private static final String GROUND = "Ground";
        private static final String FOREST = "Forest";
        private static final String ORE = "Ore";
        private static final String TOWN_HALL = "TownHall";
        private static final String STORE = "Store";
    }
}


