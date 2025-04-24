package es.upm.emse.absd.ontology.actions;

import es.upm.emse.absd.ontology.concepts.Gold;
import es.upm.emse.absd.ontology.concepts.Stone;
import es.upm.emse.absd.ontology.concepts.StorageCapacity;
import es.upm.emse.absd.ontology.concepts.Wood;
import jade.content.AgentAction;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class InformInitialResources implements AgentAction {

    private Wood wood;
    private Gold gold;
    private Stone stone;
    private StorageCapacity storageCapacity;
}
