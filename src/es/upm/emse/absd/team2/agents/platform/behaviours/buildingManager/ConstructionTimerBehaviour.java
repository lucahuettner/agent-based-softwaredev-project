package es.upm.emse.absd.team2.agents.platform.behaviours.buildingManager;

import es.upm.emse.absd.ontology.concepts.Building;
import es.upm.emse.absd.team2.Team2Utils;
import es.upm.emse.absd.team2.agents.platform.BuildingManager;
import es.upm.emse.absd.team2.ontology.actions.InformConstructionComplete;
import jade.content.onto.basic.Action;
import jade.core.AID;
import jade.core.behaviours.WakerBehaviour;
import jade.lang.acl.ACLMessage;
import lombok.extern.java.Log;

@Log
public class ConstructionTimerBehaviour extends WakerBehaviour {

    private final String LOG_PREFIX;
    private final ACLMessage originalRequest;
    private final Building building;
    private final BuildingManager buildingManager;

    public ConstructionTimerBehaviour(BuildingManager a, long timeout, String logPrefix, ACLMessage originalRequest, Building building) {
        super(a, timeout);
        this.LOG_PREFIX = logPrefix;
        this.originalRequest = originalRequest;
        this.building = building;
        this.buildingManager = a;
    }

    @Override
    public void onStart() {
        log.info(LOG_PREFIX + "ConstructionTimerBehaviour started for:" + building.getType());
        //TODO: 2.1.14 Freeze resources
    }

    @Override
    protected void onWake() {
        //TODO: 2.1.13 Make sure to remove frozen resources
        log.info(LOG_PREFIX + "Construction Timer ended for: " + building.getType());

        //check Game Phase if its in result phase send a failure as reply otherwise a success
        if (buildingManager.isResultPhase()) {
            // Match ended — send FAILURE to controller
            ACLMessage failure = originalRequest.createReply();
            failure.setPerformative(ACLMessage.FAILURE);
            failure.setContent("Match is over. Cannot complete Construction.");
            myAgent.send(failure);
            log.warning(LOG_PREFIX + "Construction aborted — match over.");
            return;
        }

        // Match is still ongoing — send INFORM to Agents
        replyUnitManager();
        informTribeAccountant();
        //TODO: Inform all required agents about the end of the construction





    }

    private void informTribeAccountant() {
        AID tribeAccountantAID = buildingManager.getTribeAccountantAID();

        InformConstructionComplete informAction = new InformConstructionComplete();
        informAction.setTribeNumber(2); //TODO(Luca): Use actual tribe number
        informAction.setBuildingType(building.getType());

        //send inform to tribe accountant
        ACLMessage inform = new ACLMessage(ACLMessage.INFORM);
        inform.setOntology(buildingManager.getOntologyTeam2().getName());
        inform.setLanguage(buildingManager.getCodec().getName());
        inform.setConversationId(Team2Utils.INFORM_CONSTRUCTION_COMPLETE);
        inform.addReceiver(tribeAccountantAID);

        try {
            buildingManager.getContentManager().fillContent(inform, new Action(tribeAccountantAID ,informAction));
            myAgent.send(inform);
            log.info(LOG_PREFIX + "Inform sent to Tribe Accountant: " + buildingManager.getTribeAccountantAID().getLocalName());
        } catch (Exception e) {
            log.severe(LOG_PREFIX + "Failed to send inform message: " + e.getMessage());
        }
    }

    private void replyUnitManager() {
        ACLMessage reply = originalRequest.createReply();
        reply.setPerformative(ACLMessage.INFORM);
        reply.setContent("Construction of " + building.getType() + " completed.");
        try {
            myAgent.send(reply);
            log.info(LOG_PREFIX + "Construction complete reply sent to Unit Manager: " + building.getType());
        } catch (Exception e) {
            log.severe(LOG_PREFIX + "Failed to send reply message: " + e.getMessage());
        }
    }
}
