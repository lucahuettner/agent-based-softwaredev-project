package es.upm.emse.absd.ontology.actions;

import es.upm.emse.absd.ontology.concepts.Building;
import jade.content.AgentAction;
import lombok.Data;

@Data
public class ConstructBuilding implements AgentAction {
    private Building building;
}
