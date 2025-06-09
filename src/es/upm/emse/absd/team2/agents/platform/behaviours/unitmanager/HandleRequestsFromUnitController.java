package es.upm.emse.absd.team2.agents.platform.behaviours.unitmanager;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.actions.CollectResource;
import es.upm.emse.absd.ontology.actions.ConstructBuilding;
import es.upm.emse.absd.ontology.actions.CreateUnit;
import es.upm.emse.absd.ontology.actions.Move;
import es.upm.emse.absd.ontology.concepts.Coordinate;
import es.upm.emse.absd.ontology.concepts.Direction;
import es.upm.emse.absd.team2.Team2Utils;
import es.upm.emse.absd.team2.agents.platform.UnitManager;
import es.upm.emse.absd.team2.agents.platform.behaviours.MovementTimerBehaviour;
import es.upm.emse.absd.team2.ontology.OntologyTeam2;
import es.upm.emse.absd.team2.ontology.actions.RequestBuilding;
import es.upm.emse.absd.team2.ontology.actions.RequestTribeResourceAmount;
import es.upm.emse.absd.team2.ontology.actions.ResourceRequest;
import es.upm.emse.absd.team2.ontology.actions.TownHallRequest;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.OntologyException;
import jade.content.onto.basic.Action;
import jade.core.AID;
import jade.core.behaviours.Behaviour;
import jade.core.behaviours.CyclicBehaviour;
import jade.core.behaviours.OneShotBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import lombok.extern.java.Log;

import java.util.Map;
import java.util.Optional;

import static jade.lang.acl.MessageTemplate.MatchPerformative;

@Log
public class HandleRequestsFromUnitController extends CyclicBehaviour {
    private final UnitManager unitManager;

    private final Codec codec = new SLCodec();
    private final Ontology ontologyWOA = OntologyWOA.getInstance();
    private final Ontology ontologyTeam2 = OntologyTeam2.getInstance();
    private static final String LOG_PREFIX = UnitManager.getLOG_PREFIX();

    public HandleRequestsFromUnitController(UnitManager unitManager) {
        super();
        this.unitManager = unitManager;
    }

    MessageTemplate mt = MessageTemplate.and(
            MatchPerformative(ACLMessage.REQUEST),
            MessageTemplate.MatchOntology(ontologyWOA.getName())
    );

    @Override
    public void action() {
        ACLMessage msg = unitManager.receive(mt);

        //TODO use createReply but without causing NPE
        ACLMessage responseToUnitController = new ACLMessage();
        if (msg == null) {
            block();
            return;
        }

        try {
            Action action = (Action) unitManager.getContentManager().extractContent(msg);

            //TODO Replace with MOVE, BUILD, CREATE_UNIT etc
            if (msg.getConversationId().equals(Utils.COLLECT)) {
                handleResource(responseToUnitController, msg);
            }
            else if (msg.getConversationId().equals(Utils.MOVE)) {
                Move move = (Move) action.getAction();
                handleMove(move, msg);
            } else if (msg.getConversationId().equals(Utils.BUILD)) {
                ConstructBuilding constructBuilding = (ConstructBuilding) action.getAction();
                handleConstructBuilding(constructBuilding, msg);
            } else if (msg.getConversationId().equals(Utils.UNIT_CREATION)) {
                handleUnitCreation(msg);
            }

            else {
                    log.severe(LOG_PREFIX + "Received invalid request." + msg);
                    unitManager.send(createReply(msg, ACLMessage.NOT_UNDERSTOOD));
            }
        } catch (Exception e) {
            e.printStackTrace();
            unitManager.send(createReply(msg, ACLMessage.NOT_UNDERSTOOD));
        }

    }

