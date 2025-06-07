    package es.upm.emse.absd.team2.agents.platform;

    import es.upm.emse.absd.UIHelper;
    import es.upm.emse.absd.Utils;
    import es.upm.emse.absd.ontology.OntologyWOA;
    import es.upm.emse.absd.ontology.actions.DistributeMap;
    import es.upm.emse.absd.ontology.actions.InformNewBuilding;
    import es.upm.emse.absd.ontology.concepts.Building;
    import es.upm.emse.absd.ontology.concepts.Cell;
    import es.upm.emse.absd.ontology.concepts.Coordinate;
    import es.upm.emse.absd.ontology.concepts.Direction;
    import es.upm.emse.absd.team2.HexGrid;
    import es.upm.emse.absd.team2.Team2Utils;
    import es.upm.emse.absd.team2.agents.platform.behaviours.buildingManager.ResourceCost;
    import es.upm.emse.absd.team2.agents.platform.behaviours.mapmanager.HandleMoveUnitRequestBehaviour;
    import es.upm.emse.absd.team2.helpers.PhaseSubscriptionHelper;
    import es.upm.emse.absd.team2.ontology.OntologyTeam2;
    import es.upm.emse.absd.team2.ontology.actions.InformRegistration;
    import es.upm.emse.absd.team2.ontology.actions.RequestUnitDimensions;
    import es.upm.emse.absd.team2.ontology.actions.TownHallRequest;
    import es.upm.emse.absd.team2.ontology.actions.TribeLocation;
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
    import jade.lang.acl.UnreadableException;
    import lombok.Data;
    import lombok.extern.java.Log;

    import java.io.IOException;
    import java.io.Serializable;
    import java.util.*;

    import com.fasterxml.jackson.databind.JsonNode;
    import com.fasterxml.jackson.databind.ObjectMapper;
    import java.io.File;
    import java.util.concurrent.atomic.AtomicInteger;


    import static es.upm.emse.absd.Utils.ANSI_YELLOW;
    import static es.upm.emse.absd.team2.Team2Utils.getBuildingCost;

