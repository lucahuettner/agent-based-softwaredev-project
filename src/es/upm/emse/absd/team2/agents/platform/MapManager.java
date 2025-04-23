package es.upm.emse.absd.team2.agents.platform;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.node.ObjectNode;
import es.upm.emse.absd.UIHelper;
import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.actions.DistributeMap;
import es.upm.emse.absd.ontology.actions.Register;
import es.upm.emse.absd.ontology.concepts.Coordinate;
import es.upm.emse.absd.team2.HexGrid;
import es.upm.emse.absd.team2.agents.tribe.TribeController;
import es.upm.emse.absd.team2.ontology.OntologyTeam2;
import es.upm.emse.absd.team2.ontology.actions.InformRegistration;
import es.upm.emse.absd.team2.ontology.actions.RequestUnitDimensions;
import jade.content.ContentElement;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.basic.Action;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.domain.FIPANames;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import lombok.Data;
import lombok.extern.java.Log;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.File;

import static es.upm.emse.absd.UIHelper.sendPostRequest;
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

    private Map<String, TribeData> registeredTribes = new HashMap<>();

    @Override
    protected void setup() {
        getContentManager().registerLanguage(codec);
        getContentManager().registerOntology(ontologyWOA);
        getContentManager().registerOntology(ontologyTeam2);

        registerInYellowPages();
        //createEmptyMap();
        fillMapJson();
        addBehaviour(new HandleTribeRegisterInform());
        addBehaviour(new HandleLocationRequest());

        subscribeToPhaseManager();
    }

    private void subscribeToPhaseManager() {
        AID[] phaseManagers = Utils.searchDF(this, "PhaseManager");
        if (phaseManagers != null && phaseManagers.length > 0) {
            AID phaseManager = phaseManagers[0];

            ACLMessage subscription = new ACLMessage(ACLMessage.SUBSCRIBE);
            subscription.addReceiver(phaseManager);
            subscription.setProtocol(FIPANames.InteractionProtocol.FIPA_SUBSCRIBE);
            send(subscription);

            log.info(LOG_PREFIX + "Subscribed to PhaseManager for phase updates.");

            // Add the behaviour to handle notifications
            addBehaviour(new WaitForRegistrationEnd());
        } else {
            log.warning(LOG_PREFIX + "PhaseManager not found. Cannot subscribe.");
        }
    }

    private class WaitForRegistrationEnd extends CyclicBehaviour {
        @Override
        public void action() {
            ACLMessage msg = receive(MessageTemplate.MatchContent("End of registration phase"));
            if (msg != null) {
                log.info(LOG_PREFIX + "Received end of registration phase. Informing GUI of unit creation.");
                informGUIofCreationNewUnit();
                myAgent.removeBehaviour(this); // We're done with this behaviour
            } else {
                block();
            }
        }
    }

    private void createEmptyMap() {
        String[] dimensions = Utils.getConfigProperty("map_dimensions").split(",");
        mapHeight = Integer.parseInt(dimensions[0]);
        mapWidth = Integer.parseInt(dimensions[1]);
        mainMap = new HexGrid(mapHeight, mapWidth);
    }

    private void fillMapJson() {
        loadMapFromJson("test-map.json");
        Coordinate coordinate = new Coordinate();
        coordinate.setXValue(mapWidth);
        coordinate.setYValue(mapHeight);
        DistributeMap dm = new DistributeMap();
        dm.setMapSize(coordinate);
        informTribeControllerMapDimension(dm);
    }

    private void registerInYellowPages() {
        if (Utils.register(this, "MapManager")) {
            log.info(LOG_PREFIX + "service registered in Yellow Pages.");
        } else {
            log.severe(LOG_PREFIX + "Failed to register service in Yellow Pages.");
        }
    }

    /**
     * reads content of all cells from the map file and represents it
     */
    private void loadMapFromJson(String pathToJson) {
        ObjectMapper mapper = new ObjectMapper();

        try {
            JsonNode root = mapper.readTree(new File(pathToJson));

            // Initialize dimensions and HexGrid
            //may clash with config
            mapHeight = root.get("mapHeight").asInt();
            mapWidth = root.get("mapWidth").asInt();
            mainMap = new HexGrid(mapHeight, mapWidth);

            // Loop through tiles
            for (JsonNode tile : root.get("tiles")) {
                int x = tile.get("x").asInt(); // column
                int y = tile.get("y").asInt(); // row

                if (mainMap.isHexPresent(x, y)) {
                    HexGrid.Hex hex = mainMap.getHex(x, y);
                    String resource = tile.get("resource").asText();
                    int amount = tile.has("resource_amount") ? tile.get("resource_amount").asInt() : 0;
                    int gold = tile.has("gold_percentage") ? tile.get("gold_percentage").asInt() : 0;
                    hex.setResource(resource, amount, gold);
                    log.info("Tile at [" + x + "," + y + "], with resource : " + resource + ", in amount : " + amount + ", and with gold % : " + gold);
                } else {
                    //System.out.printf("Skipping invalid hex at (%d,%d)%n", y, x);
                }
            }
            mainMap.printGrid();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private HexGrid.Hex getInitialTribePosition(int tribeNumber) {

        String pathToJson = "test-map.json";
        ObjectMapper mapper = new ObjectMapper();
        try {
            JsonNode root = mapper.readTree(new File(pathToJson));
            JsonNode positions = root.path("initialPositions");

            if (tribeNumber >= 0 && tribeNumber < positions.size()) {
                JsonNode position = positions.get(tribeNumber);

                return mainMap.getHex(
                        position.path("x").asInt(),
                        position.path("y").asInt()
                );
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return null; // or throw exception
    }

    private class HandleTribeRegisterInform extends CyclicBehaviour {
        @Override
        public void action() {
            MessageTemplate mt = MessageTemplate.and(
                    MessageTemplate.MatchOntology(ontologyTeam2.getName()),
                    MessageTemplate.MatchConversationId("inform-map-manager-registration")
            );

            ACLMessage msg = receive(mt);
            if (msg != null) {
                try {
                    ContentElement ce = getContentManager().extractContent(msg);
                    if (ce instanceof Action act &&
                            act.getAction() instanceof InformRegistration info) {

                        AID tribeAID = info.getTribeAID();
                        log.info(LOG_PREFIX + "received tribe registration: " + tribeAID.getLocalName());
                        int tribeNumber = Character.getNumericValue(tribeAID.getLocalName().charAt(5));
                        HexGrid.Hex initialPosition = getInitialTribePosition(tribeNumber);
                        registeredTribes.put(tribeAID.getLocalName(), new TribeData(tribeAID, initialPosition));
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            } else {
                block();
            }
        }
    }

    private class HandleLocationRequest extends CyclicBehaviour {

        @Override
        public void action() {
            MessageTemplate mt = MessageTemplate.and(
                    MessageTemplate.MatchOntology(OntologyTeam2.getInstance().getName()),
                    MessageTemplate.MatchConversationId("request-initial-dimensions")
            );
            ACLMessage msg = receive(mt);
            if (msg != null) {
                try {
                    ContentElement ce = getContentManager().extractContent(msg);
                    if (ce instanceof Action act &&
                            act.getAction() instanceof RequestUnitDimensions request) {

                        //TODO change tribe identification
                        String dimensions = registeredTribes.get(request.getTribeName()).getPosition().getRow() + "," + registeredTribes.get(request.getTribeName()).getPosition().getCol();
                        ACLMessage reply = new ACLMessage(ACLMessage.INFORM);

                        reply.setOntology(ontologyTeam2.getName());
                        reply.setLanguage(codec.getName());
                        reply.addReceiver(msg.getSender());
                        //TODO change tribe identifiation
                        reply.setConversationId("allocate-location-" + request.getTribeName());
                        reply.setContent("InitialLocation:" + dimensions);

                        send(reply);
                        log.info(LOG_PREFIX + "Send initial Position of tribes to UnitManager");
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
    }

    private void informTribeControllerMapDimension(DistributeMap distributeMap) {
        ACLMessage informMsg = new ACLMessage(ACLMessage.INFORM);
        AID tribeController = new AID("TribeController", AID.ISLOCALNAME);
        informMsg.addReceiver(tribeController);
        informMsg.setLanguage(codec.getName());
        informMsg.setOntology(ontologyWOA.getName());
        informMsg.setConversationId("inform-tribeController-mapDimension");
        Coordinate coordinate = distributeMap.getMapSize();

        try {
            getContentManager().fillContent(informMsg, new Action(tribeController, coordinate));
            send(informMsg);
            log.info(LOG_PREFIX + "Inform TribeController about the map dimension " + coordinate);
        } catch (Exception e) {
            log.severe(LOG_PREFIX + "Failed to inform TribeController of map dimension: " + e.getMessage());
        }
    }


    private void informGUIofCreationNewUnit() {
            try {
                ObjectMapper mapper = new ObjectMapper();
                JsonNode root = mapper.readTree(new File("test-map.json"));
                JsonNode positionsNode = root.get("initialPositions");
                for (JsonNode posNode : positionsNode) {
                    int x = posNode.get("x").asInt();
                    int y = posNode.get("y").asInt();

                    // Build coordinate for message
                    Coordinate coord = new Coordinate();
                    coord.setXValue(x);
                    coord.setYValue(y);
                    //TODO: Needs to be updated
                    UIHelper.notifyUnitCreated(1, 1, x,y);
                    log.info(LOG_PREFIX + "Send initial Position of tribes to UIHelper");
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

    @Data
    public class TribeData {
        private AID aid;
        private HexGrid.Hex position;

        public TribeData(AID tribeAID, HexGrid.Hex position) {
            this.aid = tribeAID;
            this.position = position;
        }
    }

}