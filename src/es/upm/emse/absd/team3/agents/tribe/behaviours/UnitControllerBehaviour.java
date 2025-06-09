package es.upm.emse.absd.team3.agents.tribe.behaviours;

import static es.upm.emse.absd.Utils.*;
import static es.upm.emse.absd.team3.agents.tribe.AgTribeController.*;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.actions.*;
import es.upm.emse.absd.ontology.concepts.Building;
import es.upm.emse.absd.ontology.concepts.Coordinate;
import es.upm.emse.absd.ontology.concepts.Direction;

import es.upm.emse.absd.team3.agents.tribe.AgUnitController;
import jade.content.ContentElement;
import jade.core.AID;
import jade.core.behaviours.*;
import jade.lang.acl.ACLMessage;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.basic.Action;
import jade.lang.acl.MessageTemplate;

import java.util.*;

import lombok.extern.java.Log;

/**
 * FSMBehaviour for individual unit controllers.
 * Manages the unit’s lifecycle through four states:
 *   - IDLE: Waits for initial allocation and sets starting position.
 *   - DECIDE_ACTION: Determines the next action (move, collect, construct, create)
 *     based on the current directive and past action success.
 *   - REQUEST_ACTION: Wraps the chosen action in an ACL message and sends it to the unit manager.
 *   - WAIT_FOR_RESULT: Waits for confirmation or failure from the unit manager and updates internal flags.
 */
@Log
public class UnitControllerBehaviour extends FSMBehaviour {
    private String lastAction;
    private boolean lastActionSucceeded;
    private final AgUnitController agUnitController;
    private int lastMoveDirection = -1;

    private boolean builtTownHall = false;
    private String chosenBuild;

    // Keep track of our own coordinates
    private int rawX = 1;
    private int rawY = 1;

    private final Set<Coordinate> exploredCoords = new HashSet<>();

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
    private static final String BUILD = "Build";
    private static final String UNIT_CREATION = "UnitCreation";

    // DataStore keys
    public static final String ACTION_KEY = "action";
    public static final String ACTION_OBJECT_KEY = "actionObject";
    public static final String CURRENT_POSITION = "currentPosition";

    /**
     * Constructs the FSM behaviour, initializes the DataStore by discovering the UNIT_MANAGER,
     * and registers the four states with their transitions.
     *
     * @param agent the AgUnitController instance that this behaviour belongs to
     */
    public UnitControllerBehaviour(AgUnitController agent) {
        super(agent);
        agUnitController = agent;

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

    /**
     * IDLE state: Waits for an INFORM from the UNIT_MANAGER containing the AllocateUnit action.
     * Extracts the initial position from the message, stores it, and marks the coordinate as explored.
     */
    private class IdleState extends OneShotBehaviour {
        @Override
        public void action() {

            log.info(ANSI_PURPLE + myAgent.getLocalName() + ": Entering idle state...");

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
                            log.info(ANSI_DARKGREEN + myAgent.getLocalName() + ": Received AllocateUnit msg with initial position");
                            Coordinate initialPosition = allocateUnit.getInitialPosition();
                            getDataStore().put(CURRENT_POSITION, initialPosition);
                            rawX = initialPosition.getXValue();
                            rawY = initialPosition.getYValue();
                            exploredCoords.add(initialPosition);
                        } else {
                            log.severe(ANSI_RED + myAgent.getLocalName() + ": BIG ERROR WE GOT AN UNEXPECTED MSG");
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            }

        }
    }

    /**
     * Determines which action this unit should perform next.
     * Maps the current directive to an action type, then applies simple retry logic:
     * If the last action failed and was COLLECT or CONSTRUCT, switch to MOVE.
     *
     * @return one of MOVE, COLLECT, CONSTRUCT, or CREATE
     */
    private String calculateAction() {
        String directive = agUnitController.getCurrentDirective();

        String chosen = MOVE;

        if (directive != null) {
            chosen = switch (directive) {
                case BUILD_DIRECTIVE  -> CONSTRUCT;
                case MINE_DIRECTIVE   -> COLLECT;
                case EXPLOIT_DIRECTIVE-> COLLECT;
                case EXPLORE_DIRECTIVE-> MOVE;
                default               -> MOVE;
            };
        }

        if (chosen.equals(lastAction) && Boolean.FALSE.equals(lastActionSucceeded)) {
            // Only “retry” logic if the failed action was CONSTRUCT or COLLECT:
            if (lastAction.equals(CONSTRUCT) || lastAction.equals(COLLECT)) {
                chosen = MOVE;
            }
        }

        lastAction = chosen;
        return chosen;

    }

