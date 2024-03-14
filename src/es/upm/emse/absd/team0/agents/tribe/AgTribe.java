package es.upm.emse.absd.team0.agents.tribe;

import static es.upm.emse.absd.Utils.ANSI_CYAN;

import es.upm.emse.absd.ontology.secret.SecretServOntology;
import es.upm.emse.absd.team0.behaviours.AskBehaviour;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.core.Agent;
import lombok.extern.java.Log;

@Log
public class AgTribe extends Agent {

    private final Codec codec = new SLCodec();
    private final Ontology secretOntology = SecretServOntology.getInstance();

    protected void setup()
    {
        log.info(ANSI_CYAN + this.getLocalName() + ": I'm alive!!!");
        getContentManager().registerLanguage(codec);
        getContentManager().registerOntology(secretOntology);
        addBehaviour(new AskBehaviour(this,2000));
    }

}

