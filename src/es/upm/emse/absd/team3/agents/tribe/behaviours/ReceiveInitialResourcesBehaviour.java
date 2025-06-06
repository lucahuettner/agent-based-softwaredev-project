package es.upm.emse.absd.team3.agents.tribe.behaviours;

import jade.content.ContentElement;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.core.behaviours.SimpleBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import es.upm.emse.absd.ontology.actions.InformInitialResources;
import es.upm.emse.absd.ontology.OntologyWOA;
import lombok.extern.java.Log;

import static es.upm.emse.absd.Utils.*;

@Log
public class ReceiveInitialResourcesBehaviour extends SimpleBehaviour {
    private final Codec codec = new SLCodec();
    private final Ontology ontology = OntologyWOA.getInstance();
    private boolean done = false;

    @Override
    public void action() {
        // Create a template to filter for the expected INFORM message with the specific conversation ID.
        MessageTemplate mt = MessageTemplate.and(
                MessageTemplate.MatchConversationId("initial-resources"),
                MessageTemplate.MatchPerformative(ACLMessage.INFORM)
        );
        log.info(ANSI_PURPLE + "[" + myAgent.getLocalName() + "] Waiting for initial resources message...");

        // Blocking receive since we expect this message only once.
        ACLMessage msg = myAgent.blockingReceive(mt);
        if (msg != null) {
            try {
                ContentElement ce = myAgent.getContentManager().extractContent(msg);
                if (ce instanceof InformInitialResources) {
                    InformInitialResources initRes = (InformInitialResources) ce;
                    log.info(ANSI_PURPLE + "[" + myAgent.getLocalName() + "] Received initial resources:");

                }
            } catch (Exception e) {
                e.printStackTrace();
            }
            done = true;
        }
    }

    @Override
    public boolean done() {
        return done;
    }
}
