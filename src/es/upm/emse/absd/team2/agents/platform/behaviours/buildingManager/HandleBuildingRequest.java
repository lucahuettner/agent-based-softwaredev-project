package es.upm.emse.absd.team2.agents.platform.behaviours.buildingManager;

import jade.core.Agent;
import jade.domain.FIPAAgentManagement.NotUnderstoodException;
import jade.domain.FIPAAgentManagement.RefuseException;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.proto.AchieveREResponder;
import lombok.extern.java.Log;

@Log
public class HandleBuildingRequest extends AchieveREResponder {
    private final String LOG_PREFIX;

    public HandleBuildingRequest(Agent a, MessageTemplate mt, String logPrefix) {
        super(a, mt);
        this.LOG_PREFIX = logPrefix;
    }

    @Override
    protected ACLMessage handleRequest(ACLMessage request) throws NotUnderstoodException, RefuseException {
        log.info(LOG_PREFIX + "HandleBuildingRequest: " + request.getContent());

        ACLMessage agree = request.createReply();
        agree.setPerformative(ACLMessage.AGREE);
        return agree;
    }
}