    private void handleUnitCreation(ACLMessage msg) {
        ACLMessage reply;
        AID unitAID = msg.getSender();
        Coordinate position = unitManager.getUnitPosition(unitAID);

        // Blocked?
        if (unitManager.isUnitBlocked(unitAID)) {
            ACLMessage refuse = createReply(msg, ACLMessage.REFUSE);
            refuse.setConversationId(Utils.UNIT_CREATION);
            refuse.setContent("Unit is currently blocked.");
            log.info(LOG_PREFIX + "Refused move from " + unitAID.getLocalName());

            unitManager.send(refuse);
            return;
        }

        //ask map manager whether cell has a town hall
        try {
            //TODO make this method not return true
            checkConditionsForCreation(position, unitAID, msg);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private boolean checkConditionsForCreation(Coordinate position, AID unitAID, ACLMessage rootMsg) throws OntologyException, Codec.CodecException {
        var mapManager = unitManager.getMapManagerAID();
        var tribeAccountant = unitManager.getTribeAccountantAID();

        Optional<String> keyContainingAID = unitManager.getTribeUnits().entrySet().stream()
                .filter(entry -> entry.getValue().contains(unitAID)) // Checks if the list contains the AID
                .map(Map.Entry::getKey)
                .findFirst();

        unitManager.addBehaviour(new HandleParallelUnitConditions(unitManager, unitAID, rootMsg, position, keyContainingAID.orElse(null)));


        ACLMessage townHallMsg = new ACLMessage(ACLMessage.REQUEST);
        townHallMsg.addReceiver(mapManager);
        townHallMsg.setOntology(ontologyTeam2.getName());

        TownHallRequest townHallRequest = new TownHallRequest();
        townHallRequest.setUnit(unitAID);
        townHallRequest.setPosition(position);


        String tribeName = "";

        if (keyContainingAID.isPresent()) {
            tribeName = keyContainingAID.get();
            townHallRequest.setTribeName(tribeName);
        } else {
            log.warning(LOG_PREFIX + "Could not find corresponding tribe to unit: " + unitAID.getLocalName());
        }

        //TODO get position of current unit
        townHallRequest.setUnit(unitManager.getAID());
        townHallMsg.setLanguage(codec.getName());
        townHallMsg.setConversationId("town-hall-request");
        unitManager.getContentManager().fillContent(townHallMsg, new Action(mapManager, townHallRequest));

        unitManager.send(townHallMsg);

        // request to tribe accountant
        ACLMessage resourceRequest = new ACLMessage(ACLMessage.REQUEST);
        resourceRequest.setOntology(ontologyTeam2.getName());
        resourceRequest.setLanguage(codec.getName());
        resourceRequest.addReceiver(Utils.searchDF(myAgent, Utils.TRIBE_ACCOUNTANT)[0]);
        resourceRequest.setConversationId("tribe-resource-amount-request");
        RequestTribeResourceAmount requestTribeResourceAmount = new RequestTribeResourceAmount();
        requestTribeResourceAmount.setTribeName(tribeName);
        unitManager.getContentManager().fillContent(resourceRequest, new Action(tribeAccountant, requestTribeResourceAmount));
        unitManager.send(resourceRequest);

        return true;
    }

    private void handleConstructBuilding(ConstructBuilding constructBuilding, ACLMessage msg) {
        AID unitAID = msg.getSender();

        if (unitManager.isUnitBlocked(unitAID)) {
            ACLMessage refuse = createReply(msg, ACLMessage.REFUSE);
            refuse.setConversationId(Utils.BUILD);
            refuse.setContent("Unit is currently blocked.");
            log.info(LOG_PREFIX + "Refused building request from " + unitAID.getLocalName());
            unitManager.send(refuse);
            return;
        }

        log.info(LOG_PREFIX + "Received construct building from: " + msg.getSender().getLocalName());

        try {
            RequestBuilding requestBuilding = new RequestBuilding();
            requestBuilding.setBuilding(constructBuilding.getBuilding());
            requestBuilding.setPosition(unitManager.getUnitPosition(unitAID));
            requestBuilding.setUnitID(unitAID.getLocalName());


            ACLMessage request = new ACLMessage(ACLMessage.REQUEST);
            request.setConversationId(Utils.BUILD);
            request.setLanguage(codec.getName());
            request.setOntology(ontologyTeam2.getName());
            request.addReceiver(unitManager.getBuildingManagerAID());
            unitManager.getContentManager().fillContent(request, new Action(unitManager.getBuildingManagerAID(), requestBuilding));

            unitManager.addBehaviour(new ForwardConstructBuildingBehaviour(unitManager, request, LOG_PREFIX, unitAID, unitManager, msg));
        } catch (Exception e) {
            log.severe(LOG_PREFIX + "Error forwarding UnitController build request: " + e.getMessage());
            e.printStackTrace();
        }

        ACLMessage reply = createReply(msg, ACLMessage.AGREE);
        reply.setConversationId(Utils.BUILD);
        unitManager.send(reply);
    }

    private void handleMove(Move move, ACLMessage msg) {
        ACLMessage reply;
        Direction direction = move.getDest();
        AID unitAID = msg.getSender();
        Coordinate position = unitManager.getUnitPosition(unitAID);

        // Blocked?
        if (unitManager.isUnitBlocked(unitAID)) {
            ACLMessage refuse = createReply(msg, ACLMessage.REFUSE);
            refuse.setContent("Unit is currently blocked.");
            log.info(LOG_PREFIX + "Refused move from " + unitAID.getLocalName());
            refuse.setConversationId(Utils.MOVE);

            unitManager.send(refuse);
            return;
        }

        // Start movement timer
        unitManager.addBehaviour(new MovementTimerBehaviour(unitManager, unitAID, position, direction, msg,
                Team2Utils.convertToMs(Integer.parseInt(Utils.getConfigProperty("duration_movement"))),
                LOG_PREFIX, codec, ontologyTeam2, unitManager.getMapManagerAID()));

        log.info(LOG_PREFIX + "Accepted move request from " + unitAID.getLocalName());

        reply = createReply(msg, ACLMessage.AGREE);
        reply.setConversationId(Utils.MOVE);
        unitManager.send(reply);
    }

    //TODO(Tom)
    // what happens with responseToUnitController - necessary?
    private void handleResource(ACLMessage responseToUnitController, ACLMessage msg) {
        responseToUnitController.addReceiver(msg.getSender());
        responseToUnitController.setConversationId(Utils.COLLECT);
        if(unitManager.isUnitBlocked(msg.getSender())) {
            //REFUSE
            responseToUnitController.setPerformative(ACLMessage.REFUSE);
            responseToUnitController.setContent("Unit is currently blocked.");
            responseToUnitController.setOntology(ontologyWOA.getName());

            responseToUnitController.setLanguage(codec.getName());

            unitManager.send(responseToUnitController);

        } else {
            unitManager.blockUnit(msg.getSender());

            ACLMessage reply = createReply(msg, ACLMessage.AGREE);
            unitManager.send(reply);

            // Send ResourceRequest instead of AllocateUnit --> also includes unitName
            ResourceRequest resourceRequest = new ResourceRequest();

            resourceRequest.setPosition(unitManager.getUnitPositions().get(msg.getSender().getLocalName()));
            resourceRequest.setUnit(msg.getSender());

            exploitFromResourceManager(resourceRequest);
        }
    }

    private ACLMessage createReply(ACLMessage request, int performative) {
        ACLMessage reply = request.createReply();
        reply.setPerformative(performative);

        return reply;
    }

    private void exploitFromResourceManager(ResourceRequest resourceRequest) {
        AID[] resourceManagers = Utils.searchDF(unitManager, Utils.RESOURCE_MANAGER);
        if (resourceManagers != null && resourceManagers.length > 0) {
            AID resourceManager = resourceManagers[0];

            ACLMessage msg = new ACLMessage(ACLMessage.INFORM);
            msg.addReceiver(resourceManager);
            msg.setLanguage(codec.getName());
            msg.setOntology(ontologyTeam2.getName());
            msg.setConversationId("forward-resource-request-to-rm");

            try {
                unitManager.getContentManager().fillContent(msg, new Action(resourceManager, resourceRequest));
                unitManager.send(msg);
                log.info(LOG_PREFIX + "Request Resource Collection forwarded to Resource Manager");

                // Wait for the Resource Manager's reply
                unitManager.addBehaviour(new HandleResourceManagerReply(resourceRequest));  // Pass resourceRequest to handle in reply
            } catch (Exception e) {
                log.severe(LOG_PREFIX + "Failed to forward resource request message to Resource Manager: " + e.getMessage());
            }
        }
    }

    private class HandleResourceManagerReply extends OneShotBehaviour {

        private ResourceRequest resourceRequest;

        public HandleResourceManagerReply(ResourceRequest resourceRequest) {
            this.resourceRequest = resourceRequest;
        }

        @Override
        public void action() {
            // Nachricht empfangen
            ACLMessage reply = unitManager.blockingReceive(MessageTemplate.MatchConversationId("forward-resource-request-to-um"));

            if (reply != null) {
                try {

                    ACLMessage notifyUnit = new ACLMessage();
                    notifyUnit.addReceiver(resourceRequest.getUnit()); // UnitController's AID
                    notifyUnit.setLanguage(codec.getName());
                    notifyUnit.setOntology(ontologyWOA.getName());
                    notifyUnit.setConversationId(Utils.COLLECT);


                    if (reply.getPerformative() == ACLMessage.INFORM) {
                        // successful resource collection
                        log.info(LOG_PREFIX + "Resource extraction successful for unit: " + resourceRequest.getUnit().getLocalName());

                        //Unblocking the unit
                        unitManager.unblockUnit(resourceRequest.getUnit());
                        notifyUnit.setPerformative(ACLMessage.INFORM);

                        unitManager.send(notifyUnit);

                    } else if (reply.getPerformative() == ACLMessage.REFUSE) {
                        // failed resource collection
                        log.warning(LOG_PREFIX + "Resource extraction failed for unit: " + resourceRequest.getUnit().getLocalName());

                        //Unblocking the unit
                        unitManager.unblockUnit(resourceRequest.getUnit());

                        notifyUnit.setPerformative(ACLMessage.REFUSE);

                        unitManager.send(notifyUnit);
                    } else if (reply.getPerformative() == ACLMessage.FAILURE) {
                        log.warning(LOG_PREFIX + "Resource Extraction failed. Cell has no resource: " + resourceRequest.getUnit().getLocalName());
                        unitManager.unblockUnit(resourceRequest.getUnit());
                        notifyUnit.setPerformative(ACLMessage.FAILURE);
                        unitManager.send(notifyUnit);
                    }
                } catch (Exception e) {
                    log.severe(LOG_PREFIX + "Error handling Resource Manager reply: " + e.getMessage());
                }
            } else {
                block();
            }
        }
    }

}

