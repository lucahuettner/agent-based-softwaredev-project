package es.upm.emse.absd.ontology.actions;

import jade.content.AgentAction;
import lombok.Getter;

import java.lang.reflect.Type;

public class Register implements AgentAction {

    @Getter
    private String tribeName;

    public Register(String tribeName) {
        this.tribeName = tribeName;
    }
}
