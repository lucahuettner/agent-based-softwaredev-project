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
        public static final String GROUND = "Ground";
        public static final String FOREST = "Forest";
        public static final String ORE = "Ore";
        public static final String TOWN_HALL = "TownHall";
        public static final String STORE = "Store";
    }
}


