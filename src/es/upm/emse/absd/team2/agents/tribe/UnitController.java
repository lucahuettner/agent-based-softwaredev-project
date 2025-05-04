package es.upm.emse.absd.team2.agents.tribe;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.actions.AllocateUnit;
import es.upm.emse.absd.ontology.actions.ChangePhase;
import es.upm.emse.absd.ontology.actions.CollectResource;
import es.upm.emse.absd.ontology.concepts.Coordinate;
import es.upm.emse.absd.team2.HexGrid;
import es.upm.emse.absd.ontology.actions.Move;
import es.upm.emse.absd.ontology.concepts.Direction;
import es.upm.emse.absd.team2.agents.tribe.behaviours.MoveBehaviour;
import es.upm.emse.absd.team2.helpers.PhaseSubscriptionHelper;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.basic.Action;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.proto.SubscriptionInitiator;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.java.Log;

import java.util.HashMap;
import java.util.Map;

@Log
@Data
public class UnitController extends Agent {
    private String LOG_PREFIX;
    private final Codec codec = new SLCodec();
    private final Ontology ontologyWOA = OntologyWOA.getInstance();
    private String tribeName = "Unknown";
    private AID unitManager;
    private int currentPhase = 0;

    @Getter @Setter
    private Coordinate position;

    @Override
    protected void setup() {
        LOG_PREFIX = Utils.ANSI_ORANGE + this.getLocalName() + ": ";

        Object[] args = getArguments();
        if (args != null && args.length > 0 && args[0] instanceof String) {
            tribeName = (String) args[0];
        }

        getContentManager().registerLanguage(new SLCodec());
        getContentManager().registerOntology(OntologyWOA.getInstance());

        registerInYellowPages(tribeName);
        addBehaviour(new HandleAllocationMessages(this));
        unitManager = searchUnitManager();


        PhaseSubscriptionHelper.subscribeToPhaseManager(
                this,
                ontologyWOA,
                codec,
                LOG_PREFIX,
                this::onPhaseChanged
        );

        log.info(LOG_PREFIX + "UnitController for tribe " + tribeName + " is ready.");
        sendMoveRequest(1);

        addBehaviour(new HandleResourceExploitationResponse());
    }


    private void registerInYellowPages(String tribeName) {
        String serviceName = "UnitController_" + tribeName;
        if (Utils.register(this, serviceName)) {
            log.info(LOG_PREFIX + "Service registered in Yellow Pages as: " + serviceName);
        } else {
            log.severe(LOG_PREFIX + "Failed to register service in Yellow Pages.");
        }
    }

    private void onPhaseChanged(int newPhase) {
        currentPhase = newPhase;
        log.info(LOG_PREFIX + "New phase received: " + newPhase);

        switch (newPhase) {
            case 1:
                log.info(LOG_PREFIX + "Match phase started.");
                break;
            case 2:
                log.info(LOG_PREFIX + "Results phase started.");
                break;
            default:
                log.severe(LOG_PREFIX + "Unknown phase received: " + newPhase);
        }
    }

    private AID searchUnitManager() {
        AID[] managers = Utils.searchDF(this, Utils.UNIT_MANAGER);
        if (managers != null && managers.length > 0) {
            log.info(LOG_PREFIX + "Unit Manager found: " + managers[0].getLocalName());
            return managers[0];
        } else {
            log.severe(LOG_PREFIX + "No Unit Manager found.");
            return null;
        }
    }

    private void sendMoveRequest(int direction) {
        try {
            //Build the Move action
            Move move = new Move();
            Direction dir = new Direction();
            dir.setDir(direction);
            move.setDest(dir);

            //Create the REQUEST message
            ACLMessage request = new ACLMessage(ACLMessage.REQUEST);
            request.addReceiver(unitManager); // stored AID of UnitManager
            request.setOntology(ontologyWOA.getName());
            request.setLanguage(codec.getName());
            request.setConversationId("move-" + System.currentTimeMillis()); // unique conversation ID
            getContentManager().fillContent(request, new Action(unitManager, move));

            //Add behavior to send the request and handle the response
            addBehaviour(new MoveBehaviour(this, request, LOG_PREFIX));

        } catch (Exception e) {
            log.severe(LOG_PREFIX + "Failed to send move request: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private class HandleAllocationMessages extends CyclicBehaviour {

        private UnitController controller;

        public HandleAllocationMessages(UnitController controller) {
            this.controller = controller;
        }

        @Override
        public void action() {
            MessageTemplate mt = MessageTemplate.and(
                    MessageTemplate.MatchPerformative(ACLMessage.INFORM),
                    MessageTemplate.MatchOntology(ontologyWOA.getName())
            );

            ACLMessage msg = myAgent.receive(mt);

            if (msg != null) {
                try {
                    Action action = (Action) getContentManager().extractContent(msg);
                    if (action.getAction() instanceof AllocateUnit) {
                        AllocateUnit allocation = (AllocateUnit) action.getAction();

                        log.info(LOG_PREFIX + "Received allocation for new unit at location: (" +
                                allocation.getInitialPosition().getXValue() + "," +
                                allocation.getInitialPosition().getYValue() + ")");
                        // You can now store or act on this position
                        controller.setPosition(allocation.getInitialPosition());

                        //TODO remove, for now this is just there for test purposes
                        requestResourceExploitation();
                    }
                } catch (Exception e) {
                    log.severe(LOG_PREFIX + "Failed to parse allocation message: " + e.getMessage());
                    e.printStackTrace();
                }
            } else {
                block();
            }
        }
    }

    private void requestResourceExploitation() {
        AID[] unitManagers = Utils.searchDF(this, Utils.UNIT_MANAGER);

        if (unitManagers != null && unitManagers.length > 0) {
            AID unitManager = unitManagers[0];

            AllocateUnit allocateUnit = new AllocateUnit();
            allocateUnit.setInitialPosition(getPosition());
            ACLMessage msg = new ACLMessage(ACLMessage.REQUEST);

            msg.setConversationId("request-resource-collection");
            msg.setLanguage(codec.getName());
            msg.setOntology(ontologyWOA.getName());
            msg.addReceiver(unitManager);

            try {
                getContentManager().fillContent(msg, new Action(unitManager, allocateUnit));
                send(msg);
                log.info(LOG_PREFIX + "Request Resource Collection");

                addBehaviour(new HandleResourceExploitationResponse());
            } catch (Exception e) {
                log.severe(LOG_PREFIX + "Failed to collection request message to UnitManager" + ": " + e.getMessage());
            }
        }
    }

    private class HandleResourceExploitationResponse extends CyclicBehaviour {

        @Override
        public void action() {

        }
    }
}

