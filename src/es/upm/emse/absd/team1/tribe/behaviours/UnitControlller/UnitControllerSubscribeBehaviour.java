package es.upm.emse.absd.team1.tribe.behaviours.UnitControlller;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.actions.ChangePhase;
import es.upm.emse.absd.ontology.concepts.NewPhase;
import es.upm.emse.absd.team1.tribe.TribeControllerAgent;
import es.upm.emse.absd.team1.tribe.UnitController;
import jade.content.ContentElement;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.OntologyException;
import jade.content.onto.basic.Action;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.core.behaviours.OneShotBehaviour;
import jade.core.behaviours.SequentialBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import lombok.extern.java.Log;

import static es.upm.emse.absd.Utils.*;

@Log
public class UnitControllerSubscribeBehaviour extends SequentialBehaviour {
    private final AID phaseManager;
    private final Codec codec = new SLCodec();
    private final Ontology ontology = OntologyWOA.getInstance();

    public UnitControllerSubscribeBehaviour(Agent a, AID phaseManager) {
        super(a);
        this.phaseManager = phaseManager;
        addSubBehaviour(new OneShotBehaviour() {
            @Override
            public void action() {
                subscribePhaseManager();
            }
        });
        addSubBehaviour(new CyclicBehaviour() {
            @Override
            public void action() {
                getPhaseResponse();
            }
        });
    }

    // NOTE: SUBSCRIPTION PROCESS
    private void subscribePhaseManager(){
        sendSubscribePhaseManager();
        log.info( ANSI_CYAN + this.getAgent().getLocalName() + ": Waiting for PhaseManager subscription..."  + ANSI_RESETGRAY);

        ACLMessage msg = null;
        MessageTemplate template =
                MessageTemplate.and(MessageTemplate.MatchLanguage(codec.getName()),
                        MessageTemplate.and(
                        MessageTemplate.MatchOntology(ontology.getName()),
                                MessageTemplate.MatchSender(phaseManager)));


        while(msg == null){
            msg = this.getAgent().receive(template);
            if(msg!= null){
                subscriptionPhaseManagerLogic(msg);
            }
        }
    }

    /* Send the subscription request. */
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
            log.warning(ANSI_RED + this.getAgent().getLocalName()+": something went wrong with the ontology..." + ANSI_RESETGRAY);
            log.warning(ce.getMessage());
        }
        this.getAgent().send(msg);
        log.info(ANSI_CYAN + this.getAgent().getLocalName() + ": Sent subscription request to PhaseManager..." + ANSI_RESETGRAY);
    }

    /* Manage the response for the first message. */
    private void subscriptionPhaseManagerLogic(ACLMessage msg){
        switch (msg.getPerformative()) {
            case ACLMessage.AGREE -> {
                log.info(ANSI_CYAN + this.getAgent().getLocalName() + ": Subscription accepted, waiting for the end of the phase..." + ANSI_RESETGRAY);
            }
            case ACLMessage.REFUSE -> {
                log.info(ANSI_RED + this.getAgent().getLocalName() + ": Subscription refused." + ANSI_RESETGRAY);
            }
            default -> {
                log.info(ANSI_RED + this.getAgent().getLocalName() + ": Not understood..." + ANSI_RESETGRAY);
            }
        }
    }

    private void getPhaseResponse() {
        ACLMessage msg = this.getAgent().receive(
                MessageTemplate.and(
                        MessageTemplate.MatchLanguage(codec.getName()),
                        MessageTemplate.and(
                                MessageTemplate.MatchOntology(ontology.getName()),
                                MessageTemplate.MatchSender(phaseManager)
                        )
                )
        );
        if (msg == null) {
            return;
        }
        switch (msg.getPerformative()) {
            case ACLMessage.INFORM -> {
                try {
                    int phase = extractPhase(msg);
                    switch (phase) {
                        case 1:
                            log.info(ANSI_GREEN + this.getAgent().getLocalName() + ": Received end of Registration Phase." + ANSI_RESETGRAY);
                            ((UnitController) this.getAgent()).setPhase(1);
                            break;
                        case 2:
                            log.info(ANSI_GREEN + this.getAgent().getLocalName() + ": Received end of Game Phase." + ANSI_RESETGRAY);
                            ((UnitController) this.getAgent()).setPhase(2);
                            this.getAgent().doDelete();
                            break;
                        default:
                            log.info(this.getAgent().getLocalName() + ": Received message from " +
                                    msg.getSender().getLocalName() + " with performative " +
                                    ACLMessage.getPerformative(msg.getPerformative()) +
                                    " and content: " + msg.getContent() + ANSI_RESETGRAY);
                            break;
                    }
                } catch (Exception e) {
                    log.warning(ANSI_RED + "Error extracting phase: " + e.getMessage() + ANSI_RESETGRAY);
                }
            }
            default -> {
                log.info(ANSI_RED + this.getAgent().getLocalName() + ": Not understood getting the phase..." + ANSI_RESETGRAY);
            }
        }
    }

    /* Manage the logic for the inform response. */
//    private void getPhaseResponse() {
//        ACLMessage msg = null;
//        MessageTemplate msgTemplate = MessageTemplate.and(
//                MessageTemplate.MatchLanguage(codec.getName()),
//                MessageTemplate.and(
//                        MessageTemplate.MatchOntology(ontology.getName()),
//                        MessageTemplate.MatchSender(phaseManager)
//                )
//        );
//
//        while (msg == null){
//            msg = this.getAgent().receive(msgTemplate);
//            if (msg != null){
//                phaseLogic(msg);
//            }
//        }
//    }

    private void phaseLogic(ACLMessage msg){
        switch (msg.getPerformative()) {
            case ACLMessage.INFORM -> {
                try {
                    int phase = extractPhase(msg);
                    ((UnitController)this.getAgent()).setPhase(phase);
                    switch (phase){
                        case 1:
                            log.info(ANSI_CYAN + this.getAgent().getLocalName() + ": Received end of Registration Phase." + ANSI_RESETGRAY);
                            break;
                        case 2:
                            log.info(ANSI_CYAN + this.getAgent().getLocalName() + ": Received end of Game Phase." + ANSI_RESETGRAY);
                            this.getAgent().doDelete();
                            break;
                        default:
                            log.info(this.getAgent().getLocalName() + ": Received message from " +
                                    msg.getSender().getLocalName() + " with performative " +
                                    ACLMessage.getPerformative(msg.getPerformative()) +
                                    " and content: " + msg.getContent() + ANSI_RESETGRAY);
                            break;
                    }
                } catch (Exception e) {
                    log.warning(ANSI_RED + "Error extracting phase: " + e.getMessage() + ANSI_RESETGRAY);
                }
            }
            default -> {
                log.info(ANSI_RED + this.getAgent().getLocalName() + ": Not understood getting the phase..." + ANSI_RESETGRAY);
            }
        }
    }

    private int extractPhase(ACLMessage msg) {
        // The ContentManager transforms the message content (string) in java objects
        try {
            ContentElement ce = getAgent().getContentManager().extractContent(msg);
            if (ce instanceof Action action) {
                if (action.getAction() instanceof NewPhase np) {
                    return np.getPhase();
                }
            }
        } catch (Codec.CodecException | OntologyException e) {
            log.warning(ANSI_RED + this.getAgent().getLocalName()+": something went wrong with the register ontology...\n" + e.getMessage() + ANSI_RESETGRAY);
        }
        return 0;
    }
}
