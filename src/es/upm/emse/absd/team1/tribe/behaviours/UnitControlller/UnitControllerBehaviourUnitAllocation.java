package es.upm.emse.absd.team1.tribe.behaviours.UnitControlller;

import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.actions.AllocateUnit;
import es.upm.emse.absd.ontology.concepts.Coordinate;
import es.upm.emse.absd.team1.tribe.UnitController;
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
import lombok.Getter;
import lombok.extern.java.Log;

import static es.upm.emse.absd.Utils.ANSI_GREEN;
import static es.upm.emse.absd.Utils.ANSI_RED;
import static es.upm.emse.absd.Utils.ANSI_RESETGRAY;

@Log
public class UnitControllerBehaviourUnitAllocation extends CyclicBehaviour {
    private final Codec codec = new SLCodec();
    private final Ontology ontology = OntologyWOA.getInstance();
    private final AID unitManager;

    private UnitController unitController;

    public UnitControllerBehaviourUnitAllocation(Agent a, AID unitManager) {
        super(a);
        this.unitController = (UnitController) a;
        this.unitManager = unitManager;
    }

    @Override
    public void action() {
        try {
            MessageTemplate allocateTemplate = MessageTemplate.and(
                    MessageTemplate.MatchPerformative(ACLMessage.INFORM),
                    MessageTemplate.and(
                            MessageTemplate.MatchOntology(ontology.getName()),
                            MessageTemplate.and(
                                    MessageTemplate.MatchLanguage(codec.getName()),
                                    MessageTemplate.MatchSender(unitManager)
                            )
                    )
            );

            ACLMessage msg = this.getAgent().receive(allocateTemplate);
            if (msg != null) {
                log.info(ANSI_GREEN + this.getAgent().getLocalName() + ": Received allocation message" + ANSI_RESETGRAY);
                processAllocationMessage(msg);
            }
        } catch (Exception e) {
            log.severe(ANSI_RED + this.getAgent().getLocalName() + ": Error during action execution: " + e.getMessage() + ANSI_RESETGRAY);
        }
    }

    private void processAllocationMessage(ACLMessage msg) {
        try {
            ContentElement ce = this.getAgent().getContentManager().extractContent(msg);
            if (ce instanceof Action action) {
                if (action.getAction() instanceof AllocateUnit allocateUnit) {
                     unitController.setUnitPosition(allocateUnit.getInitialPosition());
                    log.info(ANSI_GREEN + this.getAgent().getLocalName() + ": Unit allocated at position: " + unitController.getUnitPosition() + ANSI_RESETGRAY);
                }
            }
        } catch (OntologyException | jade.content.lang.Codec.CodecException e) {
            log.severe(ANSI_RED + this.getAgent().getLocalName() + ": Error processing allocation message: " + e.getMessage() + ANSI_RESETGRAY);
        }
    }
}
