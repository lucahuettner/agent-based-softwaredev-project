package es.upm.emse.absd.team2.agents.tribe.behaviours.unitcontroller;

import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.concepts.Building;
import es.upm.emse.absd.team2.agents.tribe.UnitController;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.core.behaviours.FSMBehaviour;
import jade.core.behaviours.OneShotBehaviour;
import jade.core.behaviours.SimpleBehaviour;


import java.util.Random;

public class UnitControllerFSM extends FSMBehaviour {

    private static final String STATE_WAITING_FOR_GAME_START = "WaitingForGameStart";
    private static final String STATE_SEND_MOVE = "SendMove";
    private static final String STATE_SEND_BUILD = "SendBuild";
    private static final String STATE_DECIDE_NEXT_ACTION = "DecideNextAction";
    private static final String STATE_WAIT_FOR_MESSAGE = "WaitForMessage";
    private static final String STATE_SEND_RESOURCE_REQUEST = "SendResourceRequest";

    private static final int[] DIRECTIONS = {1, 2, 3, 4, 5, 6};

    public UnitControllerFSM(UnitController agent) {
        super(agent);

        // Add states
        registerFirstState(new WaitingForGameStartState(agent), STATE_WAITING_FOR_GAME_START);
        registerState(new DecideNextAction(agent), STATE_DECIDE_NEXT_ACTION);
        registerState(new SendMoveRequest(agent), STATE_SEND_MOVE);
        registerState(new SendBuildRequest(agent), STATE_SEND_BUILD);
        registerState(new SendResourceRequest(agent), STATE_SEND_RESOURCE_REQUEST);
        registerState(new WaitForMessage(agent), STATE_WAIT_FOR_MESSAGE);

        // Define transitions
        registerDefaultTransition(STATE_WAITING_FOR_GAME_START, STATE_DECIDE_NEXT_ACTION);
        registerTransition(STATE_DECIDE_NEXT_ACTION, STATE_SEND_BUILD, 1);
        registerTransition(STATE_DECIDE_NEXT_ACTION, STATE_SEND_MOVE, 2);
        registerTransition(STATE_DECIDE_NEXT_ACTION, STATE_SEND_RESOURCE_REQUEST, 3);
        registerTransition(STATE_SEND_RESOURCE_REQUEST, STATE_WAIT_FOR_MESSAGE, 1);
        registerTransition(STATE_SEND_MOVE, STATE_WAIT_FOR_MESSAGE, 1);
        registerTransition(STATE_SEND_BUILD, STATE_WAIT_FOR_MESSAGE, 1);
        registerTransition(STATE_WAIT_FOR_MESSAGE, STATE_DECIDE_NEXT_ACTION, 1);
    }

    // Waiting for game start state
    private static class WaitingForGameStartState extends SimpleBehaviour {
        private final UnitController agent;

        public WaitingForGameStartState(UnitController agent) {
            this.agent = agent;
        }

        @Override
        public void action() {
            agent.logInfo("Waiting for game start...");
            if (agent.isGameStarted()) {
                agent.logInfo("Game has started!");
            } else {
                block(500);
            }
        }

        @Override
        public boolean done() {
            return agent.isGameStarted();
        }
    }

    private static class DecideNextAction extends OneShotBehaviour {
        private final UnitController agent;
        private int transition = 1;

        public DecideNextAction(UnitController agent) {
            this.agent = agent;
        }

        @Override
        public void action() {
            double rand = Math.random();
            if (rand < 0.1) {
                transition = 1; // Build
                agent.logInfo("Decided to build.");
            } else if (rand < 0.55) {
                transition = 3; // Resource request
                agent.logInfo("Decided to collect resources.");
            } else {
                transition = 2; // Move
                agent.logInfo("Decided to move.");
            }
            block(500);
        }

        @Override
        public int onEnd() {
            return transition;
        }
    }

    private static class SendMoveRequest extends OneShotBehaviour {
        private final UnitController agent;

        public SendMoveRequest(UnitController agent) {
            this.agent = agent;
        }

        @Override
        public void action() {
            Random random = new Random();
            int index = random.nextInt(DIRECTIONS.length);
            int direction = DIRECTIONS[index];
            agent.sendMoveRequest(direction);
            block(500);
        }

        @Override
        public int onEnd() {
            return 1;
        }
    }

    private static class SendBuildRequest extends OneShotBehaviour {
        private final UnitController agent;

        public SendBuildRequest(UnitController agent) {
            this.agent = agent;
        }

        @Override
        public void action() {
            //agent.logInfo("Sending build request...");
            agent.sendBuildRequest(Building.BuildingTypes.TOWN_HALL);
            block(500);
        }

        @Override
        public int onEnd() {
            return 1;
        }
    }

    private static class SendResourceRequest extends OneShotBehaviour {
        private final UnitController agent;

        public SendResourceRequest(UnitController agent) {
            this.agent = agent;
        }

        @Override
        public void action() {
            //agent.logInfo("Sending resource request...");
            agent.requestResourceExploitation();
            block(500);
        }

        @Override
        public int onEnd() {
            return 1;
        }
    }

    private static class WaitForMessage extends SimpleBehaviour {
        private final UnitController agent;
        private boolean done = false;
        private int nextTransition = 1;

        public WaitForMessage(UnitController agent) {
            this.agent = agent;
        }

        @Override
        public void onStart() {
            super.onStart();
            done = false;
        }

        @Override
        public void action() {
            //agent.logInfo("Checking if unit is free...");

            if (agent.isUnitFree()) {
                //agent.logInfo("Unit is free. Proceeding to next action.");
                done = true;
            } else {
                done = false;
                block(1000);
            }
        }

        @Override
        public boolean done() {
            //agent.logInfo("Checking if done..." + done);
            return done;
        }

        @Override
        public int onEnd() {
            agent.logInfo("Transitioning to DecideNextAction state.");
            return nextTransition;
        }
    }
}