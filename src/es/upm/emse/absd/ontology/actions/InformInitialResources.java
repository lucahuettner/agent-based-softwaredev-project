package es.upm.emse.absd.ontology.actions;

import es.upm.emse.absd.ontology.concepts.Gold;
import es.upm.emse.absd.ontology.concepts.Stone;
import es.upm.emse.absd.ontology.concepts.StorageCapacity;
import es.upm.emse.absd.ontology.concepts.Wood;
import jade.content.AgentAction;
import lombok.Getter;
import lombok.Setter;

public class InformInitialResources implements AgentAction {
    @Getter
    @Setter
    public Wood wood;

    @Getter
    @Setter
    public Gold gold;

    @Getter
    @Setter
    public Stone stone;

    @Getter
    @Setter
    public StorageCapacity storageCapacity;
}
