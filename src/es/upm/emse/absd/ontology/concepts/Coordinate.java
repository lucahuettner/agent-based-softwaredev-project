package es.upm.emse.absd.ontology.concepts;

import jade.content.Concept;
import lombok.Data;

@Data
public class Coordinate implements Concept {
    private int xValue;
    private int yValue;
}
