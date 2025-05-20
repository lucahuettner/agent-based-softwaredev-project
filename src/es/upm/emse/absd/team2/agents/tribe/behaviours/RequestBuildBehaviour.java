package es.upm.emse.absd.team2.agents.tribe.behaviours;

import jade.core.Agent;
import jade.lang.acl.ACLMessage;
import jade.proto.AchieveREInitiator;
import lombok.extern.java.Log;

@Log
public class RequestBuildBehaviour extends AchieveREInitiator {
    private final String LOG_PREFIX;

    public RequestBuildBehaviour(Agent a, ACLMessage request, String logPrefix) {
        super(a, request);
        LOG_PREFIX = logPrefix;
        log.info(LOG_PREFIX + "sending build request...");
    }

    @Override
    protected void handleAgree(ACLMessage agree) {
        log.info(LOG_PREFIX + "Build request AGREED: proceeding with building...");
    }

    @Override
    protected void handleRefuse(ACLMessage refuse) {
        log.info(LOG_PREFIX + "Build request REFUSED: unit is blocked.");
    }

    @Override
    protected void handleNotUnderstood(ACLMessage notUnderstood) {
        log.info(LOG_PREFIX + "Build request NOT UNDERSTOOD by UnitManager.");
    }

    @Override
    protected void handleFailure(ACLMessage failure) {
        log.info(LOG_PREFIX + "Build request FAILED: maybe game ended?");
    }

    @Override
    protected void handleInform(ACLMessage inform) {
        log.info(LOG_PREFIX + "Build COMPLETED successfully!");
    }
}

