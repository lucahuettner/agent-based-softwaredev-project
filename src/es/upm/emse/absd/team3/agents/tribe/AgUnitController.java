package es.upm.emse.absd.team3.agents.tribe;

import static es.upm.emse.absd.Utils.*;

import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.concepts.Coordinate;
import es.upm.emse.absd.team3.agents.tribe.behaviours.PhaseListenerBehaviour;
import es.upm.emse.absd.team3.agents.tribe.behaviours.UnitControllerBehaviour;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.core.Agent;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.java.Log;

@Log
public class AgUnitController extends Agent {
    @Setter
    @Getter
    private Coordinate position;
    private final Codec codec = new SLCodec();
    private final Ontology ontology = OntologyWOA.getInstance();
    private boolean hasFSM = false;

    @Override
    protected void setup() {
        log.info(ANSI_CYAN + getLocalName() + ": starting up…" + ANSI_RESET);
        if (register(this, UNIT_CONTROLLER)) {
            log.info(ANSI_GREEN + getLocalName()
                    + ": registered in DF as '" + UNIT_CONTROLLER + "'" + ANSI_RESET);
        } else {
            log.severe(ANSI_RED + getLocalName()
                    + ": failed to register DF as '" + UNIT_CONTROLLER + "'" + ANSI_RESET);
        }

        getContentManager().registerLanguage(codec);
        getContentManager().registerOntology(ontology);

        addBehaviour(new PhaseListenerBehaviour(this) {
            @Override
            protected void onPhaseAdvance(int phase) {
                switch(phase) {
                    case 1 -> {
                        if (!hasFSM) {
                            log.info(getLocalName() + ": Match phase started. Launching FSM.");
                            UnitControllerBehaviour fsm = new UnitControllerBehaviour(myAgent);
                            myAgent.addBehaviour(fsm);
                            hasFSM = true;
                        }
                    }
                    case 2 -> {
                        deregister(myAgent);
                        log.info(myAgent.getLocalName() + ": Score phase started, deleting unit agent.");
                        myAgent.doDelete();
                    }
                }
            }
        });

    }
}
