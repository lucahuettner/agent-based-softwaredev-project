package es.upm.emse.absd.team2.agents.platform;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.concepts.Coordinate;
import es.upm.emse.absd.team2.HexGrid;
import es.upm.emse.absd.team2.ontology.OntologyTeam2;
import es.upm.emse.absd.team2.ontology.actions.InformRegistration;
import jade.content.ContentElement;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.basic.Action;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import lombok.extern.java.Log;

import java.util.HashMap;
import java.util.Map;

import static es.upm.emse.absd.Utils.ANSI_BLUE;

@Log
public class MapManager extends Agent {

    private static final String LOG_PREFIX = ANSI_BLUE + "MapManager: ";
    private final Codec codec = new SLCodec();
    private final Ontology ontologyWOA = OntologyWOA.getInstance();
    private final Ontology ontologyTeam2 = OntologyTeam2.getInstance();

    private HexGrid mainMap;
    private int mapHeight;
    private int mapWidth;

    private Map<String, AID> registeredTribes = new HashMap<>();

    @Override
    protected void setup() {
        getContentManager().registerLanguage(codec);
        getContentManager().registerOntology(ontologyWOA);
        getContentManager().registerOntology(ontologyTeam2);

        registerInYellowPages();
        createEmptyMap();
        addBehaviour(new HandleTribeRegisterInform());
    }

    private void createEmptyMap() {
        String[] dimensions = Utils.getConfigProperty("map_dimensions").split(",");
        mapHeight = Integer.parseInt(dimensions[0]);
        mapWidth = Integer.parseInt(dimensions[1]);

        mainMap = new HexGrid(mapHeight,mapWidth);
        mainMap.printGrid();
    }

    private void registerInYellowPages() {
        if (Utils.register(this, "MapManager")) {
            log.info(LOG_PREFIX + "service registered in Yellow Pages.");
        } else {
            log.severe(LOG_PREFIX + "Failed to register service in Yellow Pages.");
        }
    }
}
