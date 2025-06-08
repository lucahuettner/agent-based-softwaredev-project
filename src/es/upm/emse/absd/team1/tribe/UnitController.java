package es.upm.emse.absd.team1.tribe;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.concepts.Coordinate;
import es.upm.emse.absd.team1.tribe.behaviours.UnitControlller.*;
import es.upm.emse.absd.team1.tribe.model.ResourcesTribe;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.core.AID;
import jade.core.Agent;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.java.Log;

import static es.upm.emse.absd.Utils.*;

@Log
public class UnitController extends Agent {

    private final Codec codec = new SLCodec();
    private final Ontology ontology = OntologyWOA.getInstance();

    @Getter
    private final int blockingTimeExploitWood = 6000;
    @Getter
    private final int blockingTimeExploitStoneGold = 8000;

    @Getter
    private final int blockingTimeConstructTH = 10000;
    @Getter
    private final int blockingTimeConstructS = 5000;

    @Getter
    private final int blockingTimeUnitH = 8000;

    @Getter
    @Setter
    public int phase = 0;

    @Getter
    @Setter
    private Coordinate unitPosition;

    @Getter
    @Setter
    private ResourcesTribe resources;


    @Override
    protected void setup() {
        super.setup();
        resources = new ResourcesTribe();
        // Register ontology and language
        getContentManager().registerLanguage(codec);
        getContentManager().registerOntology(ontology);
        Utils.register(this, UNIT_CONTROLLER);

        log.info(ANSI_CYAN + getLocalName() + ": has entered into the system" + ANSI_RESETGRAY);
        AID unitManager = Utils.findAgentOrTerminate(this, UNIT_MANAGER, "UnitManager");
        AID phaseManager = Utils.findAgentOrTerminate(this,PHASE_MANAGER, "PhaseManager");

        // Add the behaviour
        addBehaviour(new UnitControllerSubscribeBehaviour(this, phaseManager));
        addBehaviour(new UnitControllerBehaviourUnitAllocation(this, unitManager));
        addBehaviour(new UnitControllerGamePhaseBehaviour(this, unitManager));

    }

    protected void takeDown() {
        Utils.deregister(this);
        log.info(ANSI_CYAN+getLocalName() + ": Deregistered from DF" + ANSI_RESETGRAY );
    }
}
