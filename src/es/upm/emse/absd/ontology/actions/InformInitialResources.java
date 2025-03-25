package es.upm.emse.absd.ontology.actions;

import es.upm.emse.absd.ontology.concepts.Gold;
import es.upm.emse.absd.ontology.concepts.Stone;
import es.upm.emse.absd.ontology.concepts.StorageCapacity;
import es.upm.emse.absd.ontology.concepts.Wood;
import jade.content.AgentAction;

public class InformInitialResources implements AgentAction {
    Wood wood;
    Gold gold;
    Stone stone;
    StorageCapacity storageCapacity;
}
