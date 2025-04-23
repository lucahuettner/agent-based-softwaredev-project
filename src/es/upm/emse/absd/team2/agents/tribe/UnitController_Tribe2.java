package es.upm.emse.absd.team2.agents.tribe;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import jade.content.lang.sl.SLCodec;
import jade.core.Agent;
import lombok.extern.java.Log;

@Log
public class UnitController_Tribe2 extends Agent {
    private static final String LOG_PREFIX = Utils.ANSI_GREEN + "UnitController: ";

    @Override
    protected void setup() {
        String localName = getLocalName();  // Expected format: UnitController_<tribeName>
        String tribeName = localName.contains("_") ? localName.split("_", 2)[1] : "Unknown";

        // Register language and ontology
        getContentManager().registerLanguage(new SLCodec());
        getContentManager().registerOntology(OntologyWOA.getInstance());

        registerInYellowPages(tribeName);

        log.info(LOG_PREFIX + "UnitController for tribe " + tribeName + " is ready.");

    }


    private void registerInYellowPages(String tribeName) {
        String serviceName = "UnitController_" + tribeName;
        if (Utils.register(this, serviceName)) {
            log.info(LOG_PREFIX + "Service registered in Yellow Pages as: " + serviceName);
        } else {
            log.severe(LOG_PREFIX + "Failed to register service in Yellow Pages.");
        }
    }
}
