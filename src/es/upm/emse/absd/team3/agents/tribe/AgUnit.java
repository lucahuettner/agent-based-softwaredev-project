package es.upm.emse.absd.team3.agents.tribe;

import static es.upm.emse.absd.Utils.*;

import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.concepts.Coordinate;
import es.upm.emse.absd.team3.agents.tribe.behaviours.CollectResourceBehaviour;
import es.upm.emse.absd.team3.agents.tribe.behaviours.UnitControllerBehaviour;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.core.Agent;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.java.Log;

@Log
public class AgUnit extends Agent {
    @Setter
    @Getter
    private Coordinate position;
    private final Codec codec   = new SLCodec();
    private final Ontology onto   = OntologyWOA.getInstance();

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
        getContentManager().registerOntology(onto);
        addBehaviour(new UnitControllerBehaviour(this));
        addBehaviour(new CollectResourceBehaviour());

    }
}
