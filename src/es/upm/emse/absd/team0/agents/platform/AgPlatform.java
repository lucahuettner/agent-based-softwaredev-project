package es.upm.emse.absd.team0.agents.platform;

import static es.upm.emse.absd.Utils.*;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.secret.Password;
import es.upm.emse.absd.ontology.secret.Secret;
import es.upm.emse.absd.ontology.secret.SecretRequest;
import es.upm.emse.absd.ontology.secret.SecretServOntology;
import jade.content.Concept;
import jade.content.ContentElement;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.OntologyException;
import jade.content.onto.basic.Action;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import lombok.extern.java.Log;

@Log
public class AgPlatform extends Agent {

    private final Codec codec = new SLCodec();
    private final Ontology secretOntology = SecretServOntology.getInstance();

    private final static int THE_SECRET = 42;

    protected void setup() {
        log.info(ANSI_CYAN + this.getLocalName() + ": I'm alive!!!");

        getContentManager().registerLanguage(codec);
        getContentManager().registerOntology(secretOntology);

        addBehaviour(new CyclicBehaviour() {
            @Override public void action() {
                ACLMessage msg = this.getAgent().blockingReceive(
                        MessageTemplate.and(MessageTemplate.MatchLanguage(codec.getName()),
                        MessageTemplate.MatchOntology(secretOntology.getName()))
                );
                if (isSecretRequest(msg)) {
                    this.getAgent().send(msgOntoSecret(msg));
                }
                else {
                    log.severe(ANSI_YELLOW + this.getAgent().getLocalName() + " (to " + msg.getSender().getLocalName() +") : Bad request...");
                    this.getAgent().send(Utils.newMsg(this.getAgent(), ACLMessage.NOT_UNDERSTOOD, "Bad request...", msg.getSender()));
                }
            }
        });
    }

    private ACLMessage msgOntoSecret(ACLMessage msg) {
        ACLMessage reply = msg.createReply();
        reply.setPerformative(ACLMessage.INFORM);
        reply.setLanguage(codec.getName());
        reply.setOntology(secretOntology.getName());
        try {
            this.getContentManager().fillContent(reply, returnSecret());
        } catch (Codec.CodecException | OntologyException e) {
            log.warning(this.getLocalName()+": something went wrong with the ontology...\n" + e.getMessage());
        }
        return reply;

    }

    private Password returnSecret() {
        Password pass = new Password();
        Secret secret = new Secret();
        secret.setWord(THE_SECRET);
        pass.setSecret(secret);
        return pass;
    }

    private boolean isSecretRequest(ACLMessage msg) {
        try {
            ContentElement ce = this.getContentManager().extractContent(msg);
            // We expect an action inside the message
            if (ce instanceof Action agAction) {
                Concept c = agAction.getAction();
                return c instanceof SecretRequest;
            }
        } catch (Codec.CodecException | OntologyException e) {
            log.warning(this.getLocalName()+": something went wrong with the ontology...\n" + e.getMessage());
        }
        return false;
    }

}
