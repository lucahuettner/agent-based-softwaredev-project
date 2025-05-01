package es.upm.emse.absd.team2.agents.platform;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.team2.ontology.OntologyTeam2;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.core.Agent;
import lombok.extern.java.Log;

import static es.upm.emse.absd.Utils.ANSI_MAGENTA;
import static es.upm.emse.absd.Utils.REGISTRATION_MANAGER;

@Log
public class ResourceManager extends Agent {
    private static final String LOG_PREFIX = ANSI_MAGENTA + "RegistrationManager: "; //TODO change color

    private final Codec codec = new SLCodec();
    private final Ontology ontologyWOA = OntologyWOA.getInstance();
    private final Ontology ontologyTeam2 = OntologyTeam2.getInstance();

    @Override
    protected void setup() {
        getContentManager().registerLanguage(codec);
        getContentManager().registerOntology(ontologyWOA);
        getContentManager().registerOntology(ontologyTeam2);

        registerInYellowPages();


    }

    private void registerInYellowPages() {
        if (Utils.register(this, REGISTRATION_MANAGER)) {
            log.info("Resource Manager service registered in Yellow Pages.");
        } else {
            log.severe("Failed to register Resource Manager service in Yellow Pages.");
        }
    }
}
