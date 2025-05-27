package es.upm.emse.absd.ontology.actions;

import es.upm.emse.absd.ontology.concepts.Building;
import es.upm.emse.absd.ontology.concepts.Cell;
import jade.content.AgentAction;
import lombok.Data;

@Data
public class InformNewBuilding implements AgentAction {
    private Building building;
    private Cell cell;
}
