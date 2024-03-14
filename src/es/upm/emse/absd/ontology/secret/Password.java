package es.upm.emse.absd.ontology.secret;

import jade.content.Predicate;

public class Password implements Predicate {

    private Secret secretContent;

    public void setSecret(Secret value) {
        this.secretContent = value;
    }

    public Secret getSecret() {
        return this.secretContent;
    }


}
