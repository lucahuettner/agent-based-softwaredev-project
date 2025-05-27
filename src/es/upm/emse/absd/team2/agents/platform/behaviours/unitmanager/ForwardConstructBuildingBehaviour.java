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
    private final UnitManager unitManager;
    private final ACLMessage originalRequest;

    public ForwardConstructBuildingBehaviour(Agent a, ACLMessage msg, String logPrefix, AID unitAID, UnitManager unitManager, ACLMessage originalRequest) {
        super(a, msg);
        this.LOG_PREFIX = logPrefix;
        this.unitAID = unitAID;
        this.unitManager = unitManager;
        this.originalRequest = originalRequest;
    }

    @Override
    protected void handleAgree(ACLMessage agree) {
        log.info(LOG_PREFIX + "Building construction request agreed by " + agree.getSender().getLocalName());
        unitManager.blockUnit(unitAID);
    }

    @Override
    protected void handleInform(ACLMessage inform) {
        unitManager.unblockUnit(unitAID);
        log.info(LOG_PREFIX + "Building construction request completed: " + inform.getContent() + "of " + unitAID.getLocalName());
        //TODO: Inform the unit that the building was constructed and its unblocked. e.g. with msg.reply
        ACLMessage reply = originalRequest.createReply();
        reply.setPerformative(ACLMessage.INFORM);
        reply.setContent("Building constructed successfully.");
        myAgent.send(reply);
    }

    @Override
    protected void handleFailure(ACLMessage failure) {
        unitManager.unblockUnit(unitAID);
        log.warning(LOG_PREFIX + "Building construction request failed: " + failure.getContent());
        //TODO: Inform the unit that the building was constructed and its unblocked. e.g. with msg.reply
        ACLMessage reply = originalRequest.createReply();
        reply.setPerformative(ACLMessage.FAILURE);
        reply.setContent("Building construction failed: " + failure.getContent());
        myAgent.send(reply);
    }
}
