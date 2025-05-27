package es.upm.emse.absd.team2.agents.platform.behaviours.buildingManager;
import es.upm.emse.absd.ontology.concepts.Building;
import jade.core.Agent;
import jade.core.behaviours.Behaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import lombok.extern.java.Log;

@Log
public class HandleAccountantReplyBehaviour extends Behaviour {
    private final Agent agent;
    private final ACLMessage originalRequest;
    private final Building building;
    private final String logPrefix;
    private final String replyWith;  // Unique ID to correlate request/reply
    private boolean done = false;

    public HandleAccountantReplyBehaviour(Agent agent, ACLMessage originalRequest, Building building, String logPrefix, String replyWith) {
        this.agent = agent;
        this.originalRequest = originalRequest;
        this.building = building;
        this.logPrefix = logPrefix;
        this.replyWith = replyWith;
    }

    @Override
    public void action() {
        MessageTemplate mt = MessageTemplate.and(
                MessageTemplate.MatchConversationId("check-resources-simple"),
                MessageTemplate.MatchInReplyTo(replyWith)
        );

        ACLMessage msg = agent.receive(mt);

        if (msg != null) {
            String content = msg.getContent(); // Expecting "OK" or "NOT_ENOUGH"

            if ("OK".equals(content)) {
                log.info(logPrefix + "Accountant confirmed sufficient resources for " + building.getType());

                // TODO: Trigger next behaviour here if needed
            } else if ("NOT_ENOUGH".equals(content)) {
                log.warning(logPrefix + "Not enough resources to build " + building.getType());

                ACLMessage reply = originalRequest.createReply();
                reply.setPerformative(ACLMessage.REFUSE);
                reply.setContent("Not enough resources");
                agent.send(reply);
            } else {
                log.warning(logPrefix + "Unexpected reply content from accountant: " + content);
            }

            done = true; // Mark behaviour done after processing one reply
        } else {
            block();
        }
    }

    @Override
    public boolean done() {
        return done;
    }
}
