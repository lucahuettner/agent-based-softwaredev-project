package es.upm.emse.absd.team2.ontology.actions;

import jade.content.AgentAction;
import lombok.Data;

@Data
public class InformConstructionComplete implements AgentAction {
    private int TribeNumber;
    private String buildingType;
}
