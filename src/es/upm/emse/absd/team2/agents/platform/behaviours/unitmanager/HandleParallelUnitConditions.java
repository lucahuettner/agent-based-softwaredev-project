package es.upm.emse.absd.team2.agents.platform.behaviours.unitmanager;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.concepts.Coordinate;
import es.upm.emse.absd.team2.Team2Utils;
import es.upm.emse.absd.team2.agents.platform.UnitManager;
import es.upm.emse.absd.team2.ontology.OntologyTeam2;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.core.AID;
import jade.core.behaviours.OneShotBehaviour;
import jade.core.behaviours.ParallelBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import lombok.extern.java.Log;

import java.util.Optional;

@Log
public class HandleParallelUnitConditions extends ParallelBehaviour {

    private UnitManager unitManager;
    private AID unitAID;
    private ACLMessage rootMsg;
    private boolean mapAgreed = false;
    private boolean tribeAgreed = false;
    private final Coordinate position;
    private final String tribeName;

    private final Codec codec = new SLCodec();
    private final Ontology ontologyWOA = OntologyWOA.getInstance();
    private final Ontology ontologyTeam2 = OntologyTeam2.getInstance();


    private static final String LOG_PREFIX = Utils.ANSI_RED + "UnitManager: ";

    public HandleParallelUnitConditions(UnitManager unitManager, AID unitAID, ACLMessage rootMsg, Coordinate position, String tribeName) {
        super(WHEN_ANY);
        this.unitManager = unitManager;
        this.unitAID = unitAID;
        this.rootMsg = rootMsg;
        this.position = position;
        this.tribeName = tribeName;

        addSubBehaviour(new WaitForTribeAccountant());

        addSubBehaviour(new WaitForMapManager());
    }

    @Override
    public int onEnd() {

        ACLMessage reply = rootMsg.createReply();
        reply.setPerformative((mapAgreed && tribeAgreed) ? ACLMessage.AGREE : ACLMessage.FAILURE);
        reply.setConversationId(Utils.UNIT_CREATION);

        // TODO(Tom) Remove this!!!
        // TODO(Tom) test if mapAgreed and tribeAgreed are actually changed
        mapAgreed = true;
        tribeAgreed = true;

        if (mapAgreed && tribeAgreed) {

            String tribeName = unitAID.getLocalName().split("_")[1];

            // TODO (Tom) this is sketchy, find better solution if possible
            Optional<AID> tribeControllerAID = unitManager.getTribeAIDs().stream().filter(e -> e.getLocalName().contains(tribeName)).findFirst();


            unitManager.addBehaviour(new HandleFreezeResourceReply(tribeName, unitAID, tribeControllerAID.orElse(null)));
            unitManager.freezeResourcesForNewUnit(tribeName, unitAID);

            //log.info(LOG_PREFIX + "Received location for tribe: " + tribeName + " -> (" + coordinate.getXValue() + "," + coordinate.getYValue() + ")");
        }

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
                    MessageTemplate.MatchSender(tribeAccountant));

            tribeAgreed = (msg.getPerformative() == ACLMessage.AGREE);
        }
    }

    private class HandleFreezeResourceReply extends OneShotBehaviour {

        private final String tribeName;
        private final AID unitAID;
        private final AID tribeControllerAID;

        public HandleFreezeResourceReply(String tribeName, AID unitAID, AID tribeControllerAID) {
            this.tribeName = tribeName;
            this.unitAID = unitAID;
            this.tribeControllerAID = tribeControllerAID;
        }

        @Override
        public void action() {
            MessageTemplate mt = MessageTemplate.and(MessageTemplate.MatchConversationId("freeze-unit-resources-reply"),
                    MessageTemplate.MatchPerformative(ACLMessage.INFORM));
            ACLMessage reply = unitManager.blockingReceive(mt);

            if (reply.getPerformative() == ACLMessage.FAILURE) {
                //not enough resources
                log.info(LOG_PREFIX + "Freeze failed: " + reply.getContent());
            }
            else {
                if (unitManager.isMatchOngoing()) {
                    unitManager.confirmPaymentForNewUnit(tribeName, unitAID);

                    log.info(LOG_PREFIX + "Payment confirmed, proceeding with unit creation..." + reply.getContent());

                    int duration_unit_creation = Integer.parseInt(Utils.getConfigProperty("duration_unit_creation"));

                    unitManager.addBehaviour(
                            new UnitCreationTimerBehaviour(
                                    unitManager,
                                    duration_unit_creation, // timeout in ms
                                    UnitManager.getLOG_PREFIX(), rootMsg,
                                    tribeName,
                                    tribeControllerAID,
                                    position
                            )
                    );
                } else {
                    ACLMessage releaseMsg = new ACLMessage(ACLMessage.INFORM);
                    releaseMsg.setConversationId("release-unit-resources");
                    releaseMsg.setLanguage(codec.getName());
                    releaseMsg.addReceiver(Utils.searchDF(myAgent, Utils.TRIBE_ACCOUNTANT)[0]);

                    String content = tribeName + ":" + unitAID.getLocalName();
                    releaseMsg.setContent(content);

                    unitManager.send(releaseMsg);

                    log.info(LOG_PREFIX + "Resources deducted but match phase ended. Releasing funds..." + unitAID.getLocalName());
                }
            }
        }
    }
}