    /**
     * DECIDE_ACTION state: Determines the next action (MOVE, COLLECT, CONSTRUCT, or CREATE)
     * based on the current directive from the AgUnitController and the result of the last action.
     * Stores the chosen action name under ACTION_KEY in the DataStore.
     */
    private class DecideActionState extends OneShotBehaviour {
        @Override
        public void action() {
            log.info(ANSI_PURPLE + myAgent.getLocalName() + ": Entering DecideAction state...");

            String action = calculateAction();

            getDataStore().put(ACTION_KEY, action);

            log.info(ANSI_PURPLE + myAgent.getLocalName() + ": Decided to perform action: " + action);
        }
    }

    /**
     * REQUEST_ACTION state: Wraps the action chosen in DECIDE_ACTION into an ACL REQUEST
     * using the OntologyWOA. Sends the message to the UNIT_MANAGER and waits for an initial reply
     * (AGREE, REFUSE, or NOT_UNDERSTOOD), setting the FSM transition accordingly.
     */
    private class RequestActionState extends SimpleBehaviour {
        private boolean done = false;
        private int transition = -1;

        @Override
        public void action() {
            log.info(ANSI_PURPLE + myAgent.getLocalName() + ": Entering RequestAction state...");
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
                switch (action){
                    case MOVE -> msg.setConversationId(MOVE);
                    case COLLECT -> msg.setConversationId(COLLECT);
                    case CONSTRUCT -> msg.setConversationId(BUILD);
                    case CREATE -> msg.setConversationId(UNIT_CREATION);
                }

                // Save action object for later use
                getDataStore().put(ACTION_OBJECT_KEY, actionWrapper.getAction());

                myAgent.getContentManager().fillContent(msg, actionWrapper);
                myAgent.send(msg);

                log.info(ANSI_PURPLE +  myAgent.getLocalName() + ": Sent request: " + action);
            } catch (Exception e) {
                e.printStackTrace();
                log.info(ANSI_RED + myAgent.getLocalName() + ": Error in generating action request: " + e.getMessage());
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

    /**
     * WAIT_FOR_RESULT state: Waits for an INFORM (success) or FAILURE from the UNIT_MANAGER
     * about the previously requested action. Updates lastActionSucceeded and builtTownHall flags as needed,
     * then sets the FSM transition based on the performative.
     */
    private class WaitForResultState extends SimpleBehaviour {
        private boolean done = false;
        private int transition = -1;

        @Override
        public void action() {
            log.info(ANSI_PURPLE + myAgent.getLocalName() + ": Entering WaitForResults state...");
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
                lastActionSucceeded = msg.getPerformative() == ACLMessage.INFORM;
                if (lastActionSucceeded && lastAction.equals(CONSTRUCT) && chosenBuild.equals(Building.BuildingTypes.TOWN_HALL)) {
                    builtTownHall = true;
                }
                log.info(ANSI_PURPLE + myAgent.getLocalName() + " Action result received: " + msg.getContent());
            } else {
                transition = ACLMessage.FAILURE;
                lastActionSucceeded = false;
                log.info(ANSI_RED + myAgent.getLocalName() + ": null message, using FAILURE transition");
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

    /**
     * Constructs a Move action object that chooses a direction to move in.
     * Prefers unvisited neighboring cells (not opposite of last move), otherwise picks a random allowed direction.
     * Updates rawX/rawY and exploredCoords accordingly.
     *
     * @return a Move instance with the chosen Direction set
     */
    private Move generateMoveAction() {
        String currentDirective = agUnitController.getCurrentDirective();
        if ((currentDirective != null && currentDirective.equals(BUILD_DIRECTIVE))) {
            return generateRandomNonOppositeMove();
        }

        List<Integer> allowedDirs   = new ArrayList<>();
        List<Integer> unvisitedDirs = new ArrayList<>();

        for (int dir = 1; dir <= 6; dir++) {
            if (lastMoveDirection != -1 && isOpposite(dir, lastMoveDirection)) {
                // Skip direct reverse
                continue;
            }
            // This direction is allowed; remember it
            allowedDirs.add(dir);

            int neighborX = rawX;
            int neighborY = rawY;
            switch (dir) {
                case 1 -> neighborX -= 2;
                case 2 -> { neighborY += 1; neighborX -= 1; }
                case 3 -> { neighborY += 1; neighborX += 1; }
                case 4 -> neighborX += 2;
                case 5 -> { neighborY -= 1; neighborX += 1; }
                case 6 -> { neighborY -= 1; neighborX -= 1; }
            }
            // Check if that raw neighbor is already visited
            Coordinate neighbor = new Coordinate();
            neighbor.setXValue(neighborX);
            neighbor.setYValue(neighborY);
            if (!exploredCoords.contains(neighbor)) {
                unvisitedDirs.add(dir);
            }
        }

        int chosenDir;
        Random rnd = new Random();

        if (!unvisitedDirs.isEmpty()) {
            // Prefer an unvisited raw neighbor
            chosenDir = unvisitedDirs.get(rnd.nextInt(unvisitedDirs.size()));
        } else if (!allowedDirs.isEmpty()) {
            // All allowed neighbors already in exploredCoords—pick any allowed
            chosenDir = allowedDirs.get(rnd.nextInt(allowedDirs.size()));
        } else {
            // Only possible if lastMoveDirection == -1 and we somehow filtered out all
            // six directions—this is extremely unlikely, but just in case:
            chosenDir = (new Random().nextInt(6) + 1);
        }

        switch (chosenDir) {
            case 1 -> rawX -= 2;
            case 2 -> { rawY += 1; rawX -= 1; }
            case 3 -> { rawY += 1; rawX += 1; }
            case 4 -> rawX += 2;
            case 5 -> { rawY -= 1; rawX += 1; }
            case 6 -> { rawY -= 1; rawX -= 1; }
        }

        // Record that new raw coordinate as visited
        Coordinate newlyVisited = new Coordinate();
        newlyVisited.setXValue(rawX);
        newlyVisited.setYValue(rawY);
        exploredCoords.add(newlyVisited);

        // Remember for next time so we won’t choose its opposite
        lastMoveDirection = chosenDir;

        // Build and return the Move object that instructs the Map Manager to move “dir = chosenDir”
        Direction direction = new Direction();
        direction.setDir(chosenDir);
        Move move = new Move();
        move.setDest(direction);
        return move;

    }

    /**
     * Generates a Move action that picks a random direction not opposite to the last move.
     *
     * @return a Move instance with a randomly chosen non-opposite Direction
     */
    private Move generateRandomNonOppositeMove() {
        Random rnd = new Random();
        int chosenDir;
        do {
            chosenDir = rnd.nextInt(6) + 1;
        } while (lastMoveDirection != -1 && isOpposite(chosenDir, lastMoveDirection));

        lastMoveDirection = chosenDir;
        Direction direction = new Direction();
        direction.setDir(chosenDir);
        Move move = new Move();
        move.setDest(direction);
        return move;
    }

    /**
     * In a six-direction hex grid, determines if two directions are opposites:
     * 1↔4, 2↔5, 3↔6.
     *
     * @param dirA first direction (1–6)
     * @param dirB second direction (1–6)
     * @return true if dirA and dirB are opposite, false otherwise
     */
    private boolean isOpposite(int dirA, int dirB) {
        // If dirA is 1, opposite is 4. If 2→5, 3→6, 4→1, 5→2, 6→3.
        if (dirA <= 3) {
            return dirB == dirA + 3;
        } else {
            return dirB == dirA - 3;
        }
    }

    /**
     * Constructs a ConstructBuilding action object.
     * Chooses TOWN_HALL first, then STORE for subsequent constructions.
     *
     * @return a ConstructBuilding instance with the chosen Building type
     */
    private ConstructBuilding generateConstructBuildingAction() {
        Building building = new Building();

        // strategic choice of building type
        if (builtTownHall) {
            chosenBuild = Building.BuildingTypes.STORE;
        } else {
            chosenBuild = Building.BuildingTypes.TOWN_HALL;
        }

        building.setType(chosenBuild);

        ConstructBuilding constructBuilding = new ConstructBuilding();
        constructBuilding.setBuilding(building);

        return constructBuilding;
    }


}
