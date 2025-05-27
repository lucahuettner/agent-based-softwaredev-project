package es.upm.emse.absd.team2.agents.platform.behaviours.buildingManager;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.concepts.Building;
import es.upm.emse.absd.ontology.concepts.Coordinate;
import es.upm.emse.absd.team2.Team2Utils;
import es.upm.emse.absd.team2.agents.platform.BuildingManager;
import es.upm.emse.absd.team2.ontology.actions.RequestBuilding;
import jade.content.ContentElement;
import jade.content.onto.Ontology;
import jade.content.onto.basic.Action;
import jade.content.lang.sl.SLCodec;
import jade.core.AID;
import jade.domain.FIPAAgentManagement.NotUnderstoodException;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.proto.AchieveREResponder;
import jade.content.lang.Codec;
import es.upm.emse.absd.team2.ontology.OntologyTeam2;
import lombok.extern.java.Log;

import java.util.Objects;

@Log
public class HandleBuildingRequest extends AchieveREResponder {
    private final String LOG_PREFIX;
    private final BuildingManager buildingManager;

    public HandleBuildingRequest(BuildingManager a, MessageTemplate mt, String logPrefix) {
        super(a, mt);
        this.LOG_PREFIX = logPrefix;
        this.buildingManager = a;
    }

    @Override
    protected ACLMessage handleRequest(ACLMessage request) {
        log.info(LOG_PREFIX + "HandleBuildingRequest: " + request.getContent());

        startConstructionTimer(request);
        ACLMessage agree = request.createReply();
        agree.setPerformative(ACLMessage.AGREE);
        return agree;
    }

    @Override
    protected ACLMessage prepareResultNotification(ACLMessage request, ACLMessage response) {
        //inform/failure must be by the waker behaviour that handles the construction timer
        return null;
    }

    private void startConstructionTimer(ACLMessage request) {
        myAgent.addBehaviour(new CheckConstructionPreconditionsBehaviour(buildingManager, request, LOG_PREFIX));
    }

//    private void startConstructionTimer(ACLMessage request) {
//        if (!checkConstructionRequirements(request)) {
//            // send failure
//            ACLMessage failure = request.createReply();
//            failure.setPerformative(ACLMessage.FAILURE);
//            failure.setContent("Construction requirements not met.");
//            try {
//                myAgent.send(failure);
//                log.info(LOG_PREFIX + "Send failure message to: " + request.getSender().getLocalName());
//            } catch (Exception e) {
//                log.severe(LOG_PREFIX + "Failed to send failure message: " + e.getMessage());
//            }
//        }
//
//        int constructionTimeGameHours;
//        long constructionTimeMs;
//        Building requestedBuilding;
//        try {
//            ContentElement ce = myAgent.getContentManager().extractContent(request);
//            if (ce instanceof Action action && action.getAction() instanceof RequestBuilding requestBuilding) {
//                requestedBuilding = requestBuilding.getBuilding();
//                String buildingType = requestedBuilding.getType();
//
//                if (Objects.equals(buildingType, Building.BuildingTypes.TOWN_HALL)) {
//                    constructionTimeGameHours = Integer.parseInt(Utils.getConfigProperty("duration_building_town_hall"));
//                } else if (Objects.equals(buildingType, Building.BuildingTypes.STORE)) {
//                    constructionTimeGameHours = Integer.parseInt(Utils.getConfigProperty("duration_building_store"));
//                } else {
//                    log.severe(LOG_PREFIX + "Unknown building type: " + buildingType);
//                    throw new NotUnderstoodException("Unknown building type");
//                }
//
//                constructionTimeMs = Team2Utils.convertToMs(constructionTimeGameHours);
//
//
//            } else {
//                log.severe(LOG_PREFIX + "Invalid request content: " + ce);
//                throw new NotUnderstoodException("Invalid request content");
//            }
//        } catch (Exception e) {
//            log.severe(LOG_PREFIX + "Failed to extract content: " + e.getMessage());
//            e.printStackTrace();
//            return;
//        }
//
//        myAgent.addBehaviour(new ConstructionTimerBehaviour(buildingManager,
//                constructionTimeMs,
//                LOG_PREFIX,
//                request,
//                requestedBuilding));
//        log.info(LOG_PREFIX + "Started construction timer for building: " + requestedBuilding.getType());
//    }
//
//    private boolean checkConstructionRequirements(ACLMessage request) {
//        //TODO: 2.1.6 Implement actual construction requirements check
//        return true;
//    }



}
