package es.upm.emse.absd.team2.agents.platform.behaviours.unitmanager;

import es.upm.emse.absd.ontology.actions.Move;
import es.upm.emse.absd.ontology.concepts.Coordinate;
import es.upm.emse.absd.ontology.concepts.Direction;
import es.upm.emse.absd.team2.agents.platform.UnitManager;
import es.upm.emse.absd.team2.agents.platform.behaviours.MovementTimerBehaviour;
import jade.content.lang.Codec;
import jade.content.onto.Ontology;
import jade.core.AID;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.proto.AchieveREResponder;
import jade.content.ContentElement;
import jade.content.onto.basic.Action;
import lombok.Getter;
import lombok.extern.java.Log;

import java.util.Map;

//TODO(TOM) Outdated and should be deleted
@Log
public class HandleMoveRequestFromController extends AchieveREResponder {

    private final UnitManager unitManager;
    private final long moveDurationMs;
    private final String LOG_PREFIX;
    private final Codec codec;
    private final Ontology ontology;
    private final Map<String, ACLMessage> requestMap;

    @Getter
    private final AID mapManagerAID;

    public HandleMoveRequestFromController(UnitManager unitManager,
                                           MessageTemplate template,
                                           long moveDurationMs,
                                           String logPrefix,
                                           Codec codec,
                                           Ontology ontology,
                                           Map<String, ACLMessage> requestMap,
                                           AID mapManagerAID){
        super(unitManager, template);
        this.unitManager = unitManager;
        this.moveDurationMs = moveDurationMs;
        this.LOG_PREFIX = logPrefix;
        this.codec = codec;
        this.ontology = ontology;
        this.requestMap = requestMap;
        this.mapManagerAID = mapManagerAID;
    }

    @Override
    protected ACLMessage handleRequest(ACLMessage request) {
        try {
            ContentElement content = unitManager.getContentManager().extractContent(request);

            if (!(content instanceof Action action) || !(action.getAction() instanceof Move move)) {
                log.severe(LOG_PREFIX + "Received invalid move request." + request);
                return createReply(request, ACLMessage.NOT_UNDERSTOOD);
            }

            Direction direction = move.getDest();
            Coordinate position = unitManager.getUnitPosition(request.getSender());
            AID unitID = request.getSender();

            // Blocked?
            if (unitManager.isUnitBlocked(unitID)) {
                ACLMessage refuse = createReply(request, ACLMessage.REFUSE);
                refuse.setContent("Unit is currently blocked.");
                log.info(LOG_PREFIX + "Refused move from " + unitID.getLocalName());
                return refuse;
            }

            // Start movement timer
            unitManager.addBehaviour(new MovementTimerBehaviour(unitManager, unitID, position, direction, request,
                    moveDurationMs, LOG_PREFIX, codec, ontology, requestMap, mapManagerAID));

            log.info(LOG_PREFIX + "Accepted move request from " + unitID.getLocalName());
            return createReply(request, ACLMessage.AGREE);

        } catch (Exception e) {
            e.printStackTrace();
            return createReply(request, ACLMessage.NOT_UNDERSTOOD);
        }
    }

    @Override
    protected ACLMessage prepareResultNotification(ACLMessage request, ACLMessage response) {
        // Timer will handle final INFORM/FAILURE
        return null;
    }

    private ACLMessage createReply(ACLMessage request, int performative) {
        ACLMessage reply = request.createReply();
        reply.setPerformative(performative);
        return reply;
    }
}
