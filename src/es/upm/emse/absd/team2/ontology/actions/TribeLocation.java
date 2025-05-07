package es.upm.emse.absd.team2.ontology.actions;

import es.upm.emse.absd.ontology.concepts.Coordinate;
import jade.content.onto.basic.Action;
import jade.core.AID;
import lombok.Data;

@Data
public class TribeLocation extends Action {
    private String tribeName;
    private Coordinate position;
}
