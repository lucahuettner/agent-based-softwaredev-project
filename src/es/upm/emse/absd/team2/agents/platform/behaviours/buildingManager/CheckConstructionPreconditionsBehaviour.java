package es.upm.emse.absd.team2.agents.platform.behaviours.buildingManager;

import jade.core.Agent;
import jade.core.behaviours.SequentialBehaviour;
import jade.lang.acl.ACLMessage;
import lombok.extern.java.Log;

@Log
public class CheckConstructionPreconditionsBehaviour extends SequentialBehaviour {
    private final Agent agent;
    private final ACLMessage request;
    private final String logPrefix;

    public CheckConstructionPreconditionsBehaviour(Agent agent, ACLMessage request, String logPrefix) {
        super(agent);
        this.agent = agent;
        this.request = request;
        this.logPrefix = logPrefix;

        // Phase 1: Resource check
        addSubBehaviour(new AskResourceAvailabilityBehaviour(agent, request, logPrefix));

        // Phase 2: Ask MapManager about building placement
        addSubBehaviour(new AskMapStatusBehaviour(agent, request, logPrefix));

        // Phase 3: Validate any other constraints (to be implemented)
        // addSubBehaviour(new ValidateBuildingConstraintsBehaviour(agent, request, logPrefix));

        // Phase 4: Start construction timer or final steps (to be implemented)
    }
}

