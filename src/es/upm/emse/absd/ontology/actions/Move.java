package es.upm.emse.absd.ontology.actions;

import es.upm.emse.absd.ontology.concepts.Direction;
import jade.content.AgentAction;
import lombok.Data;

@Data
public class Move implements AgentAction {
    Direction dest;
}
