package es.upm.emse.absd.team2.agents.tribe;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.actions.*;
import es.upm.emse.absd.ontology.concepts.Building;
import es.upm.emse.absd.ontology.concepts.Coordinate;
import es.upm.emse.absd.ontology.concepts.Direction;
import es.upm.emse.absd.team2.agents.tribe.behaviours.MoveBehaviour;
import es.upm.emse.absd.team2.agents.tribe.behaviours.RequestBuildBehaviour;
import es.upm.emse.absd.team2.agents.tribe.behaviours.RequestUnitCreationBehaviour;
import es.upm.emse.absd.team2.agents.tribe.behaviours.unitcontroller.UnitControllerFSM;
import es.upm.emse.absd.team2.helpers.PhaseSubscriptionHelper;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.basic.Action;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.core.behaviours.OneShotBehaviour;
import jade.core.behaviours.SequentialBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.java.Log;

@Log
@Data
public class UnitController extends Agent {
    private String LOG_PREFIX;
    private final Codec codec = new SLCodec();
    private final Ontology ontologyWOA = OntologyWOA.getInstance();
    private String tribeName = "Unknown";
    private AID unitManager;
    private int currentPhase = 0;
    private volatile boolean gameStarted = false;
    private volatile boolean isUnitFree = true;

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
        addBehaviour(new HandleResourceExploitationResponse());
        addBehaviour(new UnitControllerFSM(this));

//        SequentialBehaviour seq = new SequentialBehaviour(this);
//        seq.addSubBehaviour(new HandleAllocationMessages(this));
//        seq.addSubBehaviour(new OneShotBehaviour() {
//            @Override
//            public void action() {
//                try {
//                    // waiting for a random delay so the unitmanagers don't have the same message ids (time based ids)
//                    long randomDelay = (long) (Math.random() * 1000); // Random delay between 0 and 1000 ms
//                    Thread.sleep(randomDelay);
//                } catch (InterruptedException e) {
//                    log.warning(LOG_PREFIX + "Random delay interrupted: " + e.getMessage());
//                    Thread.currentThread().interrupt();
//                }
//                sendBuildRequest(Building.BuildingTypes.TOWN_HALL);
//                //sendMoveRequest(1);
//                //requestResourceExploitation();
//                //sendCreateUnitRequest();
//            }
//        });
//        addBehaviour(seq);

        unitManager = searchUnitManager();


        PhaseSubscriptionHelper.subscribeToPhaseManager(
                this,
                ontologyWOA,
                codec,
                LOG_PREFIX,
                this::onPhaseChanged
        );

