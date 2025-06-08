package es.upm.emse.absd.team2.agents.tribe.behaviours;

import es.upm.emse.absd.team2.agents.tribe.UnitController;
import jade.core.Agent;
import jade.lang.acl.ACLMessage;
import jade.proto.AchieveREInitiator;
import lombok.extern.java.Log;

@Log
public class RequestBuildBehaviour extends AchieveREInitiator {
    private final String LOG_PREFIX;
    private final UnitController unitController;

    public RequestBuildBehaviour(UnitController a, ACLMessage request, String logPrefix) {
        super(a, request);
        LOG_PREFIX = logPrefix;
        unitController = a;
        log.info(LOG_PREFIX + "sending build request...");
        unitController.setUnitFree(false);
    }

    @Override
    protected void handleAgree(ACLMessage agree) {
        log.info(LOG_PREFIX + "Build request AGREED: proceeding with building...");
    }

    @Override
    protected void handleRefuse(ACLMessage refuse) {
        log.info(LOG_PREFIX + "Build request REFUSED: unit is blocked.");
        unitController.setUnitFree(true);
    }

    @Override
    protected void handleNotUnderstood(ACLMessage notUnderstood) {
        log.info(LOG_PREFIX + "Build request NOT UNDERSTOOD by UnitManager.");
        unitController.setUnitFree(true);
    }

    @Override
    protected void handleFailure(ACLMessage failure) {
        log.info(LOG_PREFIX + "Build request FAILED: maybe game ended?");
        unitController.setUnitFree(true);
    }

    @Override
    protected void handleInform(ACLMessage inform) {
        log.info(LOG_PREFIX + "Build COMPLETED successfully!");
        unitController.setUnitFree(true);
    }
}

