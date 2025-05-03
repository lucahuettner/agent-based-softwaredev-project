package es.upm.emse.absd.team2.agents.platform.behaviours;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.actions.Move;
import es.upm.emse.absd.ontology.concepts.Direction;
import es.upm.emse.absd.team2.Team2Utils;
import es.upm.emse.absd.team2.agents.platform.UnitManager;
import jade.core.AID;
import jade.content.ContentElement;
import jade.content.onto.basic.Action;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.proto.AchieveREResponder;
import lombok.extern.java.Log;

@Log
public class HandleMoveRequestBehaviour extends AchieveREResponder {

    private final UnitManager unitManager; // Reference to your main agent class
    private final String LOG_PREFIX;

    public HandleMoveRequestBehaviour(UnitManager agent, MessageTemplate template, String logPrefix) {
        super(agent, template);
        this.unitManager = agent;
        LOG_PREFIX = logPrefix;
    }

    @Override
    protected ACLMessage handleRequest(ACLMessage request) {
        try {
            ContentElement content = unitManager.getContentManager().extractContent(request);

            if (!(content instanceof Action action)) {
                log.severe(LOG_PREFIX + "Request not understood: Not an Action.");
                return createNotUnderstood(request);
            }

            Object act = action.getAction();

            if (!(act instanceof Move move)) {
                log.severe(LOG_PREFIX + "Request not understood: Not a Move action.");
                return createNotUnderstood(request);
            }

            Direction direction = move.getDest();
            final AID unitID = request.getSender();
            final String unitName = unitID.getLocalName();

            if (unitManager.isUnitBlocked(unitID)) {
                ACLMessage refuse = request.createReply();
                refuse.setPerformative(ACLMessage.REFUSE);
                refuse.setContent("Unit is blocked.");
                log.info(LOG_PREFIX + "Movement refused: Unit " + unitName + " is blocked.");
                return refuse;
            } else {
                ACLMessage agree = request.createReply();
                agree.setPerformative(ACLMessage.AGREE);
                log.info(LOG_PREFIX + "Movement agreed for Unit " + unitName);

                // TODO(Luca): Start movement
                int moveDuration = Integer.parseInt(Utils.getConfigProperty("duration_movement"));
                int moveDurationMs = Team2Utils.convertToMs(moveDuration);
                unitManager.addBehaviour(
                        new MovementTimerBehaviour(unitManager, unitID, direction, request, moveDurationMs, LOG_PREFIX)
                );

                return agree;
            }

        } catch (Exception e) {
            log.severe(LOG_PREFIX + "Exception while handling move request: " + e);
            e.printStackTrace();
            return createNotUnderstood(request);
        }
    }

    @Override
    protected ACLMessage prepareResultNotification(ACLMessage request, ACLMessage response) {
        // Don't send anything immediately.
        return null;
    }

    private ACLMessage createNotUnderstood(ACLMessage request) {
        ACLMessage reply = request.createReply();
        reply.setPerformative(ACLMessage.NOT_UNDERSTOOD);
        return reply;
    }
}
