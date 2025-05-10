package es.upm.emse.absd.team2.agents.tribe.behaviours;

import es.upm.emse.absd.team2.agents.tribe.TribeController;
import jade.content.onto.basic.Action;
import jade.core.Agent;
import jade.lang.acl.ACLMessage;
import jade.proto.AchieveREInitiator;
import lombok.extern.java.Log;
import es.upm.emse.absd.ontology.concepts.Destination;


@Log
public class MoveBehaviour extends AchieveREInitiator {
    private final String LOG_PREFIX;
    private final TribeController tribeController;

    public MoveBehaviour(Agent a, ACLMessage request, String logPrefix) {
        super(a, request);
        LOG_PREFIX = logPrefix;
        tribeController = (TribeController) a;

    }

    @Override
    protected void handleAgree(ACLMessage agree) {
        log.info(LOG_PREFIX + "Move request AGREED: proceeding with move...");
    }

    @Override
    protected void handleRefuse(ACLMessage refuse) {
        log.info(LOG_PREFIX + "Move request REFUSED: unit is blocked.");
    }

    @Override
    protected void handleNotUnderstood(ACLMessage notUnderstood) {
        log.info(LOG_PREFIX + "Move request NOT UNDERSTOOD by UnitManager.");
    }

    @Override
    protected void handleFailure(ACLMessage failure) {
        log.info(LOG_PREFIX + "Move request FAILED: maybe game ended?");
    }

    @Override
    protected void handleInform(ACLMessage inform) {
        log.info(LOG_PREFIX + "Move COMPLETED successfully!");
        try {
            Action action = (Action) myAgent.getContentManager().extractContent(inform);
            if (action.getAction() instanceof Destination dest) {
                log.info(LOG_PREFIX + "New destination: " + dest.getNewDest());

                // Update the unit's own position in the TribeController
                tribeController.setPosition(dest.getNewDest());
            }
        } catch (Exception e) {
            log.severe(LOG_PREFIX + "Move response not understood: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
