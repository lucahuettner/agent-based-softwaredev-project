package es.upm.emse.absd.team2.agents.platform;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.team2.Team2Utils;
import es.upm.emse.absd.team2.agents.platform.behaviours.buildingManager.HandleBuildingRequest;
import es.upm.emse.absd.team2.helpers.PhaseSubscriptionHelper;
import es.upm.emse.absd.team2.ontology.OntologyTeam2;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.core.AID;
import jade.core.Agent;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import lombok.Getter;
import lombok.extern.java.Log;

@Log
public class BuildingManager extends Agent {
    private static final String LOG_PREFIX = Utils.ANSI_AQUA_BLUE + "BuildingManager: ";

    @Getter
    private final Codec codec = new SLCodec();
    private final Ontology ontologyWOA = OntologyWOA.getInstance();
    @Getter
    private final Ontology ontologyTeam2 = OntologyTeam2.getInstance();
    private int currentPhase = 0;

    @Getter
    private AID tribeAccountantAID;

    @Override
    protected void setup() {
        getContentManager().registerLanguage(codec);
        getContentManager().registerOntology(ontologyWOA);
        getContentManager().registerOntology(ontologyTeam2);

        registerInYellowPages();
        searchTribeAccountant();

        PhaseSubscriptionHelper.subscribeToPhaseManager(
                this,
                ontologyWOA,
                codec,
                LOG_PREFIX,
                this::onPhaseChanged
        );

        MessageTemplate buildingRequestTemplate = MessageTemplate.and(
                MessageTemplate.MatchPerformative(ACLMessage.REQUEST),
                MessageTemplate.and(
                        MessageTemplate.MatchOntology(ontologyTeam2.getName()),
                        MessageTemplate.MatchConversationId(Team2Utils.FORWARD_CONSTRUCT_BUILDING)
                )
        );

        addBehaviour(new HandleBuildingRequest(this, buildingRequestTemplate, LOG_PREFIX));
    }

    private void onPhaseChanged(int newPhase) {
        currentPhase = newPhase;
        log.info(LOG_PREFIX + "New phase received in onPhaseChanged: " + newPhase);

        switch (newPhase) {
            case 1:
                log.info(LOG_PREFIX + "Match phase started.");
                break;
            case 2:
                log.info(LOG_PREFIX + "Results phase started.");
                break;
            default:
                log.severe(LOG_PREFIX + "Unknown phase received: " + newPhase);
        }
    }

    public boolean isResultPhase() {
        return currentPhase == 2;
    }

    private void registerInYellowPages() {
        if (Utils.register(this, Utils.BUILDING_MANAGER)) {
            log.info(LOG_PREFIX + "service registered in Yellow Pages.");
        } else {
            log.severe(LOG_PREFIX + "Failed to register service in Yellow Pages.");
        }
    }

    private void searchTribeAccountant() {
        AID[] tribeAccountants = Utils.searchDF(this, Utils.TRIBE_ACCOUNTANT);

        if (tribeAccountants != null && tribeAccountants.length > 0) {
            tribeAccountantAID = tribeAccountants[0];
            log.info(LOG_PREFIX + "Found TribeAccountant: " + tribeAccountantAID.getLocalName());
        } else {
            log.severe(LOG_PREFIX + "No TribeAccountant found.");
        }
    }
}
