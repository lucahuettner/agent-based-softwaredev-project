package es.upm.emse.absd.team2.agents.platform.behaviours.buildingManager;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.concepts.Building;
import es.upm.emse.absd.ontology.concepts.Coordinate;
import es.upm.emse.absd.team2.ontology.actions.RequestBuilding;
import jade.content.ContentElement;
import jade.content.onto.basic.Action;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.Behaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import lombok.extern.java.Log;

@Log
public class AskMapStatusBehaviour extends Behaviour {
    private final Agent agent;
    private final ACLMessage originalRequest;
    private final String logPrefix;
    private boolean done = false;
    private String replyWith;
    private Building building;
    private Coordinate location;

    private enum Step { SEND_REQUEST, WAIT_REPLY }
    private Step step = Step.SEND_REQUEST;

    private final CheckConstructionPreconditionsBehaviour parent;

    public AskMapStatusBehaviour(Agent agent, ACLMessage request, String logPrefix, CheckConstructionPreconditionsBehaviour parent) {
        this.agent = agent;
        this.originalRequest = request;
        this.logPrefix = logPrefix;
        this.parent = parent;
    }


    @Override
    public void onStart() {
        if (parent.isPreconditionsFailed()) {
            log.warning(logPrefix + "Skipping map check because preconditions failed.");
            done = true;
            return;
        }
        try {
            ContentElement ce = agent.getContentManager().extractContent(originalRequest);
            if (!(ce instanceof Action action && action.getAction() instanceof RequestBuilding rb)) {
                log.severe(logPrefix + "Invalid content in building request.");
                done = true;
                return;
            }

            building = rb.getBuilding();
            location = rb.getPosition();

            AID mapManager = Utils.searchDF(agent, Utils.MAP_MANAGER)[0];

            ACLMessage ask = new ACLMessage(ACLMessage.REQUEST);
            ask.addReceiver(mapManager);
            ask.setConversationId("check-map-simple");

            replyWith = "map-check-" + System.currentTimeMillis();
            ask.setReplyWith(replyWith);

            String content = String.format("x=%d;y=%d;building=%s;unitId=%s",
                    location.getXValue(), location.getYValue(), building.getType(), rb.getUnitID());

            ask.setContent(content);

            agent.send(ask);
            log.info(logPrefix + "Sent map status check to MapManager: " + content);

            step = Step.WAIT_REPLY;
        } catch (Exception e) {
            log.severe(logPrefix + "Failed to send map check: " + e.getMessage());
            done = true;
        }
    }

    @Override
    public void action() {
        if (done) return;

        if (step == Step.WAIT_REPLY) {
            MessageTemplate mt = MessageTemplate.and(
                    MessageTemplate.MatchConversationId("check-map-simple"),
                    MessageTemplate.MatchInReplyTo(replyWith)
            );

            ACLMessage msg = agent.receive(mt);
            if (msg != null) {
                String content = msg.getContent();

                if ("OK".equals(content)) {
                    log.info(logPrefix + "test MapManager confirmed building space for " + building + "is available at " + location);
                } else if ("NOT_AVAILABLE".equals(content)) {
                    log.warning(logPrefix + "MapManager reported location unavailable for " + building +": " + location);

                    ACLMessage reply = originalRequest.createReply();
                    reply.setPerformative(ACLMessage.REFUSE);
                    reply.setContent("Map location not available");
                    agent.send(reply);

                    parent.setPreconditionsFailed(true);
                } else {
                    log.warning(logPrefix + "Unexpected reply from MapManager: " + content);
                }

                done = true;
            } else {
                block();
            }
        }
    }

    @Override
    public boolean done() {
        return done;
    }
}
