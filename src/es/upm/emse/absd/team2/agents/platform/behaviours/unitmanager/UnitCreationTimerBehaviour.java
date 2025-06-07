package es.upm.emse.absd.team2.agents.platform.behaviours.unitmanager;

import es.upm.emse.absd.ontology.concepts.Coordinate;
import es.upm.emse.absd.team2.agents.platform.UnitManager;
import jade.core.AID;
import jade.core.behaviours.WakerBehaviour;
import jade.lang.acl.ACLMessage;
import lombok.extern.java.Log;

@Log
public class UnitCreationTimerBehaviour extends WakerBehaviour {

    private final String LOG_PREFIX;
    private final ACLMessage originalRequest;
    private final String tribeName;
    private final AID tribeControllerAID;
    private final Coordinate baseLocation;
    private final UnitManager unitManager;

    /**
     * @param a the UnitManager agent
     * @param timeout time to wait before unit is created (ms)
     * @param logPrefix prefix for logging
     * @param originalRequest the original ACLMessage that requested the unit (if needed for reply)
     * @param tribeName the tribe name creating the unit
     * @param tribeControllerAID the tribe controller AID
     * @param baseLocation initial coordinate for the unit
     */
    public UnitCreationTimerBehaviour(UnitManager a, long timeout, String logPrefix, ACLMessage originalRequest,
                                      String tribeName, AID tribeControllerAID, Coordinate baseLocation) {
        super(a, timeout);
        this.LOG_PREFIX = logPrefix;
        this.originalRequest = originalRequest;
        this.tribeName = tribeName;
        this.tribeControllerAID = tribeControllerAID;
        this.baseLocation = baseLocation;
        this.unitManager = a;
    }

    @Override
    public void onStart() {
        log.info(LOG_PREFIX + "UnitCreationTimerBehaviour started for tribe: " + tribeName);
    }

    @Override
    protected void onWake() {
        log.info(LOG_PREFIX + "Unit creation timer ended for tribe: " + tribeName);

        //TODO(Tom)
        // TEST!!
        // negate this statement
        if (unitManager.isMatchOngoing()) {
            // Game is over, fail unit creation
            log.warning(LOG_PREFIX + "Unit creation failed, match is over.");
            handleUnitCreationFailure();
        } else {
            // Game is ongoing, proceed with unit creation
            unitManager.createUnit(tribeName, tribeControllerAID, baseLocation); // You may want to create a variant to create only ONE unit!

            //TODO(Tom) forward unit creation msg to UnitController
            //sendSuccessReply();
        }
    }

    private void sendSuccessReply() {
        if (originalRequest != null) {
            ACLMessage reply = originalRequest.createReply();
            reply.setPerformative(ACLMessage.INFORM);
            reply.setContent("Unit creation completed for tribe: " + tribeName);
            myAgent.send(reply);
            log.info(LOG_PREFIX + "Unit creation success reply sent to requester.");
        }
    }

    private void handleUnitCreationFailure() {
        if (originalRequest != null) {
            ACLMessage failure = originalRequest.createReply();
            failure.setPerformative(ACLMessage.FAILURE);
            failure.setContent("Match is over. Cannot complete unit creation.");
            myAgent.send(failure);
            log.warning(LOG_PREFIX + "Unit creation failure reply sent to requester.");
        }
    }
}