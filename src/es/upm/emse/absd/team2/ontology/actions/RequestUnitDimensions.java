package es.upm.emse.absd.team2.ontology.actions;

import jade.content.onto.basic.Action;
import jade.core.AID;
import lombok.Data;

@Data
public class RequestUnitDimensions extends Action {
    private String tribeName;
}
