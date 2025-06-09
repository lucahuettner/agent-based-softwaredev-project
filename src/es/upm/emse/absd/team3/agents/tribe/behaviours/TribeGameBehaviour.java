package es.upm.emse.absd.team3.agents.tribe.behaviours;

import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.actions.AssignNewUnit;
import es.upm.emse.absd.ontology.actions.DistributeMap;
import es.upm.emse.absd.ontology.actions.InformNewBuilding;
import es.upm.emse.absd.ontology.actions.RevealCell;
import es.upm.emse.absd.ontology.concepts.Building;
import es.upm.emse.absd.team3.agents.tribe.AgTribeController;

import jade.content.ContentElement;
import jade.content.onto.Ontology;
import jade.content.onto.basic.Action;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.core.AID;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;

import lombok.extern.java.Log;

import static es.upm.emse.absd.Utils.*;

/**
 * Main game loop behaviour for the tribe controller.
 *
 * After startup, this CyclicBehaviour listens indefinitely for INFORM messages
 * (wrapped in the SLCodec + OntologyWOA) and handles:
 *   1) AssignNewUnit     – registers new unit AIDs and assigns them an initial directive
 *   2) DistributeMap     – updates the map dimensions in the tribe controller
 *   3) RevealCell        – adds newly revealed cells to the controller’s set
 *   4) InformNewBuilding – records new buildings and, if a STORE is built, reassigns any BUILD directives
 *
 */
@Log
public class TribeGameBehaviour extends CyclicBehaviour {
    private final AgTribeController tribeAgent;
    private final Codec   codec;
    private final Ontology ontology;

    // MessageTemplate: match INFORM + our SLCodec + OntologyWOA
    private final MessageTemplate mt;

    /**
     * Constructs the TribeGameBehaviour, registers SLCodec and WOA ontology
     * with the content manager, and builds a template matching INFORM messages
     * in that language and ontology.
     *
     * @param agent the AgTribeController owning this behaviour
     */
    public TribeGameBehaviour(AgTribeController agent) {
        super(agent);
        this.tribeAgent = agent;

        // Ensure the content manager knows about SL & OntologyWOA
        this.codec    = new SLCodec();
        this.ontology = OntologyWOA.getInstance();

        tribeAgent.getContentManager().registerLanguage(codec);
        tribeAgent.getContentManager().registerOntology(ontology);

        // Build a template to match only INFORM messages in our ontology
        mt = MessageTemplate.and(
                MessageTemplate.MatchPerformative(ACLMessage.INFORM),
                MessageTemplate.and(
                        MessageTemplate.MatchLanguage(codec.getName()),
                        MessageTemplate.MatchOntology(ontology.getName())
                )
        );
    }

    @Override
    public void action() {
        ACLMessage msg = myAgent.receive(mt);
        if (msg == null) {
            block();
            return;
        }

        try {
            ContentElement ce = tribeAgent.getContentManager().extractContent(msg);
            if (!(ce instanceof Action)) {
                log.warning(ANSI_YELLOW + tribeAgent.getLocalName() +
                        ": Received INFORM that is not wrapped in an Action.");
                return;
            }

            Action act = (Action) ce;
            Object actionType = act.getAction();

            // 1) AssignNewUnit → update unitIDs set
            if (actionType instanceof AssignNewUnit assignNewUnit) {
                // each AssignNewUnit contains a single AID unitID
                tribeAgent.getUnitIDs().add(assignNewUnit.getUnitID());
                log.info(ANSI_CYAN + tribeAgent.getLocalName() +
                        ": [AssignNewUnit] new unit added: " + assignNewUnit.getUnitID().getLocalName() +
                        "  (total units = " + tribeAgent.getUnitIDs().size() + ")");

                String firstDirective = tribeAgent.decideDirective(assignNewUnit.getUnitID());
                tribeAgent.assignDirective(assignNewUnit.getUnitID(), firstDirective);

                // 2) DistributeMap → update mapWidth, mapHeight
            } else if (actionType instanceof DistributeMap distributeMap) {
                // Assume DistributeMap has a Concept “mapSize” with getXValue() & getYValue()
                int w = distributeMap.getMapSize().getXValue();
                int h = distributeMap.getMapSize().getYValue();

                tribeAgent.setMapWidth(w);
                tribeAgent.setMapHeight(h);
                log.info(ANSI_CYAN + tribeAgent.getLocalName() +
                        ": [DistributeMap] mapSize = " + w + "×" + h);

                // 3) RevealCell → add to revealedCells
            } else if (actionType instanceof RevealCell revealCell) {
                // The cell concept itself (has getX(), getY(), etc.)
                // (assuming it implements equals()/hashCode() properly)
                tribeAgent.getRevealedCells().add(revealCell.getCellContent());
                // 4) InformNewBuilding → add to knownBuildings list
            } else if (actionType instanceof InformNewBuilding informNewBuilding) {
                tribeAgent.getKnownBuildings().add(informNewBuilding.getBuilding());

                // if a store, change directives
                if (informNewBuilding.getBuilding().getType().equals(Building.BuildingTypes.STORE)) {
                    for (AID unitId : tribeAgent.getUnitDirectives().keySet()) {
                        if (tribeAgent.getUnitDirectives().get(unitId).equals(AgTribeController.BUILD_DIRECTIVE)) {
                            String newDirective = tribeAgent.decideDirective(unitId);
                            tribeAgent.assignDirective(unitId, newDirective);
                            break;
                        }
                    }
                }

            } else {
                // (Optionally ignore InformInitialResources here, because
                // that was already handled in TribeStartupBehaviour)
                log.fine(ANSI_CYAN + tribeAgent.getLocalName() +
                        ": Received INFORM of an unexpected type: " +
                        actionType.getClass().getSimpleName());
            }

        } catch (Exception e) {
            log.severe(ANSI_CYAN + tribeAgent.getLocalName() +
                    ": Exception while parsing INFORM in TribeGameBehaviour: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
