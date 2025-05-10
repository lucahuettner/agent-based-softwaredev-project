package es.upm.emse.absd.team2.ontology.actions;

import es.upm.emse.absd.ontology.concepts.Coordinate;
import es.upm.emse.absd.ontology.concepts.Direction;
import jade.content.AgentAction;
import jade.core.AID;
import lombok.Data;

@Data
public class MoveUnit implements AgentAction {
    private AID unitId;
    private Coordinate position;
    private Direction direction;
}
