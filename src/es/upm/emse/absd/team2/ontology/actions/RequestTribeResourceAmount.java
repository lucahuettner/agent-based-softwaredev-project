package es.upm.emse.absd.team2.ontology.actions;

import jade.content.onto.basic.Action;
import lombok.Data;

@Data
public class RequestTribeResourceAmount extends Action {
    private String tribeName;
}
