package es.upm.emse.absd.team2.agents.platform.behaviours.buildingManager;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.concepts.Building;
import es.upm.emse.absd.team2.Team2Utils;
import jade.core.Agent;
import jade.core.behaviours.WakerBehaviour;
import jade.lang.acl.ACLMessage;
import lombok.extern.java.Log;

@Log
public class ConstructionTimerBehaviour extends WakerBehaviour {

    private final String LOG_PREFIX;
    private final ACLMessage originalRequest;
    private final Building building;

    public ConstructionTimerBehaviour(Agent a, long timeout, String logPrefix, ACLMessage originalRequest, Building building) {
        super(a, timeout);
        this.LOG_PREFIX = logPrefix;
        this.originalRequest = originalRequest;
        this.building = building;
    }

    @Override
    public void onStart() {
        log.info(LOG_PREFIX + "ConstructionTimerBehaviour started for:" + building.getType());
        //TODO: 2.1.14 Freeze resources
    }
}
