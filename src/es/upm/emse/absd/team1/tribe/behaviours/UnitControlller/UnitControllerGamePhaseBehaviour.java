package es.upm.emse.absd.team1.tribe.behaviours.UnitControlller;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.actions.*;
import es.upm.emse.absd.ontology.concepts.Building;
import es.upm.emse.absd.ontology.concepts.Destination;
import es.upm.emse.absd.ontology.concepts.Direction;
import es.upm.emse.absd.team1.tribe.UnitController;
import es.upm.emse.absd.team1.tribe.model.ResourcesTribe;
import jade.content.ContentElement;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.OntologyException;
import jade.content.onto.basic.Action;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.lang.acl.UnreadableException;
import lombok.extern.java.Log;

import static es.upm.emse.absd.Utils.*;

@Log
public class UnitControllerGamePhaseBehaviour extends CyclicBehaviour {

    //Conversation-ids
    public static final String MOVE = "Move";
    public static final String COLLECT = "CollectResource";
    public static final String BUILD = "Build";
    public static final String UNIT_CREATION = "UnitCreation";

    private final AID unitManager;
    private final UnitController unitController;
    private final Codec codec = new SLCodec();
    private final Ontology ontology = OntologyWOA.getInstance();
    private Direction chosenDirection;
    private int buildingsConstructed = 0;
    private String buildingCheck = "";


    public UnitControllerGamePhaseBehaviour(Agent a, AID unitManager) {
        this.unitController = (UnitController) a;
        this.unitManager = unitManager;
        this.chosenDirection = new Direction();
        this.chosenDirection.setDir(1);
    }


    @Override
    public void action() {
        if (unitController.getPhase() == 1) {
//            requestCollectResource();
//            requestConstruction();
//            requestNewUnit();
            requestUnitMovement();
        }else if(unitController.getPhase() == 2){
            unitController.doDelete();
        }
    }


    private void requestCollectResource() {
        ACLMessage msg = Utils.newMsg(this.getAgent(), ACLMessage.REQUEST);
        msg.addReceiver(unitManager);
        msg.setLanguage(codec.getName());
        msg.setOntology(ontology.getName());
        msg.setConversationId(COLLECT);
        CollectResource collectResource = new CollectResource();
        Action collectAction = new Action(unitManager, collectResource);
        try {
            this.getAgent().getContentManager().fillContent(msg, collectAction);
            this.getAgent().send(msg);
            log.info(ANSI_CYAN + this.getAgent().getLocalName() + ": Sent collect resource request to UnitManager: " + unitManager.getLocalName() + ANSI_RESETGRAY);
        } catch (Codec.CodecException | OntologyException ce) {
            log.warning(ANSI_RED + this.getAgent().getLocalName() + ": something went wrong with the ontology..." + ANSI_RESETGRAY);
            log.warning(ce.getMessage());
        }
        waitForFirstResponseCollectUnitManager();
    }

    private void waitForFirstResponseCollectUnitManager(){
        ACLMessage msg = this.getAgent().blockingReceive(
                MessageTemplate.and(
                        MessageTemplate.MatchLanguage(codec.getName()),
                        MessageTemplate.and(
                                MessageTemplate.MatchOntology(ontology.getName()),
                                MessageTemplate.and(
                                        MessageTemplate.MatchSender(unitManager),
                                        MessageTemplate.and(
                                                MessageTemplate.MatchConversationId(COLLECT),
                                                MessageTemplate.or(
                                                        MessageTemplate.MatchPerformative(ACLMessage.AGREE),
                                                        MessageTemplate.or(
                                                                MessageTemplate.MatchPerformative(ACLMessage.NOT_UNDERSTOOD),
                                                                MessageTemplate.or(
                                                                        MessageTemplate.MatchPerformative(ACLMessage.FAILURE),
                                                                        MessageTemplate.MatchPerformative(ACLMessage.REFUSE)
                                                                )
                                                        )
                                                )
                                        )
                                )
                        )
                )
        );
        switch (msg.getPerformative()){
            case ACLMessage.AGREE:
                log.info(ANSI_CYAN+this.getAgent().getLocalName()+": Received AGREE"+ ANSI_RESETGRAY);
                waitForSecondResponseCollectUnitManager();
                break;
            case ACLMessage.NOT_UNDERSTOOD:
                log.severe(ANSI_RED+this.getAgent().getLocalName()+": Not understood received"+ANSI_RESETGRAY);
                break;
            case ACLMessage.REFUSE:
                log.severe(ANSI_CYAN+this.getAgent().getLocalName()+": Refuse received"+ANSI_RESETGRAY);
                break;
            case ACLMessage.FAILURE:
                log.severe(ANSI_CYAN + this.getAgent().getLocalName()+": Failure received"+ANSI_RESETGRAY);
                break;
        }
    }

