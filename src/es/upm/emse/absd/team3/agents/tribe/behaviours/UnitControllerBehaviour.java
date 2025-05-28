package es.upm.emse.absd.team3.agents.tribe.behaviours;

import static es.upm.emse.absd.Utils.*;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.actions.*;
import es.upm.emse.absd.ontology.concepts.Building;
import es.upm.emse.absd.ontology.concepts.Coordinate;
import es.upm.emse.absd.ontology.concepts.Direction;

import jade.content.ContentElement;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.*;
import jade.lang.acl.ACLMessage;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.basic.Action;
import jade.lang.acl.MessageTemplate;

import java.util.Random;
import lombok.extern.java.Log;

@Log
public class UnitControllerBehaviour extends FSMBehaviour {

    // State names
    private static final String IDLE = "IDLE";
    private static final String DECIDE = "DECIDE_ACTION";
    private static final String REQUEST = "REQUEST_ACTION";
    private static final String WAIT = "WAIT_FOR_RESULT";

    // Unit Actions
    private static final String MOVE = "Move";
    private static final String COLLECT = "CollectResource";
    private static final String CONSTRUCT = "ConstructBuilding";
    private static final String CREATE = "CreateUnit";

    // DataStore keys
    public static final String ACTION_KEY = "action";
    public static final String ACTION_OBJECT_KEY = "actionObject";
    public static final String CURRENT_POSITION = "currentPosition";
    
    public UnitControllerBehaviour(Agent agent) {
        super(agent);

        DataStore ds = new DataStore();

        AID[] unitManagers;
        do {
            unitManagers = searchDF(agent, UNIT_MANAGER);
        } while (unitManagers == null || unitManagers.length < 1);
        AID unitManager = unitManagers[0];
        ds.put(UNIT_MANAGER, unitManager);

        setDataStore(ds);

        // Create state instances and assign DataStore
        IdleState idle = new IdleState();
        DecideActionState decide = new DecideActionState();
        RequestActionState request = new RequestActionState();
        WaitForResultState wait = new WaitForResultState();

        idle.setDataStore(ds);
        decide.setDataStore(ds);
        request.setDataStore(ds);
        wait.setDataStore(ds);

        // Register states
        registerFirstState(idle, IDLE);
        registerState(decide, DECIDE);
        registerState(request, REQUEST);
        registerState(wait, WAIT);

        // Transitions
        registerDefaultTransition(IDLE, DECIDE);
        registerDefaultTransition(DECIDE, REQUEST);

        registerTransition(REQUEST, IDLE, ACLMessage.REFUSE);
        registerTransition(REQUEST, IDLE, ACLMessage.NOT_UNDERSTOOD);
        registerTransition(REQUEST, WAIT, ACLMessage.AGREE);

        registerTransition(WAIT, IDLE, ACLMessage.INFORM);
        registerTransition(WAIT, IDLE, ACLMessage.FAILURE);



    }

