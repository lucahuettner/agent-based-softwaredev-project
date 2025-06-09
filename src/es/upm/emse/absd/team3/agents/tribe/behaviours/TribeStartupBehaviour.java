package es.upm.emse.absd.team3.agents.tribe.behaviours;

import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.actions.InformInitialResources;
import es.upm.emse.absd.ontology.actions.Register;
import es.upm.emse.absd.team3.agents.tribe.AgTribeController;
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

import static es.upm.emse.absd.Utils.*;

/**
 * Sequential behaviour executed at tribe controller startup:
 *  1. Sends a Register request to the RegistrationManager.
 *  2. Waits for the initial AGREE/REFUSE/NOT_UNDERSTOOD reply.
 *  3. On AGREE, waits for the final INFORM or FAILURE.
 *  4. Processes the final reply to confirm or abort registration.
 *  5. Handles incoming initial resource information.
 */
@Log
public class TribeStartupBehaviour extends SequentialBehaviour {
    private final AgTribeController agent;

    private final Codec codec = new SLCodec();
    private final Ontology ontology = OntologyWOA.getInstance();

    private ACLMessage initialReply = null;
    private ACLMessage finalReply = null;

    private String registrationCID;

    public TribeStartupBehaviour(AgTribeController agent) {
        this.agent = agent;
        addSubBehaviour(new SendRegistration());
        addSubBehaviour(new WaitForInitialReply());
        addSubBehaviour(new WaitForFinalReply());
        addSubBehaviour(new ProcessFinalReply());
        addSubBehaviour(new HandleInitialResources());
    }

    /**
     * One-shot behaviour that constructs and sends the REGISTER action
     * to the RegistrationManager using SLCodec and the WOA ontology.
     */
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
                log.warning(ANSI_YELLOW + getAgent().getLocalName() + ": Failed to send REGISTER action");
                e.printStackTrace();
            }
        }
    }

    /**
     * One-shot behaviour that blocks until a reply to the registration request
     * arrives matching the conversation ID, language, and ontology.
     */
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

    /**
     * One-shot behaviour that handles the initial registration reply:
     *  - On AGREE: waits for final INFORM or FAILURE.
     *  - On REFUSE or NOT_UNDERSTOOD: logs and terminates the agent.
     */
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
                    log.warning(ANSI_YELLOW + getAgent().getLocalName() + ": Registration refused.");
                    // tribe controller leaves the system
                    log.info(ANSI_CYAN + getAgent().getLocalName() + ": Leaving the system.");
                    getAgent().doDelete();
                }
                case ACLMessage.NOT_UNDERSTOOD -> {
                    log.warning(ANSI_YELLOW + getAgent().getLocalName() + ": Registration request not understood.");
                    getAgent().doDelete();
                }
                default -> {
                    log.warning(ANSI_YELLOW + getAgent().getLocalName() + ": Unexpected response: " + initialReply.getPerformative());
                    getAgent().doDelete();
                }
            }
        }
    }

    /**
     * One-shot behaviour that processes the final registration reply:
     *  - On INFORM: confirms registration is complete.
     *  - On FAILURE: logs the error content and terminates the agent.
     */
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
                    log.warning(ANSI_YELLOW + getAgent().getLocalName() + ": Registration failed: " + finalReply.getContent());
                    getAgent().doDelete();
                }
                default -> {
                    log.warning(ANSI_YELLOW + getAgent().getLocalName() + ": Unexpected final reply: " + finalReply.getPerformative());
                    getAgent().doDelete();
                }
            }
        }
    }

    /**
     * One-shot behaviour that waits for an InformInitialResources message
     * and logs the tribe’s starting resources (wood, stone, gold, storage).
     */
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

                        // TODO: Store or pass values to strategy logic (only if we want to update logic more)

                    }
                } catch (Exception e) {
                    log.warning(ANSI_YELLOW + getAgent().getLocalName() + ": Failed to parse message content.");
                    e.printStackTrace();
                }
            }
        }
    }
}