@Log
    public class MapManager extends Agent {

        private static final String LOG_PREFIX = ANSI_YELLOW + "MapManager: ";
        private final Codec codec = new SLCodec();
        private final Ontology ontologyWOA = OntologyWOA.getInstance();
        private final Ontology ontologyTeam2 = OntologyTeam2.getInstance();

        private HexGrid mainMap;
        private int mapHeight;
        private int mapWidth;

        boolean addedTownHallLocation = false;
        // Map tribeNumber to TribeData
        private final Map<Integer, TribeData> registeredTribes = new HashMap<>();
        int currentPhase = 0;

        private static final Map<AID, Integer> unitIdMap = new HashMap<>();
        private static final AtomicInteger unitIdCounter = new AtomicInteger(1);
        private final Map<AID, Coordinate> unitCoordinates = new HashMap<>();
        //tracking cell of each tribe
        private final Map<String, Set<String>> tribeExploredCells = new HashMap<>();

        //TODO (Leon)
        // I think this would have to be changed to Map<Coordinate, String> as a tribe controller
        // can have more than one town hall in different locations
        private final Map<String, Coordinate> tribeTownHallLocations = new HashMap<>();
        private final Map<String, Set<String>> tribeReservedCells = new HashMap<>();
        private final Map<String, Coordinate> cityTownHallLocations = new HashMap<>();
        private final Map<String, Integer> tribeCityCounters = new HashMap<>();


    private static class CityNameResult {
        public String cityName;
        public boolean isNew;

        public CityNameResult(String cityName, boolean isNew) {
            this.cityName = cityName;
            this.isNew = isNew;
        }
    }



        @Override
        protected void setup() {
            getContentManager().registerLanguage(codec);
            getContentManager().registerOntology(ontologyWOA);
            getContentManager().registerOntology(ontologyTeam2);

        registerInYellowPages();
        fillMapJson();
        addBehaviour(new HandleTribeRegisterInform());
        addBehaviour(new HandleLocationRequest());
        addBehaviour(new HandleUnitCreationInform());
        addBehaviour(new HandleCellContentRequest());
        addBehaviour(new HandleResourceDepletion());
        addBehaviour(new HandleTownHallRequest(this));
        addBehaviour(new HandleBuildRequest());
        addBehaviour(new HandleRegisterBuilding());
        addBehaviour(new HandleReleaseReservation());


            PhaseSubscriptionHelper.subscribeToPhaseManager(
                    this,
                    ontologyWOA,
                    codec,
                    LOG_PREFIX,
                    this::onPhaseChanged
            );

            /**
             TODO (Luca)
             using this mt, requests from {@link HandleRequestsFromUnitController#checkConditionsForCreation(Coordinate, AID, ACLMessage)} (ACLMessage)}
             get caught here
             *
             */
            MessageTemplate moveRequestTemplate = MessageTemplate.and(
                    MessageTemplate.MatchOntology(ontologyTeam2.getName()),
                    MessageTemplate.MatchPerformative(ACLMessage.REQUEST)
            );

            addBehaviour(new HandleMoveUnitRequestBehaviour(this, moveRequestTemplate, LOG_PREFIX));

        }

        private void onPhaseChanged(int newPhase) {
            currentPhase = newPhase;
            log.info(LOG_PREFIX + "New phase received in onPhaseChanged: " + newPhase);

            switch (newPhase) {
                case 1:
                    log.info(LOG_PREFIX + "Match phase started.");
                    UIHelper.startGame(Utils.getConfigProperty("map_file"), new ArrayList<>(registeredTribes.keySet()));
                    informGUIofUnitsOnGameStart();
                    break;
                case 2:
                    log.info(LOG_PREFIX + "Results phase started.");
                    break;
                default:
                    log.severe(LOG_PREFIX + "Unknown phase received: " + newPhase);
            }
        }

        //iterate over unit coordinates and inform GUI
        private void informGUIofUnitsOnGameStart() {
            for (Map.Entry<AID, Coordinate> entry : unitCoordinates.entrySet()) {
                AID unitAID = entry.getKey();
                Coordinate coordinate = entry.getValue();
                informGUIofCreationNewUnit(unitAID, coordinate);
            }
        }


        private void fillMapJson() {
            loadMapFromJson(Utils.getConfigProperty("map_file"));
            Coordinate coordinate = new Coordinate();
            coordinate.setXValue(mapWidth);
            coordinate.setYValue(mapHeight);
            DistributeMap dm = new DistributeMap();
            dm.setMapSize(coordinate);
            informTribeControllerMapDimension(dm);
        }

        private void registerInYellowPages() {
            if (Utils.register(this, Utils.MAP_MANAGER)) {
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
                        // log.info("Tile at [" + x + "," + y + "], with resource : " + resource + ", in amount : " + amount + ", and with gold % : " + gold);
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

            ObjectMapper mapper = new ObjectMapper();
            try {
                JsonNode root = mapper.readTree(new File(Utils.getConfigProperty("map_file")));
                JsonNode positions = root.path("initialPositions");

                if (tribeNumber >= 0 && tribeNumber < positions.size()) {
                    JsonNode position = positions.get(tribeNumber);

                    return mainMap.getHex(
                            position.path("x").asInt(),
                            position.path("y").asInt()
                    );
                } else {
                    log.severe(LOG_PREFIX + "Tribe Number not in map file: " + tribeNumber);
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
            return null; // or throw exception
        }

        private Coordinate calculateUnitMove(Coordinate currentPosition, Direction direction) {
            return mainMap.getNeighbor(currentPosition, direction);
        }

        public Coordinate moveUnit(AID unitAID, Coordinate position, Direction direction) {
            Coordinate newCoordinate = calculateUnitMove(position, direction);
            if (newCoordinate != null) {
                int unitId = getOrAssignUnitId(unitAID);
                UIHelper.moveUnit(unitId, newCoordinate.getXValue(), newCoordinate.getYValue());
                String tribeName = extractTribeNameFromUnit(unitAID);
                revealCellIfUnseen(tribeName, newCoordinate);
                return newCoordinate;
            } else {
                log.severe(LOG_PREFIX + "Failed to move unit: " + unitAID);
                return null;
            }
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
                        int tribeNumber = Team2Utils.extractTribeNumber(tribeAID.getLocalName());
                        HexGrid.Hex initialPosition = getInitialTribePosition(tribeNumber);
                        log.info(LOG_PREFIX + "initialPosition: " + initialPosition + "tribeNumber " + tribeNumber);
                        registeredTribes.put(tribeNumber, new TribeData(tribeAID, initialPosition));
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
                        MessageTemplate.MatchConversationId("request-initial-location")
                );
                ACLMessage msg = receive(mt);
                if (msg != null) {
                    try {
                        ContentElement ce = getContentManager().extractContent(msg);
                        if (ce instanceof Action act &&
                                act.getAction() instanceof RequestUnitDimensions request) {

                        Coordinate dim = new Coordinate();
                        String tribeName = request.getTribeName();
                        int tribeNumber = Team2Utils.extractTribeNumber(tribeName);
                        log.info(LOG_PREFIX + "TribeName:" + tribeName + " registered tribes: " + registeredTribes);
                        dim.setXValue(registeredTribes.get(tribeNumber).getPosition().getRow());
                        dim.setYValue(registeredTribes.get(tribeNumber).getPosition().getCol());

                            ACLMessage reply = new ACLMessage(ACLMessage.INFORM);

                            reply.setOntology(ontologyTeam2.getName());
                            reply.setLanguage(codec.getName());
                            reply.addReceiver(msg.getSender());

                            reply.setConversationId("allocate-location");

                            TribeLocation location = new TribeLocation();
                            location.setTribeName(request.getTribeName());
                            location.setPosition(dim);
                            getContentManager().fillContent(reply, new Action(msg.getSender(), location));

                            send(reply);
                            log.info(LOG_PREFIX + "Sent initial Position of " + tribeName + " to UnitManager");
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

        private class HandleUnitCreationInform extends CyclicBehaviour {
            @Override
            public void action() {
                MessageTemplate mt = MessageTemplate.MatchConversationId("inform-mapManager-newUnit");
                ACLMessage msg = receive(mt);

                if (msg != null) {
                    try {
                        Serializable contentObject = msg.getContentObject();

                        if (contentObject instanceof Object[] contentArray &&
                                contentArray.length == 2 &&
                                contentArray[0] instanceof AID unitAID &&
                                contentArray[1] instanceof Coordinate baseLocation) {

                            unitCoordinates.put(unitAID, baseLocation);
                            log.info(LOG_PREFIX + "Received new unit creation: " +
                                    unitAID.getLocalName() + " at " + baseLocation);


                        } else {
                            log.warning(LOG_PREFIX + "Received malformed content for unit creation.");
                        }
                    } catch (UnreadableException e) {
                        log.severe(LOG_PREFIX + "Failed to deserialize content object: " + e.getMessage());
                    }
                } else {
                    block();
                }
            }
        }


        //TODO(Ambre or Tom) trigger this function at the right point. Also it should use the actual position of the created unit (maybe as parameter?)
        private void informGUIofCreationNewUnit(AID unitAID, Coordinate coordinate) {
            try {
                int x = coordinate.getXValue();
                int y = coordinate.getYValue();

                // Extract tribe and unit ID from AID local name, e.g., "Tribe1_Unit2"
                String localName = unitAID.getLocalName();
                int tribeId = extractTribeId(localName);  // e.g., Tribe1 => 1
                int unitId = getOrAssignUnitId(unitAID);   // e.g., Unit2  => 2

                UIHelper.notifyUnitCreated(tribeId, unitId, x, y);
                log.info(LOG_PREFIX + "GUI notified of new unit: Tribe " + tribeId + ", UIUnitId " + unitId + " at (" + x + "," + y + ")");
                String tribeName = "tribe" + tribeId;
                revealCellIfUnseen(tribeName, coordinate);
            } catch (Exception e) {
                log.severe(LOG_PREFIX + "Failed to notify GUI of unit creation: " + e.getMessage());
            }
        }

        private int extractTribeId(String localName) {
            try {
                return Integer.parseInt(localName.replaceAll(".*?Tribe(\\d+).*", "$1"));
            } catch (Exception e) {
                log.warning(LOG_PREFIX + "Could not extract tribe ID from: " + localName);
                return -1;
            }
        }

        private class HandleCellContentRequest extends CyclicBehaviour {
            @Override
            public void action() {
                MessageTemplate mt = MessageTemplate.MatchConversationId("request-cell-content");
                ACLMessage msg = receive(mt);

                if (msg != null) {
                    try {
                        Coordinate coord = (Coordinate) msg.getContentObject();
                        log.info(LOG_PREFIX + "Received resource content request for coordinate: " + coord);
                        HexGrid.Hex hex = mainMap.getHex(coord.getXValue(), coord.getYValue());

                        Object[] content;

                        if (hex.getResource().equals("Ore")) {
                            content = new Object[]{
                                    hex.getAmount(),
                                    hex.getResource(),
                                    hex.getGoldPercentage()
                            };
                            log.info(LOG_PREFIX + "Replying to resource request: amount=" + hex.getAmount() + ", resource=Ore, gold=" + hex.getGoldPercentage() + "%");
                        } else {
                            content = new Object[]{
                                    hex.getAmount(),
                                    hex.getResource()
                            };
                            log.info(LOG_PREFIX + "Replying to resource request: amount=" + hex.getAmount() + ", resource=" + hex.getResource());
                        }

                        ACLMessage reply = msg.createReply();
                        reply.setPerformative(ACLMessage.INFORM);
                        reply.setContentObject(content);
                        send(reply);


                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                } else {
                    block();
                }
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

        public static int getOrAssignUnitId(AID aid) {
            return unitIdMap.computeIfAbsent(aid, a -> unitIdCounter.getAndIncrement());
        }

        private class HandleResourceDepletion extends CyclicBehaviour {
            @Override
            public void action() {
                MessageTemplate mt = MessageTemplate.and(
                        MessageTemplate.MatchOntology(ontologyTeam2.getName()),
                        MessageTemplate.MatchConversationId("resource-depleted")
                );

                ACLMessage msg = receive(mt);
                if (msg != null) {
                    try {
                        ContentElement ce = getContentManager().extractContent(msg);
                        if (ce instanceof Action act && act.getAction() instanceof Coordinate coord) {
                            int x = coord.getXValue();
                            int y = coord.getYValue();

                            HexGrid.Hex hex = mainMap.getHex(x, y);
                            if (hex != null) {
                                hex.setResource("", 0, 0); // Reset resource info
                                UIHelper.notifyTileEmpty(x, y);  // Update GUI
                                log.info(LOG_PREFIX + "Updated cell at [" + x + "," + y + "] to empty (resource depleted).");
                            } else {
                                log.warning(LOG_PREFIX + "Attempted to update non-existent hex at [" + x + "," + y + "].");
                            }
                        }
                    } catch (Exception e) {
                        log.severe(LOG_PREFIX + "Error handling resource depletion message: " + e.getMessage());
                        e.printStackTrace();
                    }
                } else {
                    block();
                }
            }
        }

        private void revealCellIfUnseen(String tribeName, Coordinate coord) {
            String key = coord.getXValue() + "_" + coord.getYValue();
            tribeExploredCells.putIfAbsent(tribeName, new HashSet<>());

            if (!tribeExploredCells.get(tribeName).contains(key)) {
                // First time the tribe sees this cell
                HexGrid.Hex hex = mainMap.getHex(coord.getXValue(), coord.getYValue());

                try {
                    ACLMessage inform = new ACLMessage(ACLMessage.INFORM);
                    AID tribeController = new AID(tribeName, AID.ISLOCALNAME);
                    inform.addReceiver(tribeController);
                    inform.setLanguage(codec.getName());
                    inform.setOntology(ontologyTeam2.getName());
                    inform.setConversationId("inform-new-cell-visibility");

                    Object[] content = new Object[]{
                            coord,
                            hex.getResource(),
                            hex.getAmount(),
                            hex.getGoldPercentage()
                    };
                    inform.setContentObject(content);
                    send(inform);

                    tribeExploredCells.get(tribeName).add(key);
                    log.info(LOG_PREFIX + "Revealed new cell at [" + key + "] to " + tribeName);
                } catch (IOException e) {
                    log.severe(LOG_PREFIX + "Failed to reveal new cell to " + tribeName + ": " + e.getMessage());
                }
            }
        }

        private String extractTribeNameFromUnit(AID unitAID) {
            String name = unitAID.getLocalName(); // e.g., UnitController_Tribe1_unit2
            String[] parts = name.split("_");
            return parts.length >= 3 ? parts[1] : "UnknownTribe";
        }


    private class HandleBuildRequest extends CyclicBehaviour {
            @Override
            public void action() {
                MessageTemplate mt = MessageTemplate.MatchConversationId("check-map-simple");


                ACLMessage msg = receive(mt);
                if (msg != null) {
                    String key = null;
                    HexGrid.Hex hex = null;
                    String tribeName = null;
                    boolean createdNewCity = false;
                    String cityName = null;
                    try {
                        String[] parts = msg.getContent().split(";");
                        int x = Integer.parseInt(parts[0].split("=")[1]);
                        int y = Integer.parseInt(parts[1].split("=")[1]);
                        String buildingType = parts[2].split("=")[1];
                        String unitId = parts[3].split("=")[1];

                        Coordinate target = new Coordinate();
                        target.setXValue(x);
                        target.setYValue(y);

                        String[] unitParts = unitId.split("_");
                        if (unitParts.length < 3) {
                            log.warning(LOG_PREFIX + "Invalid unitID format: " + unitId);
                            return;
                        }
                        tribeName = unitParts[1]; // "Tribe2Controller"
                        String unitName = unitParts[2];  // "unit2"
                        hex = mainMap.getHex(x, y);


                        boolean valid = false;
                        if (Building.BuildingTypes.TOWN_HALL.equalsIgnoreCase(buildingType)) {
                            valid = canBuildTownHall(target, tribeName);
                            if (valid) {
                                // Register the Town Hall location for the tribe
                                CityNameResult cityResult = determineCityName(x, y, tribeName);
                                cityName = cityResult.cityName;
                                createdNewCity = cityResult.isNew;
                                key = x + "_" + y;
                                hex.setUnderConstruction(true);
                                hex.setCityName(cityName);
                                addedTownHallLocation = true;
                            }
                        } else if (Building.BuildingTypes.STORE.equalsIgnoreCase(buildingType)) {
                            valid = canBuildStore(target, tribeName);
                            if (valid) {
                                CityNameResult cityResult = determineCityName(x, y, tribeName);
                                cityName = cityResult.cityName;

                                key = x + "_" + y;
                                hex.setUnderConstruction(true);
                                hex.setCityName(cityName);
                            }
                        }


                        ACLMessage reply = msg.createReply();
                        reply.setPerformative(ACLMessage.INFORM);
                        reply.setContent(valid ? "OK" : "NOT_AVAILABLE");
                        reply.setInReplyTo(msg.getReplyWith());
                        log.info(LOG_PREFIX + "Sent reply to " + msg.getReplyWith());

                        send(reply);

                    } catch (Exception e) {
                        log.severe(LOG_PREFIX + "Error handling build check: " + e.getMessage());
                        e.printStackTrace();
                        // Rollback if reservation and underConstruction were set
                        if (hex != null && tribeName != null) {
                            if (hex.isUnderConstruction()) {
                                hex.setUnderConstruction(false);
                            }
                            if (key != null) {
                                removeReservation(key, tribeName);
                            }

                            if (hex.getCityName() != null) {
                                hex.setCityName(null);
                            }
                            if (createdNewCity && tribeCityCounters.containsKey(tribeName)) {
                                int current = tribeCityCounters.get(tribeName);
                                tribeCityCounters.put(tribeName, Math.max(0, current - 1)); // avoid 0 or negative
                            }



                        }
                    }
                } else {
                    block();
                }
            }
        }

        // Helper method to remove reservation on rollback
        private void removeReservation(String key, String tribeName) {
            if (tribeReservedCells.containsKey(tribeName)) {
                tribeReservedCells.get(tribeName).remove(key);
                log.info(LOG_PREFIX + "Reservation for cell " + key + " removed for tribe " + tribeName);
            }
        }

        private boolean canBuildTownHall(Coordinate coord, String tribeName) {
            HexGrid.Hex hex = mainMap.getHex(coord.getXValue(), coord.getYValue());
            if (hex == null || !hex.isPlainGround() || hex.hasBuilding() || hex.isUnderConstruction()) {
                return false;
            }
            String neighboringCity = null;

            for (int dir = 1; dir <= 6; dir++) {
                Direction direction = new Direction();
                direction.setDir(dir);
                Coordinate neighborCoord = mainMap.getNeighbor(coord, direction);
                HexGrid.Hex neighborHex = mainMap.getHex(neighborCoord.getXValue(), neighborCoord.getYValue());

                if (neighborHex == null) continue;
                if ((neighborHex.getCityName() != null && !neighborHex.getCityName().startsWith(tribeName)) &&
                        (neighborHex.hasBuilding() || neighborHex.isUnderConstruction())) {
                    log.info(LOG_PREFIX + "Adjacent to a city of another tribe – invalid.");
                    return false;
                }
                if (neighborHex.getCityName() != null && neighborHex.getCityName().startsWith(tribeName)) {
                    neighboringCity = neighborHex.getCityName();
                    if (neighboringCity != null && cityTownHallLocations.containsKey(neighboringCity)) {
                        log.info(LOG_PREFIX + "City " + neighboringCity + " already has a Town Hall.");
                        return false;
                    }
                }

            }


            return tryReserveCell(coord, tribeName);
        }


        private boolean canBuildStore(Coordinate coord, String tribeName) {
            HexGrid.Hex hex = mainMap.getHex(coord.getXValue(), coord.getYValue());

            if (hex == null || !hex.isPlainGround() || hex.hasBuilding() || hex.isUnderConstruction()) {
                return false;
            }

            Set<String> neighboringCities = new HashSet<>();

            for (int dir = 1; dir <= 6; dir++) {
                Direction direction = new Direction();
                direction.setDir(dir);
                Coordinate neighborCoord = mainMap.getNeighbor(coord, direction);
                HexGrid.Hex neighborHex = mainMap.getHex(neighborCoord.getXValue(), neighborCoord.getYValue());

                if (neighborHex != null && neighborHex.getCityName() != null) {
                    neighboringCities.add(neighborHex.getCityName());
                }
            }


            // 1. Exactly one neighboring city
            // 2. That city is own tribe's city
            if (neighboringCities.size() != 1 ||
                    neighboringCities.stream().noneMatch(name -> name.startsWith(tribeName))) {
                log.info(LOG_PREFIX + "Store cell violates adjacency conditions");
                return false;
            }

            return tryReserveCell(coord, tribeName);
        }


        private boolean tryReserveCell(Coordinate coord, String tribeName) {
            String key = coord.getXValue() + "_" + coord.getYValue();

            // Check if the cell is already reserved by any tribe (even the same one)
            for (Set<String> reservedCells : tribeReservedCells.values()) {
                if (reservedCells.contains(key)) {
                    log.info(LOG_PREFIX + "Cell " + key + " is already reserved.");
                    return false;
                }
            }

            // Reserve the cell for the tribe
            tribeReservedCells.putIfAbsent(tribeName, new HashSet<>());
            tribeReservedCells.get(tribeName).add(key);
            log.info(LOG_PREFIX + "Reserved cell " + key + " for tribe " + tribeName);
            return true;
        }

        private class HandleRegisterBuilding extends CyclicBehaviour {
            @Override
            public void action() {
                MessageTemplate mt = MessageTemplate.MatchConversationId("register-building");
                ACLMessage msg = receive(mt);

                if (msg != null) {
                    HexGrid.Hex hex = null;
                    String key = null;
                    String tribeName = null;
                    // Save original state for rollback
                    boolean originalHasBuilding = false;
                    boolean originalUnderConstruction = false;
                    String originalBuildingType = null;
                    String originalCityName = null;
                    String cityName = null;


                    try {
                        String[] parts = msg.getContent().split(";");
                        String buildingType = parts[0];
                        int x = Integer.parseInt(parts[1]);
                        int y = Integer.parseInt(parts[2]);
                        tribeName = parts[3];
                        String unitId = parts[4];

                        hex = mainMap.getHex(x, y);
                        key = x + "_" + y;

                        if (hex != null) {
                            // Save original state
                            originalHasBuilding = hex.hasBuilding();
                            originalUnderConstruction = hex.isUnderConstruction();
                            originalBuildingType = hex.getBuildingType();
                            originalCityName = hex.getCityName();

                            // Set new building
                            hex.setBuilding(true);
                            hex.setUnderConstruction(false); // Just in case
                            hex.setBuildingType(buildingType);
                            cityName = hex.getCityName();


                            if (Building.BuildingTypes.TOWN_HALL.equals(buildingType)) {
                                Coordinate targetTH = new Coordinate();
                                targetTH.setXValue(x);
                                targetTH.setYValue(y);
                                cityTownHallLocations.put(cityName, targetTH);
                            }

                            // Remove reservation after building placement
                            for (Set<String> reserved : tribeReservedCells.values()) {
                                reserved.remove(key);
                            }

                            log.info(LOG_PREFIX + "Registered building '" + buildingType + "' at [" + x + "," + y + "]");

                            Building building = new Building();
                            building.setType(buildingType);

                            Cell cell = new Cell();
                            Coordinate coord = new Coordinate();
                            coord.setXValue(x);
                            coord.setYValue(y);
                            cell.setCoord(coord);
                            cell.setContent(buildingType);
                            informTribeControllerOfNewBuilding(building, cell);

                            //inform GUI
                            AID unitAID = new AID(unitId, AID.ISLOCALNAME);
                            int unitID = getOrAssignUnitId(unitAID);
                            UIHelper.notifyBuildingCreated(unitID, buildingType);

                            int playerId = Integer.parseInt(tribeName.replaceAll("[^0-9]", ""));

                            ResourceCost cost = getBuildingCost(buildingType);

                            UIHelper.notifyResourceLoss(playerId, unitID, "gold", cost.getGold());
                            UIHelper.notifyResourceLoss(playerId, unitID, "stone" , cost.getStone());
                            UIHelper.notifyResourceLoss(playerId, unitID, "wood", cost.getWood());

                        } else {
                            log.warning(LOG_PREFIX + "Tried to register building in non-existent hex at [" + x + "," + y + "]");
                        }

                    } catch (Exception e) {
                        log.severe(LOG_PREFIX + "Failed to register building: " + e.getMessage());
                        e.printStackTrace();

                        // Rollback hex state if hex was obtained
                        if (hex != null) {
                            hex.setBuilding(originalHasBuilding);
                            hex.setUnderConstruction(originalUnderConstruction);
                            hex.setBuildingType(originalBuildingType);
                            hex.setCityName(originalCityName);

                            if (addedTownHallLocation && cityName != null) {
                                cityTownHallLocations.remove(cityName);
                            }
                            // If reservation was removed before exception (unlikely here), consider re-adding it.
                            // But since removal happens after all sets, no re-add needed here.
                        }

                    }
                } else {
                    block();
                }
            }
        }

        private CityNameResult determineCityName(int x, int y, String tribeName) {
            Coordinate coord = new Coordinate();
            coord.setXValue(x);
            coord.setYValue(y);
            for (int dir = 1; dir <= 6; dir++) {
                Direction direction = new Direction();
                direction.setDir(dir);
                Coordinate neighborCoord = mainMap.getNeighbor(coord, direction);
                HexGrid.Hex neighborHex = mainMap.getHex(neighborCoord.getXValue(), neighborCoord.getYValue());

                if (neighborHex != null && neighborHex.getCityName() != null && neighborHex.getCityName().startsWith(tribeName)) {
                    return new CityNameResult(neighborHex.getCityName(), false); // Join existing city

                }
            }

            // No neighboring city: create a new one
            int count = tribeCityCounters.getOrDefault(tribeName, 0) + 1;
            tribeCityCounters.put(tribeName, count);
            return new CityNameResult(tribeName + "_City" + count, true);
        }



        private class HandleReleaseReservation extends CyclicBehaviour {
                @Override
                public void action() {
                    MessageTemplate mt = MessageTemplate.MatchConversationId("release-reservation");
                    ACLMessage msg = receive(mt);

                    if (msg != null) {
                        try {
                            // Content is expected as "x;y"
                            String content = msg.getContent();
                            String[] parts = content.split(";");
                            if (parts.length != 2) {
                                log.warning(LOG_PREFIX + "Invalid release reservation message content: " + content);
                                return;
                            }

                            int x = Integer.parseInt(parts[0]);
                            int y = Integer.parseInt(parts[1]);
                            String key = x + "_" + y;

                            boolean removed = false;
                            // Remove the reservation from all tribes (if any)
                            for (Set<String> reservedCells : tribeReservedCells.values()) {
                                if (reservedCells.remove(key)) {
                                    removed = true;
                                    break; // Assuming cell can be reserved by only one tribe at a time
                                }
                            }

                            // Update the hex cell to clear under construction
                            HexGrid.Hex hex = mainMap.getHex(x, y);
                            if (hex != null) {
                                hex.setUnderConstruction(false);
                                if (!hex.hasBuilding()) {
                                    if (Building.BuildingTypes.TOWN_HALL.equals(hex.getBuildingType())) {
                                        String city = hex.getCityName();
                                        if (city != null && cityTownHallLocations.containsKey(city)) {
                                            cityTownHallLocations.remove(city);
                                            log.info(LOG_PREFIX + "Removed town hall location for city " + city);
                                        }
                                    }
                                    hex.setBuildingType(null);
                                    hex.setCityName(null);
                                }

                            } else {
                                log.warning(LOG_PREFIX + "No hex found at [" + x + "," + y + "] while releasing reservation");
                            }

                            if (removed) {
                                log.info(LOG_PREFIX + "Released reservation for cell [" + x + "," + y + "]");
                            } else {
                                log.info(LOG_PREFIX + "No reservation found for cell [" + x + "," + y + "]");
                            }

                        } catch (Exception e) {
                            log.severe(LOG_PREFIX + "Failed to process release reservation: " + e.getMessage());
                            e.printStackTrace();
                        }
                    } else {
                        block();
                    }
                }
            }

        private void informTribeControllerOfNewBuilding(Building building, Cell cell) {
            AID tribeController = null;
            try {
                ACLMessage informMsg = new ACLMessage(ACLMessage.INFORM);
                tribeController = new AID("TribeController", AID.ISLOCALNAME);
                informMsg.addReceiver(tribeController);
                informMsg.setLanguage(codec.getName());
                informMsg.setOntology(ontologyWOA.getName());
                informMsg.setConversationId("inform-new-building");

                InformNewBuilding informNewBuilding = new InformNewBuilding();
                informNewBuilding.setBuilding(building);
                informNewBuilding.setCell(cell);

                getContentManager().fillContent(informMsg, new Action(tribeController, informNewBuilding));
                send(informMsg);

                log.info(LOG_PREFIX + "Informed " + tribeController + "about new building: " + building.getType() +
                        " at (" + cell.getCoord().getXValue() + ", " + cell.getCoord().getYValue() + ")");
            } catch (Exception e) {
                log.severe(LOG_PREFIX + "Failed to inform " + tribeController + " about new building: " + e.getMessage());
            }
        }

    private class HandleTownHallRequest extends CyclicBehaviour {

        private final MapManager mapManager;

        public HandleTownHallRequest(MapManager mapManager) {
            this.mapManager = mapManager;
        }

        @Override
        public void action() {
            MessageTemplate mt = MessageTemplate.MatchConversationId("town-hall-request");
            ACLMessage msg = receive(mt);

            if (msg != null) {
                    ContentElement ce = null;
                try {
                    ce = getContentManager().extractContent(msg);

                    ACLMessage reply = msg.createReply();
                    reply.setOntology(ontologyTeam2.getName());
                    reply.setLanguage(codec.getName());
                    reply.setConversationId("town-hall-request-reply");

                    if (ce instanceof Action act && act.getAction() instanceof TownHallRequest townHallRequest) {
                        int x = townHallRequest.getPosition().getXValue();
                        int y = townHallRequest.getPosition().getYValue();

                        //TODO(Tom) check if townhall exists in this cell and if it belongs to this tribe/unit

                        HexGrid.Hex hex = mapManager.mainMap.getHex(x, y);
                        if (hex == null) {
                            reply.setPerformative(ACLMessage.FAILURE);
                            send(reply);
                            return;
                        }

                        String cityName = hex.getCityName();
                        if (cityName == null || !mapManager.cityTownHallLocations.containsKey(cityName)) {
                            reply.setPerformative(ACLMessage.FAILURE);
                            send(reply);
                            return;
                        }

                        Coordinate townHallCoord = mapManager.cityTownHallLocations.get(cityName);

                        // Make sure the request matches the actual Town Hall position
                        if (townHallCoord.getXValue() == x && townHallCoord.getYValue() == y) {
                            reply.setPerformative(ACLMessage.AGREE);
                        } else {
                            reply.setPerformative(ACLMessage.FAILURE);
                        }


                        send(reply);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }

            } else {
                block();
            }
        }
    }

    }