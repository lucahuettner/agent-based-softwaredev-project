package es.upm.emse.absd.team2.agents.platform.behaviours;

import es.upm.emse.absd.ontology.actions.Move;
import es.upm.emse.absd.ontology.concepts.Destination;
import es.upm.emse.absd.ontology.concepts.Direction;
import es.upm.emse.absd.team2.agents.platform.UnitManager;
import jade.core.AID;
import jade.lang.acl.ACLMessage;

import jade.core.behaviours.WakerBehaviour;
import lombok.extern.java.Log;

@Log
public class MovementTimerBehaviour extends WakerBehaviour {

    private final String LOG_PREFIX;

    private final UnitManager unitManager;
    private final AID unitID;
    private final ACLMessage originalRequest;
    private final long moveDurationMs;
    private final Direction direction;

    public MovementTimerBehaviour(UnitManager agent, AID unitID, Direction direction, ACLMessage originalRequest, long moveDurationMs, String logPrefix) {
        super(agent, moveDurationMs);
        this.unitManager = agent;
        this.unitID = unitID;
        this.direction = direction;
        this.originalRequest = originalRequest;
        this.moveDurationMs = moveDurationMs;
        this.LOG_PREFIX = logPrefix;
    }

    @Override
    public void onStart() {
        super.onStart();
        log.info(LOG_PREFIX + "Starting move timer for unit " + unitID.getLocalName());

        // Block the unit immediately
        unitManager.blockUnit(unitID);
    }

    @Override
    protected void onWake() {
        log.info(LOG_PREFIX + "Movement timer expired for unit " + unitID.getLocalName());

        if (unitManager.isMatchOngoing()) {
            try {
                // Unblock the unit
                unitManager.unblockUnit(unitID);

                //TODO(Luca): Move the unit and get the new destination (need to wait on teams response)
                Destination destination = unitManager.moveUnitTo(unitID, direction);
                Move moveAction = new Move();

                // Send INFORM back to the unit controller
                ACLMessage inform = originalRequest.createReply();
                inform.setPerformative(ACLMessage.INFORM);
                //unitManager.getContentManager().fillContent(inform, destination);

                //myAgent.send(inform);

                log.info(LOG_PREFIX + "Movement completed: Unit " + unitID.getLocalName() + " moved to new location.");

            } catch (Exception e) {
                log.severe(LOG_PREFIX + "Error during movement completion: " + e.getMessage());
                e.printStackTrace();
            }
        } else {
            try {
                // Match is over -> send FAILURE
                ACLMessage failure = originalRequest.createReply();
                failure.setPerformative(ACLMessage.FAILURE);
                failure.setContent("Match is over. Cannot complete movement.");

                myAgent.send(failure);

                log.warning(LOG_PREFIX + "Movement failed: Match is over for unit " + unitID.getLocalName());

            } catch (Exception e) {
                log.severe(LOG_PREFIX + "Error sending failure message: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }
}
