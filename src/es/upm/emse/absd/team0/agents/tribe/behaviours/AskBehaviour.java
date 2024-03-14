package es.upm.emse.absd.team0.behaviours;

import static es.upm.emse.absd.Utils.ANSI_CYAN;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.secret.Password;
import es.upm.emse.absd.ontology.secret.SecretRequest;
import es.upm.emse.absd.ontology.secret.SecretServOntology;
import jade.content.ContentElement;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.OntologyException;
import jade.content.onto.basic.Action;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.TickerBehaviour;
import jade.lang.acl.ACLMessage;
import lombok.extern.java.Log;

@Log
public class AskBehaviour extends TickerBehaviour {

    private final Codec codec = new SLCodec();
    private final Ontology secretOntology = SecretServOntology.getInstance();

    public AskBehaviour(Agent a, long period) {
        super(a, period);
    }

    @Override protected void onTick() {
        ACLMessage msg = this.getAgent().receive();
        if (msg != null
                && msg.getLanguage().equals(codec.getName())
                && msg.getOntology().equals(secretOntology.getName())) {
            switch (msg.getPerformative()) {
                case ACLMessage.INFORM:
                    log.info(ANSI_CYAN + this.getAgent().getLocalName()
                            + ": The Answer to the Ultimate Question of Life, the Universe, and Everything is "
                            + extractAnswer(msg));
                    break;
                case ACLMessage.NOT_UNDERSTOOD:
                    log.info(ANSI_CYAN + this.getAgent().getLocalName() + ": mmmmmmm...");
            }
            this.getAgent().doSuspend();
        } else {
            ACLMessage randomMsg = salute(new AID("Link", AID.ISLOCALNAME));
            this.getAgent().send(randomMsg);
        }
    }

    protected ACLMessage salute(AID destination) {
        ACLMessage newMsg = Utils.newMsg(this.getAgent(), ACLMessage.CFP,null, destination);
        newMsg.setLanguage(codec.getName());
        newMsg.setOntology(secretOntology.getName());

        // As it is an action and the encoding language the SL, it must be wrapped into an Action.
        Action agAction = new Action(destination, new SecretRequest());
        try {
            this.getAgent().getContentManager().fillContent(newMsg, agAction);
        } catch (Codec.CodecException | OntologyException ce) {
            log.warning(this.getAgent().getLocalName() + ": something went wrong with the ontology...");
            log.warning(ce.getMessage());
        }

        return newMsg;
    }

    protected int extractAnswer(ACLMessage msg) {
        try {
            ContentElement ce = this.getAgent().getContentManager().extractContent(msg);
            if (ce instanceof Password prop) return prop.getSecret().getWord();
        } catch (Codec.CodecException | OntologyException e) {
            log.warning(this.getAgent().getLocalName()+": something went wrong with the ontology...\n" + e.getMessage());
        }
        return -1;
    }

}
