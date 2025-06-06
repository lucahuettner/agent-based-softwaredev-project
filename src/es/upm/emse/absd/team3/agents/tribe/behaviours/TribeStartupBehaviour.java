package es.upm.emse.absd.team3.agents.tribe.behaviours;

import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.actions.InformInitialResources;
import es.upm.emse.absd.ontology.actions.Register;
import jade.content.ContentElement;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.basic.Action;
import jade.core.AID;
import jade.core.behaviours.SequentialBehaviour;
import jade.core.behaviours.OneShotBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import lombok.extern.java.Log;

import static es.upm.emse.absd.Utils.ANSI_CYAN;
import static es.upm.emse.absd.Utils.genCID;

@Log
public class TribeStartupBehaviour extends SequentialBehaviour {

    private final Codec codec = new SLCodec();
    private final Ontology ontology = OntologyWOA.getInstance();

    private ACLMessage initialReply = null;
    private ACLMessage finalReply = null;

    private String registrationCID;

    public TribeStartupBehaviour() {
        addSubBehaviour(new SendRegistration());
        addSubBehaviour(new WaitForInitialReply());
        addSubBehaviour(new WaitForFinalReply());
        addSubBehaviour(new ProcessFinalReply());
        addSubBehaviour(new HandleInitialResources());
    }

    private class SendRegistration extends OneShotBehaviour {
        @Override
        public void action() {
            AID destination = new AID("registrationManager", AID.ISLOCALNAME);
            ACLMessage msg = new ACLMessage(ACLMessage.REQUEST);
            msg.addReceiver(destination);
            msg.setLanguage(codec.getName());
            msg.setOntology(ontology.getName());
            registrationCID = genCID(myAgent);
            msg.setConversationId(registrationCID);

            Register registerAction = new Register();
            Action action = new Action(destination, registerAction);

            try {
                myAgent.getContentManager().registerLanguage(codec);
                myAgent.getContentManager().registerOntology(ontology);
                myAgent.getContentManager().fillContent(msg, action);
                myAgent.send(msg);
                log.info(ANSI_CYAN + getAgent().getLocalName() + ": Sent REGISTER action to RegistrationManager");
            } catch (Exception e) {
                log.warning(ANSI_CYAN + getAgent().getLocalName() + ": Failed to send REGISTER action");
                e.printStackTrace();
            }
        }
    }

    private class WaitForInitialReply extends OneShotBehaviour {

        @Override
        public void action() {
            MessageTemplate mt = MessageTemplate.and(
                    MessageTemplate.MatchConversationId(registrationCID),
                    MessageTemplate.and(
                            MessageTemplate.MatchLanguage(codec.getName()),
                            MessageTemplate.MatchOntology(ontology.getName())
                    )
            );
            initialReply = myAgent.blockingReceive(mt);
        }
    }

    private class WaitForFinalReply extends OneShotBehaviour {
        @Override
        public void action() {
            if (initialReply == null) {
                log.warning(ANSI_CYAN + getAgent().getLocalName() + ": No reply received.");
                return;
            }

            switch (initialReply.getPerformative()) {
                case ACLMessage.AGREE -> {
                    log.info(ANSI_CYAN + getAgent().getLocalName() + ": Registration request accepted!");
                    finalReply = myAgent.blockingReceive(
                            MessageTemplate.or(
                                    MessageTemplate.MatchPerformative(ACLMessage.INFORM),
                                    MessageTemplate.MatchPerformative(ACLMessage.FAILURE)
                            )

                    );
                }
                case ACLMessage.REFUSE -> {
                    log.warning(ANSI_CYAN + getAgent().getLocalName() + ": Registration refused.");
                    // tribe controller leaves the system
                    log.info(ANSI_CYAN + getAgent().getLocalName() + ": Leaving the system.");
                    getAgent().doDelete();
                }
                case ACLMessage.NOT_UNDERSTOOD -> {
                    log.warning(ANSI_CYAN + getAgent().getLocalName() + ": Registration request not understood.");
                    getAgent().doDelete();
                }
                default -> {
                    log.warning(ANSI_CYAN + getAgent().getLocalName() + ": Unexpected response: " + initialReply.getPerformative());
                    getAgent().doDelete();
                }
            }
        }
    }

    private class ProcessFinalReply extends OneShotBehaviour {
        @Override
        public void action() {
            if (finalReply == null) return;

            switch (finalReply.getPerformative()) {
                case ACLMessage.INFORM -> {
                    log.info(ANSI_CYAN + getAgent().getLocalName() + ": Tribe registration confirmed!");
                    // Ready to start game logic...
                }
                case ACLMessage.FAILURE -> {
                    log.warning(ANSI_CYAN + getAgent().getLocalName() + ": Registration failed: " + finalReply.getContent());
                    getAgent().doDelete();
                }
                default -> {
                    log.warning(ANSI_CYAN + getAgent().getLocalName() + ": Unexpected final reply: " + finalReply.getPerformative());
                    getAgent().doDelete();
                }
            }
        }
    }

    private class HandleInitialResources extends OneShotBehaviour {
        @Override
        public void action() {
            ACLMessage msg = myAgent.blockingReceive(MessageTemplate.and(
                    MessageTemplate.MatchPerformative(ACLMessage.INFORM),
                    MessageTemplate.and(
                            MessageTemplate.MatchLanguage(codec.getName()),
                            MessageTemplate.MatchOntology(ontology.getName())
                    )
            ));

            if (msg != null) {
                try {
                    ContentElement ce = myAgent.getContentManager().extractContent(msg);

                    if (ce instanceof Action action
                            && action.getAction() instanceof InformInitialResources resources) {

                        log.info(getAgent().getLocalName() + " received initial resources:");
                        log.info("- Wood: " + resources.getWood().getAmountW());
                        log.info("- Stone: " + resources.getStone().getAmountS());
                        log.info("- Gold: " + resources.getGold().getAmountG());
                        log.info("- Storage: " + resources.getStorageCapacity().getSize());

                        // TODO: Store or pass values to strategy logic

                    }
                } catch (Exception e) {
                    log.warning(getAgent().getLocalName() + ": Failed to parse message content.");
                    e.printStackTrace();
                }
            }
        }
    }
}
