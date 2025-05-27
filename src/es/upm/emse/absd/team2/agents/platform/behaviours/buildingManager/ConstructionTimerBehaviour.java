package es.upm.emse.absd.team2.agents.platform.behaviours.buildingManager;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.concepts.Building;
import es.upm.emse.absd.ontology.concepts.Coordinate;
import es.upm.emse.absd.team2.Team2Utils;
import es.upm.emse.absd.team2.agents.platform.BuildingManager;
import es.upm.emse.absd.team2.ontology.actions.InformConstructionComplete;
import jade.content.onto.basic.Action;
import jade.core.AID;
import es.upm.emse.absd.team2.ontology.actions.RequestBuilding;
import jade.content.ContentElement;
import jade.content.onto.basic.Action;
import jade.core.Agent;
import jade.core.behaviours.WakerBehaviour;
import jade.lang.acl.ACLMessage;
import lombok.extern.java.Log;

import java.util.HashSet;
import java.util.Set;

@Log
public class ConstructionTimerBehaviour extends WakerBehaviour {

    private final String LOG_PREFIX;
    private final ACLMessage originalRequest;
    private final Building building;
    private final BuildingManager buildingManager;

    public ConstructionTimerBehaviour(BuildingManager a, long timeout, String logPrefix, ACLMessage originalRequest, Building building) {
        super(a, timeout);
        this.LOG_PREFIX = logPrefix;
        this.originalRequest = originalRequest;
        this.building = building;
        this.buildingManager = a;
    }

    @Override
    public void onStart() {
        log.info(LOG_PREFIX + "ConstructionTimerBehaviour started for: " + building.getType());

        // Freeze resources
        try {
            String unitId = null;
            String tribeName = "UnknownTribe";

            ContentElement ce = myAgent.getContentManager().extractContent(originalRequest);
            if (ce instanceof Action action && action.getAction() instanceof RequestBuilding rb) {
                unitId = rb.getUnitID();
                tribeName = extractTribeFromUnitID(unitId);

                // Send freeze request
                ACLMessage freezeMsg = new ACLMessage(ACLMessage.REQUEST);
                freezeMsg.setConversationId("freeze-resources");
                freezeMsg.setContent(tribeName + ":" + building.getType());
                freezeMsg.addReceiver(Utils.searchDF(myAgent, Utils.TRIBE_ACCOUNTANT)[0]);
                myAgent.send(freezeMsg);
                log.info(LOG_PREFIX + "Sent resource freeze request for " + tribeName);
            }
        } catch (Exception e) {
            log.severe(LOG_PREFIX + "Error during resource freeze: " + e.getMessage());
        }
    }

    @Override
    protected void onWake() {
        log.info(LOG_PREFIX + "Construction Timer ended for: " + building.getType());

        // If game is in result phase, cancel construction
        if (buildingManager.isResultPhase()) {
            ACLMessage failure = originalRequest.createReply();
            failure.setPerformative(ACLMessage.FAILURE);
            failure.setContent("Match is over. Cannot complete Construction.");
            myAgent.send(failure);
            log.warning(LOG_PREFIX + "Construction aborted — match over.");
            return;
        }

        // Game still active, proceed
        try {
            ContentElement ce = myAgent.getContentManager().extractContent(originalRequest);
            if (ce instanceof Action action && action.getAction() instanceof RequestBuilding rb) {
                Coordinate position = rb.getPosition();
                String unitId = rb.getUnitID();
                String tribeName = extractTribeFromUnitID(unitId);
                int tribeNumber = Team2Utils.extractTribeNumber(tribeName);

                // Inform MapManager
                ACLMessage mapMsg = new ACLMessage(ACLMessage.REQUEST);
                mapMsg.setConversationId("register-building");
                mapMsg.setContent(building.getType() + ";" + position.getXValue() + ";" + position.getYValue() + ";" + tribeName + ";" +unitId);
                mapMsg.addReceiver(Utils.searchDF(myAgent, Utils.MAP_MANAGER)[0]);
                myAgent.send(mapMsg);

                log.info(LOG_PREFIX + "Informed MapManager to place building: " + building.getType());


                replyUnitManager();
                informTribeAccountant(tribeNumber);

            }

        } catch (Exception e) {
            log.severe(LOG_PREFIX + "Error completing construction: " + e.getMessage());
            handleConstructionFailure();
        }
    }

