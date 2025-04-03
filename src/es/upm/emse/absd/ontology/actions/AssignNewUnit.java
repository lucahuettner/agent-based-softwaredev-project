package es.upm.emse.absd.ontology.actions;

import jade.content.AgentAction;
import jade.core.AID;
import lombok.Data;

@Data
public class AssignNewUnit implements AgentAction {
    private AID unitID;
}
