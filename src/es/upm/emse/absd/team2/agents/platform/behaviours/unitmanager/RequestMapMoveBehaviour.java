package es.upm.emse.absd.team2.agents.platform.behaviours.unitmanager;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.concepts.Destination;
import es.upm.emse.absd.team2.agents.platform.UnitManager;
import jade.content.lang.Codec;
import jade.content.onto.Ontology;
import jade.core.Agent;
import jade.lang.acl.ACLMessage;
import jade.proto.AchieveREInitiator;
import jade.content.onto.basic.Action;
import jade.content.ContentElement;
import lombok.extern.java.Log;

import java.util.Map;

@Log
public class RequestMapMoveBehaviour extends AchieveREInitiator {

    private final Ontology ontology;
    private final Codec codec;
    private final ACLMessage originalRequest;
    private final String LOG_PREFIX;
    private final UnitManager unitManager;

    public RequestMapMoveBehaviour(Agent agent,
                                   ACLMessage request,
                                   ACLMessage originalRequest,
                                   Ontology ontology,
                                   Codec codec,
                                   String logPrefix
    ) {
        super(agent, request);
        this.ontology = ontology;
        this.codec = codec;
        this.LOG_PREFIX = logPrefix;
        this.unitManager = (UnitManager) agent;
        this.originalRequest = originalRequest;
    }

    @Override
    protected void handleInform(ACLMessage inform) {
        try {

            ContentElement ce = myAgent.getContentManager().extractContent(inform);
            if (ce instanceof Action action && action.getAction() instanceof Destination destination) {
                log.info(LOG_PREFIX + "Received Destination for " + originalRequest.getSender().getLocalName() + " from MapManager. Forwarding to controller.");

                //Save unit postition in the unit manager
                unitManager.setUnitPosition(originalRequest.getSender(), destination.getNewDest());

                ACLMessage reply = originalRequest.createReply();
                reply.setPerformative(ACLMessage.INFORM);
                myAgent.getContentManager().fillContent(reply, new Action(originalRequest.getSender(), destination));
                myAgent.send(reply);
            } else {
                log.warning(LOG_PREFIX + "Unexpected INFORM content.");
            }

        } catch (Exception e) {
            log.severe(LOG_PREFIX + "Failed to handle MapManager INFORM: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @Override
    protected void handleFailure(ACLMessage failure) {
        handleError(failure, ACLMessage.FAILURE, "Failure from MapManager");
    }

    @Override
    protected void handleRefuse(ACLMessage refuse) {
        handleError(refuse, ACLMessage.REFUSE, "Refusal from MapManager");
    }

    private void handleError(ACLMessage msg, int performative, String fallbackMsg) {
        try {
            ACLMessage errorReply = originalRequest.createReply();
            errorReply.setPerformative(performative);
            errorReply.setContent(msg.getContent() != null ? msg.getContent() : fallbackMsg);
            myAgent.send(errorReply);
        } catch (Exception e) {
            log.severe(LOG_PREFIX + "Error forwarding failure/refuse: " + e.getMessage());
        }
    }
}
