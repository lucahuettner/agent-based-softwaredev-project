package es.upm.emse.absd.team2.agents.platform.behaviours.unitmanager;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.team2.agents.platform.UnitManager;
import jade.core.AID;
import jade.core.behaviours.OneShotBehaviour;
import jade.core.behaviours.ParallelBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;

//TODO (Tom) check if conditions are right
public class HandleParallelUnitConditions extends ParallelBehaviour {

    private UnitManager unitManager;
    private AID unitAID;
    private ACLMessage rootMsg;
    private boolean mapAgreed = false;
    private boolean tribeAgreed = false;

    public HandleParallelUnitConditions(UnitManager unitManager, AID unitAID, ACLMessage rootMsg) {
        super(WHEN_ANY);
        this.unitManager = unitManager;
        this.unitAID = unitAID;
        this.rootMsg = rootMsg;

        addSubBehaviour(new WaitForMapManager());
        addSubBehaviour(new WaitForTribeAccountant());
    }

    @Override
    public int onEnd() {

        ACLMessage reply = rootMsg.createReply();
        reply.setPerformative((mapAgreed && tribeAgreed) ? ACLMessage.AGREE : ACLMessage.FAILURE);

        reply.addReceiver(unitAID);
        myAgent.send(reply);
        return super.onEnd();
    }

    private class WaitForMapManager extends OneShotBehaviour {
        @Override
        public void action() {
            AID mapManager = Utils.searchDF(myAgent, Utils.MAP_MANAGER)[0];

            ACLMessage msg = myAgent.blockingReceive(
                    MessageTemplate.MatchSender(mapManager));
            mapAgreed = (msg.getPerformative() == ACLMessage.AGREE);
        }
    }

    private class WaitForTribeAccountant extends OneShotBehaviour {
        @Override
        public void action() {
            AID tribeAccountant = Utils.searchDF(myAgent, Utils.TRIBE_ACCOUNTANT)[0];


            ACLMessage msg = myAgent.blockingReceive(
                    MessageTemplate.MatchSender(tribeAccountant)
            );
            mapAgreed = (msg.getPerformative() == ACLMessage.AGREE);
        }
    }

}
