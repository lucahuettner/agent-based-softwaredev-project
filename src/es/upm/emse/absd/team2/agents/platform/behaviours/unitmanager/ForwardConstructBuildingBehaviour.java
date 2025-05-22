package es.upm.emse.absd.team2.agents.platform.behaviours.unitmanager;

import es.upm.emse.absd.team2.agents.platform.UnitManager;
import jade.core.AID;
import jade.core.Agent;
import jade.lang.acl.ACLMessage;
import jade.proto.AchieveREInitiator;
import lombok.extern.java.Log;

@Log
public class ForwardConstructBuildingBehaviour extends AchieveREInitiator {

    private final String LOG_PREFIX;
    private final AID unitAID;

    public ForwardConstructBuildingBehaviour(Agent a, ACLMessage msg, String logPrefix, AID unitAID) {
        super(a, msg);
        this.LOG_PREFIX = logPrefix;
        this.unitAID = unitAID;
    }

    @Override
    protected void handleAgree(ACLMessage agree) {
        log.info(LOG_PREFIX + "Building construction request agreed by " + agree.getSender().getLocalName());
    }

    @Override
    protected void handleInform(ACLMessage inform) {
        super.handleInform(inform);
    }

    @Override
    protected void handleFailure(ACLMessage failure) {
        super.handleFailure(failure);
    }
}
