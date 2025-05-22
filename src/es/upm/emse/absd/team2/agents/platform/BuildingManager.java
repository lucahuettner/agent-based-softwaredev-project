package es.upm.emse.absd.team2.agents.platform;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.team2.Team2Utils;
import es.upm.emse.absd.team2.agents.platform.behaviours.buildingManager.HandleBuildingRequest;
import es.upm.emse.absd.team2.ontology.OntologyTeam2;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.core.Agent;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import lombok.extern.java.Log;

@Log
public class BuildingManager extends Agent {
    private static final String LOG_PREFIX = Utils.ANSI_AQUA_BLUE + "BuildingManager: ";

    private final Codec codec = new SLCodec();
    private final Ontology ontologyWOA = OntologyWOA.getInstance();
    private final Ontology ontologyTeam2 = OntologyTeam2.getInstance();

    @Override
    protected void setup() {
        getContentManager().registerLanguage(codec);
        getContentManager().registerOntology(ontologyWOA);
        getContentManager().registerOntology(ontologyTeam2);

        registerInYellowPages();

        MessageTemplate buildingRequestTemplate = MessageTemplate.and(
                MessageTemplate.MatchPerformative(ACLMessage.REQUEST),
                MessageTemplate.and(
                        MessageTemplate.MatchOntology(ontologyTeam2.getName()),
                        MessageTemplate.MatchConversationId(Team2Utils.FORWARD_CONSTRUCT_BUILDING)
                )
        );

        addBehaviour(new HandleBuildingRequest(this, buildingRequestTemplate, LOG_PREFIX));
    }

    private void registerInYellowPages() {
        if (Utils.register(this, Utils.BUILDING_MANAGER)) {
            log.info(LOG_PREFIX + "service registered in Yellow Pages.");
        } else {
            log.severe(LOG_PREFIX + "Failed to register service in Yellow Pages.");
        }
    }
}
