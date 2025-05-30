package es.upm.emse.absd.team2.ontology.actions;

import es.upm.emse.absd.ontology.concepts.Coordinate;
import jade.content.onto.basic.Action;
import jade.core.AID;
import lombok.Data;

@Data
public class TownHallRequest extends Action {
    private AID unit;
    private String tribeName;
    private Coordinate position;
}
