package es.upm.emse.absd.team1.tribe.behaviours.TribeController;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.actions.ChangePhase;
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
import jade.core.behaviours.SequentialBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import lombok.extern.java.Log;

import static es.upm.emse.absd.Utils.*;

@Log
public class TribeControllerBehaviour extends SequentialBehaviour {
    private final AID registrationManager;
    private final AID phaseManager;
    private final AID tribeAccountant;
    private final AID unitManager;
    private final Codec codec = new SLCodec();
    private final Ontology ontology = OntologyWOA.getInstance();

    public TribeControllerBehaviour(Agent agent, AID registrationManager, AID phaseManager, AID tribeAccountant, AID unitManager) {
        super(agent);
        this.registrationManager = registrationManager;
        this.phaseManager = phaseManager;
        this.tribeAccountant = tribeAccountant;
        this.unitManager = unitManager;

        addSubBehaviour(new OneShotBehaviour() {
            @Override
            public void action() {
                sendSubscribePhaseManager();
                subscriptionPhaseManagerLogic();
                sendRegistrationRequest();
                waitForAuthorization();
                waitForAdditionalInformation();
                waitInitialResources();
                waitForGamePhase();
                //receiveInitialUnit();
            }
        });

        addSubBehaviour(new OneShotBehaviour() {
            @Override
            public void action() {
                waitForEndPhase();
            }
        });
    }

    //FIRST: We subscribe to the phase manager
    private void sendSubscribePhaseManager(){
        ACLMessage msg = Utils.newMsg(this.getAgent(), ACLMessage.SUBSCRIBE);
        msg.addReceiver(phaseManager);
        msg.setLanguage(codec.getName());
        msg.setOntology(ontology.getName());
        ChangePhase changePhase = new ChangePhase();
        Action changePhaseAction = new Action(phaseManager,changePhase);
        try {
            this.getAgent().getContentManager().fillContent(msg, changePhaseAction);
        } catch (Codec.CodecException | OntologyException ce) {
            log.warning(ANSI_RED + this.getAgent().getLocalName()+": something went wrong with the ontology..."+ ANSI_RESETGRAY);
            log.warning(ce.getMessage());
        }
        this.getAgent().send(msg);
        log.info(ANSI_PURPLE + this.getAgent().getLocalName() + ": Sent subscription request to PhaseManager..."+ ANSI_RESETGRAY);
    }

    //SECOND: We receive the phase manager response
    private void subscriptionPhaseManagerLogic(){
        ACLMessage msg = null;
        while(msg==null) {
        msg = this.getAgent().receive(
                MessageTemplate.and(MessageTemplate.MatchLanguage(codec.getName()),
                        MessageTemplate.MatchOntology(ontology.getName()))
        );
        if(msg!=null){
            switch (msg.getPerformative()) {
                case ACLMessage.AGREE ->
                        log.info(ANSI_PURPLE + this.getAgent().getLocalName() + ": Subscribed to the phase manager." + ANSI_RESETGRAY);
                case ACLMessage.REFUSE ->
                        log.info(ANSI_RED + this.getAgent().getLocalName() + ": Subscription to the phase manager refused." + ANSI_RESETGRAY);
                default ->
                        log.info(ANSI_RED + this.getAgent().getLocalName() + ": The Phase Manager did not understand..." + ANSI_RESETGRAY);
            }
        }
        }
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

    //SECOND-POST-REGISTRATION: We wait for the registration phase to end
    private void waitForGamePhase() {
        MessageTemplate mt = MessageTemplate.and(
                MessageTemplate.MatchSender(phaseManager),
                MessageTemplate.MatchPerformative(ACLMessage.INFORM)
        );
        ACLMessage changeGameMsg = null;
        while(changeGameMsg==null) {
            changeGameMsg = myAgent.receive(mt);
            if (changeGameMsg != null) {
                log.info(ANSI_PURPLE + this.getAgent().getLocalName() + ": Received end of Registration Phase." + ANSI_RESETGRAY);
            }
        }
    }
    //THIRD-POST-REGISTRATION: We receive the initial unit
    private void receiveInitialUnit() {
        MessageTemplate mt = MessageTemplate.and(
                MessageTemplate.MatchSender(unitManager),
                MessageTemplate.MatchPerformative(ACLMessage.INFORM)
        );
    }

    //FIRST-POST-GAME: We wait for the end
    private void waitForEndPhase() {
        if (phaseManager != null) {
            MessageTemplate mt = MessageTemplate.and(
                    MessageTemplate.MatchSender(phaseManager),
                    MessageTemplate.MatchPerformative(ACLMessage.INFORM)
            );
            ACLMessage changeGameMsg = null;
            while (changeGameMsg==null){
                changeGameMsg = myAgent.receive(mt);
                if(changeGameMsg != null){
                    log.info(ANSI_PURPLE + this.getAgent().getLocalName()+": Received end of Game Phase." + ANSI_RESETGRAY);
                }
            }


        }
        else{
            log.severe(ANSI_RED + this.getAgent().getLocalName() + ": error in finding PhaseManager." + ANSI_RESETGRAY);
            this.getAgent().doSuspend();
        }

    }
}

