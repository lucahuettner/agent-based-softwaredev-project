package es.upm.emse.absd.team2.agents.platform.behaviours.buildingManager;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.concepts.Building;
import es.upm.emse.absd.team2.Team2Utils;
import es.upm.emse.absd.team2.ontology.OntologyTeam2;
import es.upm.emse.absd.team2.ontology.actions.RequestBuilding;
import jade.content.ContentElement;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.basic.Action;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.Behaviour;
import jade.core.behaviours.OneShotBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import lombok.extern.java.Log;

@Log
public class AskResourceAvailabilityBehaviour extends Behaviour {
    private final CheckConstructionPreconditionsBehaviour parent;
    private final Agent agent;
    private final ACLMessage originalRequest;
    private final String logPrefix;
    private boolean done = false;
    private String replyWith;
    private Building building;

    private enum Step { SENT_REQUEST, WAIT_REPLY }
    private Step step = Step.SENT_REQUEST;

    public AskResourceAvailabilityBehaviour(Agent agent, ACLMessage originalRequest, String logPrefix, CheckConstructionPreconditionsBehaviour parent) {
        this.agent = agent;
        this.originalRequest = originalRequest;
        this.logPrefix = logPrefix;
        this.parent = parent;
    }

    @Override
    public void onStart() {
        try {
            ContentElement ce = agent.getContentManager().extractContent(originalRequest);
            if (!(ce instanceof Action action && action.getAction() instanceof RequestBuilding rb)) {
                log.severe(logPrefix + "Invalid content in building request.");
                done = true;
                return;
            }

            building = rb.getBuilding();
            String unitID = rb.getUnitID();

            ResourceCost cost = Team2Utils.getBuildingCost(building.getType());

            AID accountant = Utils.searchDF(agent, Utils.TRIBE_ACCOUNTANT)[0];

            ACLMessage ask = new ACLMessage(ACLMessage.REQUEST);
            ask.addReceiver(accountant);
            ask.setConversationId("check-resources-simple");

            String content = String.format("unitID=%s;wood=%d;gold=%d;stone=%d",
                    unitID, cost.getWood(), cost.getGold(), cost.getStone());
            ask.setContent(content);

            replyWith = "check-resources-" + System.currentTimeMillis();
            ask.setReplyWith(replyWith);

            agent.send(ask);

            log.info(logPrefix + "Sent resource check to accountant for " + building.getType() + " for " + unitID + " " + content);

            step = Step.WAIT_REPLY;
        } catch (Exception e) {
            log.severe(logPrefix + "Failed to send resource check: " + e.getMessage());
            done = true;
        }
    }

    @Override
    public void action() {
        if (done) return;

        if (step == Step.WAIT_REPLY) {
            MessageTemplate mt = MessageTemplate.and(
                    MessageTemplate.MatchConversationId("check-resources-simple"),
                    MessageTemplate.MatchInReplyTo(replyWith)
            );

            ACLMessage msg = agent.receive(mt);
            if (msg != null) {
                String content = msg.getContent();

                if ("OK".equals(content)) {
                    log.info(logPrefix + "Accountant confirmed sufficient resources for " + building.getType());
                    // Proceed to next behaviour in the sequence
                } else if ("NOT_ENOUGH".equals(content)) {
                    log.warning(logPrefix + "Not enough resources to build " + building.getType());

                    ACLMessage reply = originalRequest.createReply();
                    reply.setPerformative(ACLMessage.FAILURE);
                    reply.setContent("Not enough resources");
                    agent.send(reply);
                    parent.setPreconditionsFailed(true); // <<< STOP SEQUENCE

                    // Maybe also stop sequence here or handle failure?
                } else {
                    log.warning(logPrefix + "Unexpected reply content from accountant: " + content);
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
