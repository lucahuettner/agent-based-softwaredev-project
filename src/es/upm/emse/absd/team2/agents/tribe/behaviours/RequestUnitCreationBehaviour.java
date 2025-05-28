package es.upm.emse.absd.team2.agents.tribe.behaviours;

import jade.core.Agent;
import jade.core.behaviours.DataStore;
import jade.lang.acl.ACLMessage;
import jade.proto.AchieveREInitiator;
import lombok.extern.java.Log;

@Log
public class RequestUnitCreationBehaviour extends AchieveREInitiator {

    private final String LOG_PREFIX;

    public RequestUnitCreationBehaviour(Agent a, ACLMessage msg, String logPrefix) {
        super(a, msg);
        this.LOG_PREFIX = logPrefix;
        log.info(LOG_PREFIX + "sending unit creation request");
    }

    @Override
    protected void handleAgree(ACLMessage agree) {
        log.info(LOG_PREFIX + "Unit creation request AGREED: unit gets created...");
    }

    @Override
    protected void handleRefuse(ACLMessage refuse) {
        log.info(LOG_PREFIX + "Unit creation request REFUSED");
    }

    @Override
    protected void handleNotUnderstood(ACLMessage notUnderstood) {
        log.info(LOG_PREFIX + "Unit creation request NOT UNDERSTOOD by UnitManager.");
    }

    @Override
    protected void handleFailure(ACLMessage failure) {
        log.info(LOG_PREFIX + "Unit creation request FAILED: maybe game ended?");
    }

    @Override
    protected void handleInform(ACLMessage inform) {
        log.info(LOG_PREFIX + "Unit creation COMPLETED successfully!");
    }

}
