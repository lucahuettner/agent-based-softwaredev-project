package es.upm.emse.absd.team1.tribe.behaviours.TribeController;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.actions.InformInitialResources;
import es.upm.emse.absd.ontology.actions.Register;
import jade.content.ContentElement;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.OntologyException;
import jade.content.onto.basic.Action;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.OneShotBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import lombok.extern.java.Log;

import static es.upm.emse.absd.Utils.*;
import static es.upm.emse.absd.Utils.ANSI_PURPLE;
import static es.upm.emse.absd.Utils.ANSI_RED;
import static es.upm.emse.absd.Utils.ANSI_RESETGRAY;

@Log
public class TribeControllerRegistrationBehaviour extends OneShotBehaviour {
    private final AID registrationManager;
    private final AID phaseManager;
    private final AID tribeAccountant;
    private final AID unitManager;
    private final Codec codec = new SLCodec();
    private final Ontology ontology = OntologyWOA.getInstance();


    public TribeControllerRegistrationBehaviour(Agent agent, AID registrationManager, AID phaseManager, AID tribeAccountant, AID unitManager) {
        super(agent);
        this.registrationManager = registrationManager;
        this.phaseManager = phaseManager;
        this.tribeAccountant = tribeAccountant;
        this.unitManager = unitManager;
    }

    @Override
    public void action() {
        sendRegistrationRequest();
        waitForAuthorization();
        waitForAdditionalInformation();
        waitInitialResources();
        //receiveInitialUnit();
    }

    //THIRD: We send a registration request because we want to play
    private void sendRegistrationRequest() {
        ACLMessage msg = Utils.newMsg(this.getAgent(), ACLMessage.REQUEST);
        msg.addReceiver(registrationManager);
        msg.setLanguage(codec.getName());
        msg.setOntology(ontology.getName());
        Register register = new Register();
        Action registerAction = new Action(registrationManager, register);
        try {
            this.getAgent().getContentManager().fillContent(msg, registerAction);
            this.getAgent().send(msg);
            log.info(ANSI_PURPLE + this.getAgent().getLocalName() + ": Sent registration request to RegistrationManager."+ ANSI_RESETGRAY);
        } catch (Codec.CodecException | OntologyException ce) {
            log.warning(ANSI_RED + this.getAgent().getLocalName() + ": something went wrong with the ontology..."+ ANSI_RESETGRAY);
            log.warning(ce.getMessage());
        }

    }

    //FOURTH: We wait for the approval of our registration
    private void waitForAuthorization() {
        MessageTemplate mt = MessageTemplate.and(
                MessageTemplate.MatchSender(registrationManager),
                MessageTemplate.or(
                        MessageTemplate.or(
                                MessageTemplate.MatchPerformative(ACLMessage.AGREE),
                                MessageTemplate.MatchPerformative(ACLMessage.REFUSE)
                        ),
                        MessageTemplate.MatchPerformative(ACLMessage.NOT_UNDERSTOOD)
                )
        );
        ACLMessage reply = null;
        while (reply==null) {
            reply = this.getAgent().receive(mt);
            if (reply != null) {
                switch (reply.getPerformative()) {
                    case ACLMessage.AGREE:
                        log.info(ANSI_PURPLE + this.getAgent().getLocalName() + ": Registration accepted!" + ANSI_RESETGRAY);
                        break;
                    case ACLMessage.REFUSE:
                        log.info(ANSI_RED + this.getAgent().getLocalName() + ": Registration rejected. Leaving system." + ANSI_RESETGRAY);
                        this.getAgent().doDelete();
                        break;
                    case ACLMessage.NOT_UNDERSTOOD:
                        log.info(ANSI_RED + this.getAgent().getLocalName() + ": Something went wrong with the ontology while trying to register..." + ANSI_RESETGRAY);
                        this.getAgent().doDelete();
                        break;
                }
            }
        }
    }

    //FIFTH: We wait for the confirmation of our registration
    private void waitForAdditionalInformation() {
        MessageTemplate mt = MessageTemplate.and(
                MessageTemplate.MatchSender(registrationManager),
                MessageTemplate.or(
                        MessageTemplate.MatchPerformative(ACLMessage.INFORM),
                        MessageTemplate.MatchPerformative(ACLMessage.FAILURE)
                )
        );

        ACLMessage reply = null;
        while (reply==null) {
            reply = this.getAgent().receive(mt);

            if (reply != null) {
                if (reply.getPerformative() == ACLMessage.FAILURE) {
                    log.warning(ANSI_RED + this.getAgent().getLocalName() + ": Agent is already registered!" + ANSI_RESETGRAY);
                    this.getAgent().doSuspend();
                } else if (reply.getPerformative() == ACLMessage.INFORM) {
                    log.info(ANSI_PURPLE + this.getAgent().getLocalName() + ": Agent registration confirmed!!" + ANSI_RESETGRAY);
                }
            }
        }
    }

    //FIRST-POST-REGISTRATION: We wait for our resources
    private void waitInitialResources() {
        log.info(ANSI_PURPLE + this.getAgent().getLocalName() + ": RECEIVED INITIAL RESOURCES!!!"+ ANSI_RESETGRAY);
        MessageTemplate mt = MessageTemplate.and(
                MessageTemplate.MatchSender(tribeAccountant),
                MessageTemplate.MatchPerformative(ACLMessage.INFORM)
        );
        ACLMessage msg = null;
        while(msg==null){
            msg = this.getAgent().receive(mt);
            if(msg!=null) {
                ContentElement ce = null;
                try {
                    ce = getAgent().getContentManager().extractContent(msg);
                } catch (Codec.CodecException e) {
                    log.severe(ANSI_RED + this.getAgent().getLocalName() + " something went wrong with the codec while receiving initial resources..." + ANSI_RESETGRAY);
                } catch (OntologyException e) {
                    log.severe(ANSI_RED + this.getAgent().getLocalName() + " something went wrong with the ontology while receiving initial resources..." + ANSI_RESETGRAY);
                }
                if (ce instanceof Action action) {
                    InformInitialResources informInitialResources = (InformInitialResources) action.getAction();
                    log.info(ANSI_PURPLE + this.getAgent().getLocalName() + ": Received initial wood: " + informInitialResources.getWood().getAmountW() + ANSI_RESETGRAY);
                    log.info(ANSI_PURPLE + this.getAgent().getLocalName() + ": Received initial gold: " + informInitialResources.getGold().getAmountG() + ANSI_RESETGRAY);
                    log.info(ANSI_PURPLE + this.getAgent().getLocalName() + ": Received initial stone: " + informInitialResources.getStone().getAmountS() + ANSI_RESETGRAY);
                    log.info(ANSI_PURPLE + this.getAgent().getLocalName() + ": Received initial capacity: " + informInitialResources.getStorageCapacity().getSize() + ANSI_RESETGRAY);
                } else {
                    log.severe(ANSI_RED + this.getAgent().getLocalName() + ": something went wrong with the ontology..." + ANSI_RESETGRAY);
                }
            }
        }
    }

    private void receiveInitialUnit() {
        MessageTemplate mt = MessageTemplate.and(
                MessageTemplate.MatchSender(unitManager),
                MessageTemplate.MatchPerformative(ACLMessage.INFORM)
        );
    }
}
