package es.upm.emse.absd.team2.agents.platform.behaviours;

import es.upm.emse.absd.ontology.concepts.Coordinate;
import es.upm.emse.absd.ontology.concepts.Direction;
import es.upm.emse.absd.team2.agents.platform.UnitManager;
import es.upm.emse.absd.team2.agents.platform.behaviours.unitmanager.RequestMapMoveBehaviour;
import es.upm.emse.absd.team2.ontology.actions.MoveUnit;
import jade.content.lang.Codec;
import jade.content.onto.Ontology;
import jade.content.onto.basic.Action;
import jade.core.AID;
import jade.lang.acl.ACLMessage;

import jade.core.behaviours.WakerBehaviour;
import lombok.extern.java.Log;

import java.util.Map;
import java.util.UUID;

@Log
public class MovementTimerBehaviour extends WakerBehaviour {

    private final String LOG_PREFIX;

    private final UnitManager unitManager;
    private final AID unitID;
    private final ACLMessage originalRequest;
    private final Coordinate position;
    private final Direction direction;
    private final Codec codec;
    private final Ontology ontology;
    private final Map<String, ACLMessage> requestMap;
    private final AID mapManagerAID;

    public MovementTimerBehaviour(UnitManager agent,
                                  AID unitID,
                                  Coordinate position,
                                  Direction direction,
                                  ACLMessage originalRequest,
                                  long moveDurationMs,
                                  String logPrefix,
                                  Codec codec,
                                  Ontology ontology,
                                  Map<String, ACLMessage> requestMap,
                                  AID mapManagerAID
    ) {
        super(agent, moveDurationMs);
        this.unitManager = agent;
        this.unitID = unitID;
        this.position = position;
        this.direction = direction;
        this.originalRequest = originalRequest;
        this.LOG_PREFIX = logPrefix;
        this.codec = codec;
        this.ontology = ontology;
        this.requestMap = requestMap;
        this.mapManagerAID = mapManagerAID;
    }

    @Override
    public void onStart() {
        super.onStart();
        log.info(LOG_PREFIX + "Starting move timer for unit " + unitID.getLocalName());
        unitManager.blockUnit(unitID);
    }

    @Override
    protected void onWake() {
        log.info(LOG_PREFIX + "Movement timer expired for unit " + unitID.getLocalName());

        if (!unitManager.isMatchOngoing()) {
            // Match ended — send FAILURE to controller
            ACLMessage failure = originalRequest.createReply();
            failure.setPerformative(ACLMessage.FAILURE);
            failure.setContent("Match is over. Cannot complete movement.");
            myAgent.send(failure);
            unitManager.unblockUnit(unitID);
            log.warning(LOG_PREFIX + "Move aborted — match over.");
            return;
        }

        try {
            unitManager.unblockUnit(unitID);

            MoveUnit moveUnit = new MoveUnit();
            moveUnit.setUnitId(unitID);
            moveUnit.setPosition(position);
            moveUnit.setDirection(direction);

            ACLMessage request = new ACLMessage(ACLMessage.REQUEST);
            request.addReceiver(mapManagerAID);
            request.setOntology(ontology.getName());
            request.setLanguage(codec.getName());

            String convId = "map-move-" + UUID.randomUUID();
            request.setConversationId(convId);

            unitManager.getContentManager().fillContent(request, new Action(mapManagerAID, moveUnit));

            // Store the controller's request for later reply
            requestMap.put(convId, originalRequest);
            //log.info(LOG_PREFIX + "Conversation ID: " + convId + " for unit " + unitID.getLocalName());

            // Send move request to MapManager
            unitManager.addBehaviour(new RequestMapMoveBehaviour(
                    unitManager,
                    request,
                    requestMap,
                    ontology,
                    codec,
                    LOG_PREFIX
            ));

            log.info(LOG_PREFIX + "Movement forwarded to MapManager for unit " + unitID.getLocalName());

        } catch (Exception e) {
            log.severe(LOG_PREFIX + "Error sending MapManager move request: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