    private void waitForSecondResponseCollectUnitManager() {
        ACLMessage msg = this.getAgent().blockingReceive(
                MessageTemplate.and(
                        MessageTemplate.MatchLanguage(codec.getName()),
                        MessageTemplate.and(
                                MessageTemplate.MatchOntology(ontology.getName()),
                                MessageTemplate.and(
                                        MessageTemplate.MatchSender(unitManager),
                                        MessageTemplate.MatchConversationId(COLLECT)
                                )
                        )

                )
        );

        switch (msg.getPerformative()){
            case ACLMessage.FAILURE:
                log.severe(ANSI_CYAN+this.getAgent().getLocalName()+": No resource or end of game"+ ANSI_RESETGRAY);
                break;
            case ACLMessage.INFORM:
                InformInitialResources resources = extractResources(msg);
                assert resources != null;
                if (resources.getGold() != null || resources.getWood() != null || resources.getStone() != null) {
                    checkExploitationType(resources);
                    updateResources(resources);
                    log.info(ANSI_CYAN + this.getAgent().getLocalName() + ": Received Wood: " + resources.getWood().getAmountW() + ", Stone: " + resources.getStone().getAmountS() + " Gold: " + resources.getGold().getAmountG() + ANSI_RESETGRAY);
                }else{
                    log.info(ANSI_CYAN + this.getAgent().getLocalName() + ": Received Nothing." + ANSI_RESETGRAY);
                }
                break;
        }
    }

