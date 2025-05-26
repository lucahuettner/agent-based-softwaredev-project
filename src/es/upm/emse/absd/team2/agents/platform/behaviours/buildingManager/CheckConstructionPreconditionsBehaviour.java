package es.upm.emse.absd.team2.agents.platform.behaviours.buildingManager;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.concepts.Building;
import es.upm.emse.absd.team2.Team2Utils;
import jade.content.ContentElement;
import jade.content.onto.basic.Action;
import jade.core.Agent;
import jade.core.behaviours.OneShotBehaviour;
import jade.core.behaviours.SequentialBehaviour;
import es.upm.emse.absd.team2.ontology.actions.RequestBuilding;
import jade.lang.acl.ACLMessage;
import jade.content.ContentElement;
import lombok.extern.java.Log;

@Log
public class CheckConstructionPreconditionsBehaviour extends SequentialBehaviour {
    private final Agent agent;
    private final ACLMessage request;
    private final String logPrefix;

    private boolean preconditionsFailed = false;




    public CheckConstructionPreconditionsBehaviour(Agent agent, ACLMessage request, String logPrefix) {
        super(agent);
        this.agent = agent;
        this.request = request;
        this.logPrefix = logPrefix;

        // Phase 1: Resource check
        addSubBehaviour(new AskResourceAvailabilityBehaviour(agent, request, logPrefix, this));

        // Phase 2: Ask MapManager
        addSubBehaviour(new AskMapStatusBehaviour(agent, request, logPrefix, this));


        //Phase 4: Start construction timer or final steps (to be implemented)
        addSubBehaviour(new OneShotBehaviour(agent) {
            @Override
            public void action() {
                if (((CheckConstructionPreconditionsBehaviour) parent).isPreconditionsFailed()) {
                    log.warning(logPrefix + "Construction cancelled due to precondition failure.");
                    return;
                }
                try {
                    ContentElement ce = agent.getContentManager().extractContent(request);
                    if (ce instanceof Action action && action.getAction() instanceof RequestBuilding requestBuilding) {
                        Building building = requestBuilding.getBuilding();
                        int constructionTimeGameHours;

                        switch (building.getType()) {
                            case Building.BuildingTypes.TOWN_HALL ->
                                    constructionTimeGameHours = Integer.parseInt(Utils.getConfigProperty("duration_building_town_hall"));
                            case Building.BuildingTypes.STORE ->
                                    constructionTimeGameHours = Integer.parseInt(Utils.getConfigProperty("duration_building_store"));
                            default -> {
                                log.severe(logPrefix + "Unknown building type: " + building.getType());
                                return;
                            }
                        }

                        long constructionTimeMs = Team2Utils.convertToMs(constructionTimeGameHours);

                        // Start the construction timer
                        agent.addBehaviour(new ConstructionTimerBehaviour(agent, constructionTimeMs, logPrefix, request, building));
                        log.info(logPrefix + "Started construction timer for " + building.getType() + ": " + constructionTimeMs);

                    }
                } catch (Exception e) {
                    log.severe(logPrefix + "Failed to parse build request in final step: " + e.getMessage());
                }
            }
        });

    }
    public boolean isPreconditionsFailed() {
        return preconditionsFailed;
    }

    public void setPreconditionsFailed(boolean value) {
        this.preconditionsFailed = value;
    }
}

