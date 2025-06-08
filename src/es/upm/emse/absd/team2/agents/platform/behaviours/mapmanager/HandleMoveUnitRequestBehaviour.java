package es.upm.emse.absd.team2.agents.platform.behaviours.mapmanager;

import es.upm.emse.absd.ontology.concepts.Coordinate;
import es.upm.emse.absd.ontology.concepts.Destination;
import es.upm.emse.absd.ontology.concepts.Direction;
import es.upm.emse.absd.team2.agents.platform.MapManager;
import es.upm.emse.absd.team2.ontology.actions.MoveUnit;
import jade.core.AID;
import jade.core.Agent;
import jade.content.ContentElement;
import jade.content.onto.basic.Action;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.proto.AchieveREResponder;
import lombok.extern.java.Log;

@Log
public class HandleMoveUnitRequestBehaviour extends AchieveREResponder {

    private final String LOG_PREFIX;

    public HandleMoveUnitRequestBehaviour(Agent agent, MessageTemplate mt, String logPrefix) {
        super(agent, mt);
        LOG_PREFIX = logPrefix;
    }

    @Override
    protected ACLMessage handleRequest(ACLMessage request) {
        try {
            ContentElement content = myAgent.getContentManager().extractContent(request);

            if (content instanceof Action action && action.getAction() instanceof MoveUnit moveUnit) {
                log.info(LOG_PREFIX + "MoveUnit request received for unit: " + moveUnit.getUnitId().getLocalName() +
                        " direction: " + moveUnit.getDirection().getDir());

                ACLMessage agree = request.createReply();
                agree.setPerformative(ACLMessage.AGREE);
                return agree;
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        log.severe(LOG_PREFIX + "Unhandled request: " + request);
        ACLMessage refuse = request.createReply();
        refuse.setPerformative(ACLMessage.REFUSE);
        refuse.setContent("Could not parse MoveUnit.");
        return refuse;
    }

    @Override
    protected ACLMessage prepareResultNotification(ACLMessage request, ACLMessage response) {
        try {
            ContentElement content = myAgent.getContentManager().extractContent(request);
            if (content instanceof Action action && action.getAction() instanceof MoveUnit moveUnit) {

                AID unitID = moveUnit.getUnitId();
                Coordinate position = moveUnit.getPosition();
                Direction direction = moveUnit.getDirection();

                Coordinate newCoord = ((MapManager) myAgent).moveUnit(unitID, position, direction);
                log.info(LOG_PREFIX + "Unit " + unitID.getLocalName() +  " moved to new coordinate: " + newCoord
                        + "from position: " + position + " in direction: " + direction.getDir());

                Destination destination = new Destination();
                destination.setNewDest(newCoord);

                ACLMessage inform = request.createReply();
                inform.setPerformative(ACLMessage.INFORM);
                myAgent.getContentManager().fillContent(inform, new Action(request.getSender(), destination));
                return inform;
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        log.severe(LOG_PREFIX + "Move Unit request failed: " + request.getContent());
        ACLMessage failure = request.createReply();
        failure.setPerformative(ACLMessage.FAILURE);
        failure.setContent("Could not move unit.");
        return failure;
    }
}
