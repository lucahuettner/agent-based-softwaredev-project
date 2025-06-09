package es.upm.emse.absd.team3.agents.tribe.behaviours;

import es.upm.emse.absd.team3.agents.tribe.AgUnitController;
import es.upm.emse.absd.ontology.OntologyWOA;

import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;

import lombok.extern.java.Log;

import static es.upm.emse.absd.Utils.ANSI_DARKGREEN;

/**
 * Listens for REQUESTs from the tribe controller. Each REQUEST's raw content
 * is expected to be a String: "EXPLORE", "BUILD", "EXPLOIT", or "MINE".
 * As soon as one arrives, save it into AgUnitController.currentDirective.
 */
@Log
public class DirectiveReceiverBehaviour extends CyclicBehaviour {
    private final AgUnitController unitAgent;
    private final Codec codec;
    private final Ontology ontology;
    private final MessageTemplate mt;

    public DirectiveReceiverBehaviour(AgUnitController agent) {
        super(agent);
        this.unitAgent = agent;

        // Ensure the agent has already registered SLCodec + OntologyWOA in setup()
        this.codec    = new SLCodec();
        this.ontology = OntologyWOA.getInstance();

        // Build a template: REQUEST + same language/ontology
        mt = MessageTemplate.and(
                MessageTemplate.MatchPerformative(ACLMessage.REQUEST),
                MessageTemplate.and(
                        MessageTemplate.MatchLanguage(codec.getName()),
                        MessageTemplate.MatchOntology(ontology.getName())
                )
        );
    }

    @Override
    public void action() {
        ACLMessage msg = myAgent.receive(mt);
        if (msg == null) {
            block();
            return;
        }

        // We expect the tribe to send a raw String as the content.
        String directive = msg.getContent().trim();


        // Save it into the agent’s field
        unitAgent.setCurrentDirective(directive);
        log.info(ANSI_DARKGREEN + unitAgent.getLocalName() +
                ": ← new directive = [" + directive + "]");

    }
}