    private void checkExploitationType(InformInitialResources resources) {
        if (resources.getWood().getAmountW() > 0) {
            try {
                Thread.sleep(unitController.getBlockingTimeExploitWood());
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        } else if (resources.getStone().getAmountS() > 0 || resources.getGold().getAmountG() > 0) {
            try {
                Thread.sleep(unitController.getBlockingTimeExploitStoneGold());
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        }
    }

    private void updateResources(InformInitialResources resourcesMsg){
        ResourcesTribe resources = unitController.getResources();
        resources.setGold(resources.getGold() + resourcesMsg.getGold().getAmountG());
        resources.setStone(resources.getStone() + resourcesMsg.getStone().getAmountS());
        resources.setWood(resources.getWood() + resourcesMsg.getWood().getAmountW());
    }

    private InformInitialResources extractResources(ACLMessage msg) {
        try {
            ContentElement ce = getAgent().getContentManager().extractContent(msg);
            if (ce instanceof Action agAction) {
                if (agAction.getAction() instanceof InformInitialResources resources) {
                    return resources;
                }
            }
        } catch (Codec.CodecException | OntologyException e) {
            log.warning(ANSI_RED + this.getAgent().getLocalName() + ": something went wrong with the register ontology...\n" + e.getMessage() + ANSI_RESETGRAY);
        }
        return null;
    }

    private void requestUnitMovement() {
        ACLMessage msg = new ACLMessage(ACLMessage.REQUEST);
        msg.addReceiver(unitManager);
        msg.setLanguage(codec.getName());
        msg.setOntology(ontology.getName());
        msg.setConversationId(MOVE);

        Direction direction = chooseNextDirection();
        Move move = new Move();

        move.setDest(direction);

        Action movementAction = new Action(unitManager, move);

        try {
            this.getAgent().getContentManager().fillContent(msg, movementAction);
            this.getAgent().send(msg);
            log.info(ANSI_CYAN + getAgent().getLocalName() + ": Sent movement request to UnitManager: " + unitManager.getLocalName() + ANSI_RESETGRAY);
            waitForResponseOfMovement();
        } catch (Codec.CodecException | OntologyException ce) {
            log.severe(ANSI_RED + getAgent().getLocalName() + ": something went wrong with the ontology... " + ANSI_RESETGRAY);
            log.warning(ce.getMessage());
        }


    }

    private void waitForResponseOfMovement() {
        MessageTemplate template = MessageTemplate.and(
                MessageTemplate.MatchLanguage(codec.getName()),
                MessageTemplate.and(
                        MessageTemplate.MatchOntology(ontology.getName()),
                        MessageTemplate.and(
                                MessageTemplate.MatchSender(unitManager),
                                MessageTemplate.MatchConversationId(MOVE)
                        )
                )
        );
        ACLMessage msg = null;

        while (msg == null){
            msg = this.getAgent().receive(template);
            if (msg != null){
                switch (msg.getPerformative()){
                    case ACLMessage.AGREE:
                        log.info(ANSI_CYAN+this.getAgent().getLocalName()+": Received AGREE"+ ANSI_RESETGRAY);
                        waitForSecondResponseOfMovement();
                        break;
                    case ACLMessage.NOT_UNDERSTOOD:
                        log.severe(ANSI_RED+this.getAgent().getLocalName()+": Not understood received"+ANSI_RESETGRAY);
                        break;
                    case ACLMessage.REFUSE:
                        log.severe(ANSI_CYAN+this.getAgent().getLocalName()+": Refuse received"+ANSI_RESETGRAY);
                        break;
                }
            }

        }
    }

    private void waitForSecondResponseOfMovement() {
        MessageTemplate template = MessageTemplate.and(
                MessageTemplate.MatchLanguage(codec.getName()),
                MessageTemplate.and(
                        MessageTemplate.MatchOntology(ontology.getName()),
                        MessageTemplate.and(
                                MessageTemplate.MatchSender(unitManager),
                                MessageTemplate.MatchConversationId(MOVE)
                        )
                )
        );
        ACLMessage msg = null;

        while (msg == null){
            msg = this.getAgent().receive(template);
            if (msg != null){
                switch (msg.getPerformative()){
                    case ACLMessage.FAILURE:
                        log.info(ANSI_CYAN+this.getAgent().getLocalName()+": No resource or end of game"+ ANSI_RESETGRAY);
                        break;
                    case ACLMessage.INFORM:
                        try {

                            ContentElement contentElement = getAgent().getContentManager().extractContent(msg);
                            if (contentElement instanceof Action action && action.getAction() instanceof Destination destination) {
                                Destination receiveDestination = destination;
                                unitController.setUnitPosition(receiveDestination.getNewDest());
                                log.info(ANSI_CYAN+this.getAgent().getLocalName()+": Received new destination: " + receiveDestination + ANSI_RESETGRAY);
                            }
                        } catch (Exception e) {
                            throw new RuntimeException(e);
                        }
                        break;
                }
            }

        }
    }


    private void requestConstruction() {
        ACLMessage msg = new ACLMessage(ACLMessage.REQUEST);
        msg.addReceiver(unitManager);
        msg.setLanguage(codec.getName());
        msg.setOntology(ontology.getName());
        msg.setConversationId(BUILD);

        ConstructBuilding constructBuilding = new ConstructBuilding();
        constructBuilding.setBuilding(chooseBuildingType());
        Action movementAction = new Action(unitManager, constructBuilding);

        try {
            this.getAgent().getContentManager().fillContent(msg, movementAction);
            this.getAgent().send(msg);
            log.info(ANSI_CYAN + getAgent().getLocalName() + ": Sent building construction request of a " + constructBuilding.getBuilding().getType() + " to UnitManager: " + unitManager.getLocalName() + ANSI_RESETGRAY);
            waitForFirstResponseOfConstruction();
        } catch (Codec.CodecException | OntologyException ce) {
            log.severe(ANSI_RED + getAgent().getLocalName() + ": something went wrong with the ontology... " + ANSI_RESETGRAY);
            log.warning(ce.getMessage());
        }
    }

    private void waitForFirstResponseOfConstruction() {
        ACLMessage msg = this.getAgent().blockingReceive(
                MessageTemplate.and(
                        MessageTemplate.MatchLanguage(codec.getName()),
                        MessageTemplate.and(
                                MessageTemplate.MatchOntology(ontology.getName()),
                                MessageTemplate.MatchSender(unitManager)
                        )
                )
        );
        switch (msg.getPerformative()){
            case ACLMessage.AGREE:
                log.info(ANSI_CYAN+this.getAgent().getLocalName()+": Received AGREE for construction"+ ANSI_RESETGRAY);
                waitForSecondResponseOfConstruction();
                break;
            case ACLMessage.NOT_UNDERSTOOD:
                log.severe(ANSI_RED+this.getAgent().getLocalName()+": Not understood received for construction"+ANSI_RESETGRAY);
                buildingsConstructed -= 1;
                break;
            case ACLMessage.REFUSE:
                log.severe(ANSI_CYAN+this.getAgent().getLocalName()+": Refuse received for construction"+ANSI_RESETGRAY);
                buildingsConstructed -= 1;
                break;
        }
    }

    private void waitForSecondResponseOfConstruction() {
        ACLMessage msg = this.getAgent().blockingReceive(
                MessageTemplate.and(
                        MessageTemplate.MatchLanguage(codec.getName()),
                        MessageTemplate.and(
                                MessageTemplate.MatchOntology(ontology.getName()),
                                MessageTemplate.and(
                                        MessageTemplate.MatchConversationId(BUILD),
                                        MessageTemplate.MatchSender(unitManager)
                                )

                        )
                )
        );

        switch (msg.getPerformative()){
            case ACLMessage.FAILURE:
                log.info(ANSI_CYAN+this.getAgent().getLocalName()+": No resource or end of game for construction, or not appropriate cell."+ ANSI_RESETGRAY);
                buildingsConstructed -= 1;
                break;
            case ACLMessage.INFORM:
                if (buildingCheck.equals(Building.BuildingTypes.TOWN_HALL)){
                    try {
                        Thread.sleep(unitController.getBlockingTimeConstructTH());
                    } catch (InterruptedException e) {
                        throw new RuntimeException(e);
                    }
                } else if (buildingCheck.equals(Building.BuildingTypes.STORE)) {
                    try {
                        Thread.sleep(unitController.getBlockingTimeConstructS());
                    } catch (InterruptedException e) {
                        throw new RuntimeException(e);
                    }
                }
                log.severe(ANSI_CYAN+this.getAgent().getLocalName()+": Received new building construction success."+ANSI_RESETGRAY);
                break;
        }
    }

    private void requestNewUnit() {
        ACLMessage msg = new ACLMessage(ACLMessage.REQUEST);
        msg.addReceiver(unitManager);
        msg.setLanguage(codec.getName());
        msg.setOntology(ontology.getName());
        msg.setConversationId(UNIT_CREATION);

        CreateUnit createUnit = new CreateUnit();
        Action createUnitAction = new Action(unitManager, createUnit);

        try {
            this.getAgent().getContentManager().fillContent(msg, createUnitAction);
            this.getAgent().send(msg);
            log.info(ANSI_CYAN + getAgent().getLocalName() + ": Sent a create new unit request to UnitManager: " + unitManager.getLocalName() + ANSI_RESETGRAY);
            waitForFirstResponseOfCreation();
        } catch (Codec.CodecException | OntologyException ce) {
            log.severe(ANSI_RED + getAgent().getLocalName() + ": something went wrong with the ontology... " + ANSI_RESETGRAY);
            log.warning(ce.getMessage());
        }
    }

    private void waitForFirstResponseOfCreation() {
        ACLMessage msg = this.getAgent().blockingReceive(
                MessageTemplate.and(
                        MessageTemplate.MatchLanguage(codec.getName()),
                        MessageTemplate.and(
                                MessageTemplate.and(
                                        MessageTemplate.MatchOntology(ontology.getName()),
                                        MessageTemplate.MatchSender(unitManager)
                                ),
                                MessageTemplate.MatchConversationId(UNIT_CREATION)
                        )
                )
        );
        switch (msg.getPerformative()){
            case ACLMessage.AGREE:
                log.info(ANSI_CYAN+this.getAgent().getLocalName()+": Received AGREE for creation"+ ANSI_RESETGRAY);
                waitForSecondResponseOfCreation();
                break;
            case ACLMessage.NOT_UNDERSTOOD:
                log.severe(ANSI_RED+this.getAgent().getLocalName()+": Not understood received for creation"+ANSI_RESETGRAY);
                break;
            case ACLMessage.REFUSE:
                log.severe(ANSI_CYAN+this.getAgent().getLocalName()+": Refuse received for creation"+ANSI_RESETGRAY);
                break;
            case ACLMessage.FAILURE:
                log.severe(ANSI_CYAN + this.getAgent().getLocalName()+": FAILURE received for creation"+ANSI_RESETGRAY);
        }
    }

    private void waitForSecondResponseOfCreation() {
        ACLMessage msg = this.getAgent().blockingReceive(
                MessageTemplate.and(
                        MessageTemplate.MatchLanguage(codec.getName()),
                        MessageTemplate.and(
                                MessageTemplate.and(
                                        MessageTemplate.MatchOntology(ontology.getName()),
                                        MessageTemplate.MatchSender(unitManager)
                                ),
                                MessageTemplate.MatchConversationId(UNIT_CREATION)
                        )
                )
        );
        try {
            switch (msg.getPerformative()) {
                case ACLMessage.FAILURE:
                    log.info(ANSI_CYAN + this.getAgent().getLocalName() + ": No resource or end of game for creation, or not appropriate cell." + ANSI_RESETGRAY);
                    break;
                case ACLMessage.INFORM:
                    log.info(ANSI_CYAN + this.getAgent().getLocalName() + ": Received success of unit creation." + ANSI_RESETGRAY);
                    Thread.sleep(unitController.getBlockingTimeUnitH());
                    break;
            }
        } catch (InterruptedException ce) {
        log.severe(ANSI_RED + getAgent().getLocalName() + ": something went wrong with the thread... " + ANSI_RESETGRAY);
        log.warning(ce.getMessage());
    }
    }

    private Building chooseBuildingType() {
        //Strategy: 1 Town Hall and 6 stores; Cyclic.
        Building building = new Building();

        int cyclePosition = buildingsConstructed % 7; // To know the step 1: Town Hall, 2-7: Stores and so on.
        if (cyclePosition == 0) {
            building.setType(Building.BuildingTypes.TOWN_HALL);
            buildingCheck = Building.BuildingTypes.TOWN_HALL; //For the timer
        } else {
            building.setType(Building.BuildingTypes.STORE);
            buildingCheck = Building.BuildingTypes.STORE;
        }

        buildingsConstructed++;
        return building;
    }

    private Direction chooseNextDirection() {
        // Get current time to seed some time-based decisions
        long currentTime = System.currentTimeMillis();

        // Base probability for different movement patterns
        double randomChance = 0.3;
        double continueChance = 0.4;
        double reverseChance = 0.1;

        // Random decision maker
        double decision = Math.random();

        // Create a new Direction object to return
        Direction nextDirection = new Direction();
        int dirValue;

        if (decision < randomChance) {
            // Completely random direction (1-6)
            dirValue = (int) (Math.random() * 6) + 1;
        } else if (decision < randomChance + continueChance) {
            // Continue in same direction
            dirValue = chosenDirection.getDir();
        } else if (decision < randomChance + continueChance + reverseChance) {
            // Reverse direction (opposite side of hexagon)
            // In a hexagon, opposite directions are 3 steps away (1→4, 2→5, 3→6)
            dirValue = ((chosenDirection.getDir() + 2) % 6) + 1;
        } else {
            // Slight change - move one direction clockwise or counter-clockwise
            boolean clockwise = (currentTime % 2 == 0); // Time-based decision

            if (clockwise) {
                dirValue = (chosenDirection.getDir() % 6) + 1;
            } else {
                dirValue = (chosenDirection.getDir() - 1 == 0) ? 6 : chosenDirection.getDir() - 1;
            }
        }

        nextDirection.setDir(dirValue);
        return nextDirection;
    }
}
