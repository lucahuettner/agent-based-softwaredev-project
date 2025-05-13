package es.upm.emse.absd.team2.helpers;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.actions.ChangePhase;
import es.upm.emse.absd.ontology.concepts.NewPhase;
import jade.content.ContentElement;
import jade.content.lang.Codec;
import jade.content.onto.Ontology;
import jade.core.Agent;
import jade.core.AID;
import jade.lang.acl.ACLMessage;
import jade.content.onto.basic.Action;
import jade.proto.SubscriptionInitiator;
import lombok.extern.java.Log;

import java.util.function.Consumer;

@Log
public class PhaseSubscriptionHelper {

    public static AID subscribeToPhaseManager(Agent agent, Ontology ontologyWOA, Codec codec, String logPrefix, Consumer<Integer> onPhaseChanged) {
        AID[] phaseManagers = Utils.searchDF(agent, "PhaseManager");

        if (phaseManagers != null && phaseManagers.length > 0) {
            log.info(logPrefix + "PhaseManager found.");
            AID phaManager = phaseManagers[0];

            ChangePhase changePhase = new ChangePhase();
            ACLMessage subscribe = new ACLMessage(ACLMessage.SUBSCRIBE);
            subscribe.addReceiver(phaManager);
            subscribe.setLanguage(codec.getName());
            subscribe.setOntology(ontologyWOA.getName());
            subscribe.setProtocol(jade.domain.FIPANames.InteractionProtocol.FIPA_SUBSCRIBE);
            subscribe.setConversationId(Utils.CHANGE_PHASE_SUBSCRIBE);

            try {
                agent.getContentManager().fillContent(subscribe, new Action(phaManager, changePhase));

                agent.addBehaviour(new PhaseChangeSubscriber(agent, subscribe, logPrefix, onPhaseChanged));

                log.info(logPrefix + "Subscription request sent to PhaseManager.");
                return phaManager;
            } catch (Exception e) {
                log.severe(logPrefix + "Error during subscription:");
                e.printStackTrace();
            }
        } else {
            log.severe(logPrefix + "No PhaseManager found.");
        }
        return null;
    }

    private static class PhaseChangeSubscriber extends SubscriptionInitiator {

        private final String logPrefix;
        private final Consumer<Integer> onPhaseChanged;

        public PhaseChangeSubscriber(Agent agent, ACLMessage subscribeMsg, String logPrefix, Consumer<Integer> onPhaseChanged) {
            super(agent, subscribeMsg);
            this.logPrefix = logPrefix;
            this.onPhaseChanged = onPhaseChanged;
        }

        @Override
        protected void handleAgree(ACLMessage agree) {
            log.info(logPrefix + "Phase subscription agreed by " + agree.getSender().getLocalName());
        }

        @Override
        protected void handleRefuse(ACLMessage refuse) {
            log.severe(logPrefix + "Phase subscription refused: " + refuse.getContent());
            myAgent.doDelete();
        }

        @Override
        protected void handleInform(ACLMessage inform) {
            try {
                ContentElement content = myAgent.getContentManager().extractContent(inform);
                if (content instanceof Action action && action.getAction() instanceof NewPhase newPhase) {
                    int phaseValue = newPhase.getPhase();

                    if (onPhaseChanged != null) {
                        onPhaseChanged.accept(phaseValue);
                    }
                } else {
                    log.warning(logPrefix + "Received INFORM not containing a NewPhase.");
                }
            } catch (Exception e) {
                log.severe(logPrefix + "Failed to handle phase INFORM");
                e.printStackTrace();
            }
        }

        @Override
        protected void handleFailure(ACLMessage failure) {
            log.severe(logPrefix + "Phase subscription FAILED: " + failure.getSender().getLocalName());
            myAgent.doDelete();
        }
    }
}