    private void handleConstructionFailure() {
        try {
            ContentElement ce = myAgent.getContentManager().extractContent(originalRequest);
            if (ce instanceof Action action && action.getAction() instanceof RequestBuilding rb) {
                Coordinate coord = rb.getPosition();
                String tribeName = extractTribeFromUnitID(rb.getUnitID());

                // Release cell
                ACLMessage releaseMsg = new ACLMessage(ACLMessage.REQUEST);
                releaseMsg.setConversationId("release-reservation");
                releaseMsg.setContent(coord.getXValue() + ";" + coord.getYValue());
                releaseMsg.addReceiver(Utils.searchDF(myAgent, Utils.MAP_MANAGER)[0]);
                myAgent.send(releaseMsg);

                log.info(LOG_PREFIX + "Sent release request to MapManager");

                // Release resources
                ACLMessage releaseResourcesMsg = new ACLMessage(ACLMessage.REQUEST);
                releaseResourcesMsg.setConversationId("release-resources");
                releaseResourcesMsg.setContent(tribeName + ":" + building.getType());
                releaseResourcesMsg.addReceiver(Utils.searchDF(myAgent, Utils.TRIBE_ACCOUNTANT)[0]);
                myAgent.send(releaseResourcesMsg);

                log.info(LOG_PREFIX + "Requested to release resources");
            }

            ACLMessage failure = originalRequest.createReply();
            failure.setPerformative(ACLMessage.FAILURE);
            failure.setContent("BUILD_FAILED");
            myAgent.send(failure);

        } catch (Exception ex) {
            log.severe(LOG_PREFIX + "Failed to handle construction failure: " + ex.getMessage());
        }
    }

    private void informTribeAccountant(int tribeNumber) {
        AID tribeAccountantAID = buildingManager.getTribeAccountantAID();

        InformConstructionComplete informAction = new InformConstructionComplete();
        informAction.setTribeNumber(tribeNumber);
        informAction.setBuildingType(building.getType());

        ACLMessage inform = new ACLMessage(ACLMessage.INFORM);
        inform.setOntology(buildingManager.getOntologyTeam2().getName());
        inform.setLanguage(buildingManager.getCodec().getName());
        inform.setConversationId(Team2Utils.INFORM_CONSTRUCTION_COMPLETE);
        inform.addReceiver(tribeAccountantAID);

        try {
            buildingManager.getContentManager().fillContent(inform, new Action(tribeAccountantAID, informAction));
            myAgent.send(inform);
            log.info(LOG_PREFIX + "Inform sent to Tribe Accountant: " + tribeAccountantAID.getLocalName());
        } catch (Exception e) {
            log.severe(LOG_PREFIX + "Failed to send inform message: " + e.getMessage());
        }
    }

    private void replyUnitManager() {
        ACLMessage reply = originalRequest.createReply();
        reply.setPerformative(ACLMessage.INFORM);
        reply.setContent("Construction of " + building.getType() + " completed.");
        try {
            myAgent.send(reply);
            log.info(LOG_PREFIX + "Construction complete reply sent to Unit Manager.");
        } catch (Exception e) {
            log.severe(LOG_PREFIX + "Failed to send reply to Unit Manager: " + e.getMessage());
        }
    }

    private String extractTribeFromUnitID(String unitId) {
        if (unitId != null && unitId.contains("_")) {
            String[] parts = unitId.split("_");
            if (parts.length >= 2) {
                return parts[1];
            }
        }
        return "UnknownTribe";
    }
}