        log.info(LOG_PREFIX + "UnitController for tribe " + tribeName + " is ready.");

    }

    public void logInfo(String message) {
        log.info(LOG_PREFIX + message);
    }

    public boolean isGameStarted() {
        return gameStarted;
    }

    private void setGameStarted(boolean started) {
        this.gameStarted = started;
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
                setGameStarted(true);
                break;
            case 2:
                log.info(LOG_PREFIX + "Results phase started.");
                doDelete();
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

    public void sendMoveRequest(int direction) {
        try {
            //Build the Move action
            Move move = new Move();
            Direction dir = new Direction();
            dir.setDir(direction);
            move.setDest(dir);

            //Create the REQUEST message
            ACLMessage request = new ACLMessage(ACLMessage.REQUEST);
            request.addReceiver(unitManager);
            request.setOntology(ontologyWOA.getName());
            request.setLanguage(codec.getName());
            request.setConversationId(Utils.MOVE);
            getContentManager().fillContent(request, new Action(unitManager, move));

            //Add behavior to send the request and handle the response
            addBehaviour(new MoveBehaviour(this, request, LOG_PREFIX));

        } catch (Exception e) {
            log.severe(LOG_PREFIX + "Failed to send move request: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void sendBuildRequest(String buildingType) {
        try {
            ConstructBuilding constructBuilding = new ConstructBuilding();
            Building building = new Building();
            building.setType(buildingType);
            constructBuilding.setBuilding(building);

            //Create the REQUEST message
            ACLMessage request = new ACLMessage(ACLMessage.REQUEST);
            request.addReceiver(unitManager);
            request.setOntology(ontologyWOA.getName());
            request.setLanguage(codec.getName());
            request.setConversationId(Utils.BUILD);
            getContentManager().fillContent(request, new Action(unitManager, constructBuilding));

            //Add behavior to send the request and handle the response
            addBehaviour(new RequestBuildBehaviour(this, request, LOG_PREFIX));

        } catch (Exception e) {
            log.severe(LOG_PREFIX + "Failed to send building request: " + e.getMessage());
            e.printStackTrace();
        }

    }

    private void sendCreateUnitRequest() {
        try {
            CreateUnit createUnit = new CreateUnit();

            //Create the REQUEST message
            ACLMessage request = new ACLMessage(ACLMessage.REQUEST);
            request.addReceiver(unitManager);
            request.setOntology(ontologyWOA.getName());
            request.setLanguage(codec.getName());
            request.setConversationId(Utils.UNIT_CREATION);
            getContentManager().fillContent(request, new Action(unitManager, createUnit));

            //Add behavior to send the request and handle the response

            send(request);
            log.info(LOG_PREFIX + "sending unit creation request");

            addBehaviour(new RequestUnitCreationBehaviour(this, request, LOG_PREFIX));


        } catch (Exception e) {
            log.severe(LOG_PREFIX + "Failed to send building request: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private class HandleAllocationMessages extends OneShotBehaviour {

        private UnitController controller;

        public HandleAllocationMessages(UnitController controller) {
            this.controller = controller;
        }

        @Override
        public void action() {
            MessageTemplate mt = MessageTemplate.and(
                    MessageTemplate.and(
                            MessageTemplate.MatchPerformative(ACLMessage.INFORM),
                            MessageTemplate.MatchOntology(ontologyWOA.getName())
                    ),
                    MessageTemplate.MatchConversationId(Utils.ALLOCATE_UNIT_INFORM)
            );


            ACLMessage msg = myAgent.blockingReceive(mt);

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

    public void requestResourceExploitation() {
        AID[] unitManagers = Utils.searchDF(this, Utils.UNIT_MANAGER);

        if (unitManagers != null && unitManagers.length > 0) {
            AID unitManager = unitManagers[0];

            CollectResource collectResource = new CollectResource();
            ACLMessage msg = new ACLMessage(ACLMessage.REQUEST);

            msg.setLanguage(codec.getName());
            msg.setOntology(ontologyWOA.getName());
            msg.addReceiver(unitManager);
            msg.setConversationId(Utils.COLLECT);

            try {
                getContentManager().fillContent(msg, new Action(unitManager, collectResource));
                send(msg);
                log.info(LOG_PREFIX + "Request Resource Collection");
                setUnitFree(false);


            } catch (Exception e) {
                log.severe(LOG_PREFIX + "Failed to collection request message to UnitManager" + ": " + e.getMessage());
            }
        }
    }

    public class HandleResourceExploitationResponse extends CyclicBehaviour {

        @Override
        public void action() {
            ACLMessage msg = myAgent.receive(
                    MessageTemplate.and(
                            MessageTemplate.MatchConversationId(Utils.COLLECT),
                            MessageTemplate.MatchOntology(ontologyWOA.getName())
                    )
            );

            if (msg != null) {
                if (msg.getPerformative() == ACLMessage.INFORM) {
                    log.info(LOG_PREFIX + "RESOURCE EXTRACTION completed. Unit is unblocked.");
                    setUnitFree(true);
                } else if (msg.getPerformative() == ACLMessage.REFUSE) {
                    log.warning(LOG_PREFIX + "RESOURCE EXTRACTION refused. Handling fallback...");
                    setUnitFree(true);
                } else if (msg.getPerformative() == ACLMessage.FAILURE) {
                    log.warning(LOG_PREFIX + "RESOURCE EXTRACTION failed. Reason: " + msg.getContent());
                    setUnitFree(true);
                } else if (msg.getPerformative() == ACLMessage.NOT_UNDERSTOOD) {
                    log.warning(LOG_PREFIX + "RESOURCE EXTRACTION request not understood: " + msg.getContent());
                    setUnitFree(true);
                }
            } else {
                block();
            }
        }
    }
}

