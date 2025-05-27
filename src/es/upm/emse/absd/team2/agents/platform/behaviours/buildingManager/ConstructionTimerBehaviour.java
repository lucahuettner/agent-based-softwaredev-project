package es.upm.emse.absd.team2.agents.platform.behaviours.buildingManager;

import es.upm.emse.absd.ontology.concepts.Building;
import es.upm.emse.absd.ontology.concepts.Coordinate;
import es.upm.emse.absd.team2.Team2Utils;
import es.upm.emse.absd.team2.agents.platform.BuildingManager;
import es.upm.emse.absd.team2.ontology.actions.InformConstructionComplete;
import jade.content.onto.basic.Action;
import jade.core.AID;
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

        // Freeze resources (simple assumption: already validated)
        try {
            String unitId = null;
            String tribeName = "UnknownTribe";

            ContentElement ce = myAgent.getContentManager().extractContent(originalRequest);
            if (ce instanceof Action action && action.getAction() instanceof RequestBuilding rb) {
                unitId = rb.getUnitID();

                // Extract tribe from unitID
                if (unitId != null && unitId.contains("_")) {
                    String[] parts = unitId.split("_");
                    if (parts.length >= 2) {
                        tribeName = parts[1];
                    }
                }

                // Send freeze to accountant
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
        log.info(LOG_PREFIX + "Construction completed for: " + building.getType());

        try {
            ContentElement ce = myAgent.getContentManager().extractContent(originalRequest);
            if (ce instanceof Action action && action.getAction() instanceof RequestBuilding rb) {
                Coordinate position = rb.getPosition();
                String unitId = rb.getUnitID();
                String tribeName = extractTribeFromUnitID(rb.getUnitID());

                // Inform MapManager to place building
                ACLMessage mapMsg = new ACLMessage(ACLMessage.REQUEST);
                mapMsg.setConversationId("register-building");
                mapMsg.setContent(building.getType() + ";" + position.getXValue() + ";" + position.getYValue() + ";" + tribeName);
                mapMsg.addReceiver(Utils.searchDF(myAgent, Utils.MAP_MANAGER)[0]);
                myAgent.send(mapMsg);

                log.info(LOG_PREFIX + "Informed MapManager to place building: " + building.getType());


                // Inform requester (unit) of success
                ACLMessage inform = originalRequest.createReply();
                inform.setPerformative(ACLMessage.INFORM);
                inform.setContent("BUILDING_COMPLETED");
                myAgent.send(inform);
            }

        } catch (Exception e) {
            log.severe(LOG_PREFIX + "Error completing construction: " + e.getMessage());


            // On failure: release reservation and inform unit
            try {
                ContentElement ce = myAgent.getContentManager().extractContent(originalRequest);
                if (ce instanceof Action action && action.getAction() instanceof RequestBuilding rb) {
                    Coordinate coord = rb.getPosition();
                    String tribeName = extractTribeFromUnitID(rb.getUnitID());

                    // Notify MapManager to release the reserved cell
                    ACLMessage releaseMsg = new ACLMessage(ACLMessage.REQUEST);
                    releaseMsg.setConversationId("release-reservation");
                    releaseMsg.setContent(coord.getXValue() + ";" + coord.getYValue());
                    releaseMsg.addReceiver(Utils.searchDF(myAgent, Utils.MAP_MANAGER)[0]);
                    myAgent.send(releaseMsg);
                    log.info(LOG_PREFIX + "Sent release request to MapManager for reserved cell: " + coord);

                    // Inform TribeAccountant to release (refund) reserved resources
                    ACLMessage releaseResourcesMsg = new ACLMessage(ACLMessage.REQUEST);
                    releaseResourcesMsg.setConversationId("release-resources");
                    releaseResourcesMsg.setContent(tribeName + ":" + building.getType());
                    releaseResourcesMsg.addReceiver(Utils.searchDF(myAgent, Utils.TRIBE_ACCOUNTANT)[0]);
                    myAgent.send(releaseResourcesMsg);
                    log.info(LOG_PREFIX + "Requested to release resources for failed construction of: " + building.getType());


                }

                ACLMessage failure = originalRequest.createReply();
                failure.setPerformative(ACLMessage.FAILURE);
                failure.setContent("BUILD_FAILED");
                myAgent.send(failure);

            } catch (Exception ex) {
                log.severe(LOG_PREFIX + "Failed to handle construction failure: " + ex.getMessage());
            }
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
