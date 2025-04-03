package es.upm.emse.absd.ontology.actions;

import es.upm.emse.absd.ontology.concepts.Coordinate;
import jade.content.AgentAction;
import lombok.Data;

@Data
public class AllocateUnit implements AgentAction {
    private Coordinate initialPosition;
}
