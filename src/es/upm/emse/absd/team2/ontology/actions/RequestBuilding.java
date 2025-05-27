package es.upm.emse.absd.team2.ontology.actions;

import es.upm.emse.absd.ontology.concepts.Building;
import es.upm.emse.absd.ontology.concepts.Coordinate;
import jade.content.AgentAction;
import lombok.Data;

@Data
public class RequestBuilding implements AgentAction {
    private Building building;
    private Coordinate position;
    private String unitID;
}