    // IDLE state
    private class IdleState extends OneShotBehaviour {
        @Override
        public void action() {

            log.info(myAgent.getLocalName() + ": Entering idle state...");

            Coordinate currentPos = (Coordinate) getDataStore().get(CURRENT_POSITION);
            if (currentPos == null) {
                AID unitManager = (AID) getDataStore().get(UNIT_MANAGER);
                ACLMessage msg = myAgent.blockingReceive(MessageTemplate.and(
                        MessageTemplate.MatchSender(unitManager),
                        MessageTemplate.MatchPerformative(ACLMessage.INFORM)
                ));
                if (msg != null) {
                    try {
                        ContentElement ce = myAgent.getContentManager().extractContent(msg);
                        if (ce instanceof Action action && action.getAction() instanceof AllocateUnit allocateUnit) {
                            log.info(myAgent.getLocalName() + ": Received AllocateUnit msg with initial position");
                            Coordinate initialPosition = allocateUnit.getInitialPosition();
                            getDataStore().put(CURRENT_POSITION, initialPosition);
                        } else {
                            // TODO: add more handling for this case
                            log.severe(myAgent.getLocalName() + ": BIG ERROR WE GOT AN UNEXPECTED MSG");
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            }

        }
    }

    // DECIDE_ACTION state
    private class DecideActionState extends OneShotBehaviour {
        @Override
        public void action() {
            log.info(myAgent.getLocalName() + ": Entering DecideAction state...");
            int choice = new Random().nextInt(4); // TODO: Strategic decision logic

//            choice = 0; // FOR TESTING
            String action = switch (choice) {
                case 0 -> MOVE;
                case 1 -> COLLECT;
                case 2 -> CONSTRUCT;
                case 3 -> CREATE;
                default -> MOVE;
            };

            getDataStore().put(ACTION_KEY, action);

            log.info(myAgent.getLocalName() + ": Decided to perform action: " + action);
        }
    }

    // REQUEST_ACTION state
    private class RequestActionState extends SimpleBehaviour {
        private boolean done = false;
        private int transition = -1;

        @Override
        public void action() {
            log.info(myAgent.getLocalName() + ": Entering RequestAction state...");
            String action = (String) getDataStore().get(ACTION_KEY);
            AID unitManager = (AID) getDataStore().get(UNIT_MANAGER);

            ACLMessage msg = newMsg(myAgent, ACLMessage.REQUEST);
            msg.addReceiver(unitManager);
            msg.setLanguage(new SLCodec().getName());
            msg.setOntology(OntologyWOA.getInstance().getName());

            try {
                Action actionWrapper = switch (action) {
                    case MOVE -> new Action(myAgent.getAID(), generateMoveAction());
                    case COLLECT -> new Action(myAgent.getAID(), new CollectResource());
                    case CONSTRUCT -> new Action(myAgent.getAID(), generateConstructBuildingAction());
                    case CREATE -> new Action(myAgent.getAID(), new CreateUnit());
                    default -> throw new IllegalStateException("Unknown action: " + action);
                };

                // Save action object for later use
                getDataStore().put(ACTION_OBJECT_KEY, actionWrapper.getAction());

                myAgent.getContentManager().fillContent(msg, actionWrapper);
                myAgent.send(msg);

                log.info(myAgent.getLocalName() + ": Sent request: " + action);
            } catch (Exception e) {
                e.printStackTrace();
                log.info(myAgent.getLocalName() + ": Error in generating action request: " + e.getMessage());
                transition = ACLMessage.NOT_UNDERSTOOD;
                done = true;
                return;
            }

            // Wait for initial reply
            ACLMessage reply = myAgent.blockingReceive(MessageTemplate.and(
                        MessageTemplate.MatchSender(unitManager),
                        MessageTemplate.or(
                                MessageTemplate.MatchPerformative(ACLMessage.NOT_UNDERSTOOD),
                                MessageTemplate.or(
                                        MessageTemplate.MatchPerformative(ACLMessage.REFUSE),
                                        MessageTemplate.MatchPerformative(ACLMessage.AGREE)
                                )
                        )
                    )
                );
            if (reply != null) {
                transition = reply.getPerformative();
            } else {
                transition = ACLMessage.NOT_UNDERSTOOD;
            }

            done = true;
        }

        @Override
        public boolean done() {
            return done;
        }

        @Override
        public int onEnd() {
            return transition;
        }
    }

    // WAIT_FOR_RESULT state
    private class WaitForResultState extends SimpleBehaviour {
        private boolean done = false;
        private int transition = -1;

        @Override
        public void action() {
            log.info(myAgent.getLocalName() + ": Entering WaitForResults state...");
            AID unitManager = (AID) getDataStore().get(UNIT_MANAGER);
            ACLMessage msg = myAgent.blockingReceive(
                    MessageTemplate.and(
                            MessageTemplate.MatchSender(unitManager),
                            MessageTemplate.or(
                                    MessageTemplate.MatchPerformative(ACLMessage.INFORM),
                                    MessageTemplate.MatchPerformative(ACLMessage.FAILURE)
                            )
                    )
            );

            if (msg != null) {
                transition = msg.getPerformative();
                log.info(myAgent.getLocalName() + " Action result received: " + msg.getContent());
                // TODO: handle INFORM that contains info such as new Destination
            } else {
                transition = ACLMessage.FAILURE;
                log.info(myAgent.getLocalName() + ": null message, using FAILURE transition");
            }

            done = true;
        }

        @Override
        public boolean done() {
            return done;
        }

        @Override
        public int onEnd() {
            return transition;
        }
    }

    private Move generateMoveAction() {
        Direction direction = new Direction();

        // TODO: more strategic choice, maybe track where the unit has been and use that
        int whereToMove = new Random().nextInt(6) + 1; // [1, 6]

        direction.setDir(whereToMove);

        Move move = new Move();
        move.setDest(direction);

        return move;

    }

    private ConstructBuilding generateConstructBuildingAction() {
        Building building = new Building();

        // TODO: strategic choice of building type

        int buildChoice = new Random().nextInt(2);
//        buildChoice = 0;

        switch (buildChoice) {
            case 0 -> building.setType(Building.BuildingTypes.TOWN_HALL);
            case 1 -> building.setType(Building.BuildingTypes.STORE);
        }

        ConstructBuilding constructBuilding = new ConstructBuilding();
        constructBuilding.setBuilding(building);

        return constructBuilding;
    }


}
