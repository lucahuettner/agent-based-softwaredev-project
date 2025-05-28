package es.upm.emse.absd.team2.agents.tribe.behaviours.tribecontroller;

import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.actions.*;
import es.upm.emse.absd.ontology.concepts.*;
import jade.content.ContentElement;
import jade.content.onto.Ontology;
import jade.content.onto.basic.Action;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import lombok.extern.java.Log;

import static jade.lang.acl.MessageTemplate.MatchPerformative;

@Log
public class HandleInformsBehaviour extends CyclicBehaviour {
    private final Ontology ontologyWOA;
    private final String LOG_PREFIX;

    public HandleInformsBehaviour(Agent agent, String logPrefix, Ontology ontologyWOA) {
        super(agent);
        this.ontologyWOA = ontologyWOA;
        this.LOG_PREFIX = logPrefix;
    }

    @Override
    public void action() {
        MessageTemplate mt = MessageTemplate.and(
                MatchPerformative(ACLMessage.INFORM),
                MessageTemplate.MatchOntology(ontologyWOA.getName())
        );

        ACLMessage msg = myAgent.receive(mt);

        if (msg == null) {
            block();
            return;
        }

        log.info(LOG_PREFIX + "Informs behaviour received");

        try {
            ContentElement ce = myAgent.getContentManager().extractContent(msg);

            if (!(ce instanceof Action)) {
                log.warning(LOG_PREFIX + "Received INFORM message with content that is not an Action: " + ce);
                return;
            }

            Action action = (Action) ce;

            if (action.getAction() instanceof InformTribeResources informTribeResources) {
                handleInformTribeResources(informTribeResources);
            } else if (action.getAction() instanceof InformNewBuilding informNewBuilding) {
                handleNewBuildingInform(informNewBuilding);
            } else if (action.getAction() instanceof DistributeMap distributeMap) {
                handleDistributeMapInform(distributeMap);
            } else if (action.getAction() instanceof RevealCell revealCell) {
                handleRevealCellInform(revealCell);
            } else if (action.getAction() instanceof NewPhase newPhase) {
                handlePhaseInforms(newPhase);
            } else if (action.getAction() instanceof InformInitialResources initialResources) {
                handleInitialResources(initialResources);
            } else {
                log.warning(LOG_PREFIX + "Received INFORM message with unsupported action: " + action.getAction());
                return;
            }

        } catch (Exception e) {

        }
    }

    private void handleNewBuildingInform(InformNewBuilding informNewBuilding) {
        Building building = informNewBuilding.getBuilding();
        Cell cell = informNewBuilding.getCell();

        String buildingType = building.getType();
        Coordinate position = cell.getCoord();

        log.info(LOG_PREFIX + "New building constructed: " + buildingType +
                " at (" + position.getXValue() + ", " + position.getYValue() + ")");
    }

    private void handleDistributeMapInform(DistributeMap distributeMap) {
        Coordinate mapSize = distributeMap.getMapSize();

        int mapWidth = mapSize.getXValue();
        int mapHeight = mapSize.getYValue();
        log.info(LOG_PREFIX + "Received map dimensions: " + mapWidth + "x" + mapHeight);
    }

    private void handleRevealCellInform(RevealCell revealCell) {
        Cell cell = revealCell.getCellContent();
        Coordinate coord = cell.getCoord();
        String content = cell.getContent();

        log.info(LOG_PREFIX + "Cell revealed at (" + coord.getXValue() + ", " + coord.getYValue() +
                ") with content: " + content);
    }

    private void handleInformTribeResources(InformTribeResources informTribeResources) {
        log.info(LOG_PREFIX + "Received tribe resources inform: " + informTribeResources);
    }

    private void handlePhaseInforms(NewPhase newPhase) {
        log.info(LOG_PREFIX + "Received phase inform: " + newPhase.getPhase());
    }

    private void handleInitialResources(InformInitialResources initialResources) {
        Wood wood = initialResources.getWood();
        Gold gold = initialResources.getGold();
        Stone stone = initialResources.getStone();
        StorageCapacity storage = initialResources.getStorageCapacity();

        log.info(LOG_PREFIX + "Received initial resources: Gold=" + gold.getAmountG() +
                ", Wood=" + wood.getAmountW() +
                ", Stone=" + stone.getAmountS() +
                ", Storage=" + storage.getSize());
    }
}
