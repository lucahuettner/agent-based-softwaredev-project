package es.upm.emse.absd.ontology.concepts;

import jade.content.Concept;
import lombok.Getter;
import lombok.Setter;

public class StorageCapacity implements Concept {
    @Setter
    @Getter
    private float size;
}
