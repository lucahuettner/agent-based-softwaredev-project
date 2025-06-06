package es.upm.emse.absd.team2.agents.platform;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.actions.AllocateUnit;
import es.upm.emse.absd.ontology.actions.AssignNewUnit;
import es.upm.emse.absd.ontology.concepts.Coordinate;
import es.upm.emse.absd.team2.Team2Utils;
import es.upm.emse.absd.team2.agents.platform.behaviours.unitmanager.HandleRequestsFromUnitController;
import es.upm.emse.absd.team2.agents.platform.behaviours.unitmanager.UnitCreationTimerBehaviour;
import es.upm.emse.absd.team2.helpers.PhaseSubscriptionHelper;
import es.upm.emse.absd.team2.ontology.OntologyTeam2;
import es.upm.emse.absd.team2.ontology.actions.RequestUnitDimensions;
import es.upm.emse.absd.team2.ontology.actions.TribeLocation;
import jade.content.ContentElement;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.OntologyException;
import jade.content.onto.basic.Action;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.wrapper.AgentController;
import lombok.Getter;
import lombok.extern.java.Log;

import java.io.IOException;
import java.util.*;

import static jade.lang.acl.MessageTemplate.MatchPerformative;

@Log
public class UnitManager extends Agent {
    @Getter
    private static final String LOG_PREFIX = Utils.ANSI_RED + "UnitManager: ";

    private final Codec codec = new SLCodec();
    private final Ontology ontologyWOA = OntologyWOA.getInstance();
    private final Ontology ontologyTeam2 = OntologyTeam2.getInstance();

    private int currentPhase = 0;

    @Getter
    private AID mapManagerAID;
    @Getter
    private AID buildingManagerAID;
    @Getter
    AID tribeAccountantAID;

    // Store pending tribes until location received
    private final Map<String, AID> pendingTribes = new HashMap<>();

    // Maps tribe name to list of their unit AIDs
    @Getter
    private final Map<String, List<AID>> tribeUnits = new HashMap<>();

    private final Map<AID, Boolean> unitBlocked = new HashMap<>();

    @Getter
    private final Map<String, ACLMessage> requestMap = new HashMap<>();


    //TODO: Recheck if it's smarter to have e.g. a unitInfo object with all related info
    // Maps unit AID.getLocalName() to its position
    @Getter
    private final Map<String, Coordinate> unitPositions = new HashMap<>();


    @Override
    protected void setup() {
        getContentManager().registerLanguage(codec);
        getContentManager().registerOntology(ontologyWOA);
        getContentManager().registerOntology(ontologyTeam2);

        registerInYellowPages();
        searchMapManager();
        searchBuildingManager();
        searchTribeAccountant();

        PhaseSubscriptionHelper.subscribeToPhaseManager(
                this,
                ontologyWOA,
                codec,
                LOG_PREFIX,
                this::onPhaseChanged
        );

        addBehaviour(new HandleRequestsFromUnitController(this));

        addBehaviour(new HandleNewTribeRegistrationBehaviour());
        addBehaviour(new HandleInitialLocationBehaviour());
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

    public boolean isUnitBlocked(AID unitID) {
        return unitBlocked.getOrDefault(unitID, false);
    }

    public void blockUnit(AID unitID) {
        unitBlocked.put(unitID, true);
    }

    public void unblockUnit(AID unitID) {
        unitBlocked.put(unitID, false);
    }

    public boolean isMatchOngoing() {
        return currentPhase == 1;
    }

    public void setUnitPosition(AID unitID, Coordinate position) {
        unitPositions.put(unitID.getLocalName(), position);
    }

    public Coordinate getUnitPosition(AID unitID) {
        if (!unitPositions.containsKey(unitID.getLocalName())) {
            log.severe(LOG_PREFIX + "Unit position not found for unit: " + unitID.getLocalName() + " AID: " + unitID);
            log.info(LOG_PREFIX + unitPositions);
            return null;
        }
        return unitPositions.get(unitID.getLocalName());
    }

    private class HandleNewTribeRegistrationBehaviour extends CyclicBehaviour {

        private final MessageTemplate mt = MessageTemplate.and(
                MatchPerformative(ACLMessage.INFORM),
                MessageTemplate.MatchConversationId("new-tribe-registration")
        );

        @Override
        public void action() {
            ACLMessage msg = receive(mt);
            if (msg == null) {
                block();
                return;
            }

            try {
                String content = msg.getContent();
                String[] parts = content.split(",");
                String tribeName = parts[0].split(":")[1].trim();
                log.info(LOG_PREFIX + "New tribe: " + tribeName);
                String tribeControllerName = parts[1].split(":")[1].trim();
                AID tribeControllerAID = new AID(tribeControllerName, AID.ISLOCALNAME);

                pendingTribes.put(tribeName, tribeControllerAID);
                log.info(LOG_PREFIX + "Received new tribe: " + tribeName);

                requestInitialLocation(tribeName, tribeControllerAID);
            } catch (Exception e) {
                log.severe(LOG_PREFIX + "Failed to handle tribe registration: " + e.getMessage());
            }
        }
    }

    private class HandleInitialLocationBehaviour extends CyclicBehaviour {

        private final MessageTemplate mt = MessageTemplate.and(
                MessageTemplate.MatchConversationId("allocate-location"),
                MessageTemplate.and(
                    MatchPerformative(ACLMessage.INFORM),
                    MessageTemplate.MatchOntology(ontologyTeam2.getName())
        ));

        @Override
        public void action() {
            ACLMessage msg = receive(mt);
            if (msg == null) {
                block();
                return;
            }

            try {
                ContentElement ce = getContentManager().extractContent(msg);
                if (ce instanceof Action act &&
                        act.getAction() instanceof TribeLocation tribeLocation) {

                    Coordinate coordinate = tribeLocation.getPosition();
                    String tribeName = tribeLocation.getTribeName();
                    AID tribeControllerAID = pendingTribes.get(tribeName);

                    int durationUnitCreation = Integer.parseInt(Utils.getConfigProperty("duration_unit_creation"));
                    long durationUnitCreationMs = Team2Utils.convertToMs(durationUnitCreation);

                    if (tribeControllerAID != null) {
                        //log.info(LOG_PREFIX + "Received location for tribe: " + tribeName + " -> (" + coordinate.getXValue() + "," + coordinate.getYValue() + ")");
                        createUnits(tribeName, tribeControllerAID, coordinate);
                        addBehaviour(
                                new UnitCreationTimerBehaviour(
                                        UnitManager.this,
                                        durationUnitCreationMs, // timeout in ms
                                        LOG_PREFIX,
                                        null, // or pass the original ACLMessage if you want replies
                                        tribeName,
                                        tribeControllerAID,
                                        coordinate
                                )
                        );
                        pendingTribes.remove(tribeName);
                    } else {
                        log.warning(LOG_PREFIX + "No matching tribe found for initial location: " + tribeName);
                    }
                }
            } catch (Exception e) {
                log.severe(LOG_PREFIX + "Error handling initial location: " + e.getMessage());
            }
        }
    }

    public void createUnits(String tribeName, AID tribeControllerAID, Coordinate baseLocation) {

            for (int i = 1; i <= 3; i++) {
                String unitName = tribeName + "_unit" + i;
                AID unitAID = new AID("UnitController_" + unitName, AID.ISLOCALNAME);

                AssignNewUnit assignNewUnit = new AssignNewUnit();
                assignNewUnit.setUnitID(unitAID);

                // Store in tribeUnits map
                tribeUnits.computeIfAbsent(tribeName, k -> new ArrayList<>()).add(unitAID);


                //TODO set base location ?
                ACLMessage informMsg = new ACLMessage(ACLMessage.INFORM);
                informMsg.addReceiver(tribeControllerAID);
                informMsg.setLanguage(codec.getName());
                informMsg.setOntology(ontologyWOA.getName());

                try {
                    getContentManager().fillContent(informMsg, new Action(tribeControllerAID, assignNewUnit));
                    send(informMsg);
                    log.info(LOG_PREFIX + "Created and assigned unit " + unitName + " to tribe " + tribeName);
                } catch (Exception e) {
                    log.severe(LOG_PREFIX + "Failed to inform tribe of new unit: " + e.getMessage());
                }

                informTribeAccountantNewUnitCreated(tribeName, assignNewUnit);

                // Set the initial position of the unit
                setUnitPosition(unitAID, baseLocation);

                // Inform the UnitController about the new unit and allocate initial position
                informMapManagerNewUnitCreated(unitAID, baseLocation);
                createUnitControllerForTribe(unitName);
                sendAllocateUnitToUnitController(unitName, unitAID, baseLocation);

                freezeResourcesForNewUnit(tribeName, unitAID);

                // Send a confirmation message to finalize the payment
                confirmPaymentForNewUnit(tribeName, unitAID);
            }
    }

        private void freezeResourcesForNewUnit(String tribeName, AID unitAID) {
            AID[] accountants = Utils.searchDF(this, Utils.TRIBE_ACCOUNTANT);

            if (accountants != null && accountants.length > 0) {
                AID tribeAccountant = accountants[0];

                ACLMessage requestMsg = new ACLMessage(ACLMessage.REQUEST);
                requestMsg.addReceiver(tribeAccountant);
                requestMsg.setLanguage(codec.getName());
                requestMsg.setOntology(ontologyTeam2.getName());
                requestMsg.setConversationId("freeze-unit-resources");

                String content = tribeName + ":" + unitAID.getLocalName();
                requestMsg.setContent(content);

                send(requestMsg);
                log.info(LOG_PREFIX + "Requested to freeze resources for new unit: " + unitAID.getLocalName());
            }
        }

        private void confirmPaymentForNewUnit(String tribeName, AID unitAID) {
            AID[] accountants = Utils.searchDF(this, Utils.TRIBE_ACCOUNTANT);

            if (accountants != null && accountants.length > 0) {
                AID tribeAccountant = accountants[0];

                ACLMessage confirmMsg = new ACLMessage(ACLMessage.INFORM);
                confirmMsg.addReceiver(tribeAccountant);
                confirmMsg.setLanguage(codec.getName());
                confirmMsg.setOntology(ontologyTeam2.getName());
                confirmMsg.setConversationId("confirm-unit-payment");

                String content = tribeName + ":" + unitAID.getLocalName();
                confirmMsg.setContent(content);

                send(confirmMsg);
                log.info(LOG_PREFIX + "Confirmed payment for new unit: " + unitAID.getLocalName());
            }
        }


    private void createUnitControllerForTribe(String unitName) {
        String agentName = "UnitController_" + unitName;


        char unitNumber = unitName.replaceAll("[^0-9]+", " ").charAt(1);
        //TODO: Add switch here to use different UnitController classes depending on Tribe
        try {

            AgentController controller = switch (unitNumber) {
                case '3'-> getContainerController().createNewAgent(
                        agentName,
                        "es.upm.emse.absd.team" + unitNumber + ".agents.tribe.AgUnitController",
                        new Object[]{unitName}
                );
                case '1' -> getContainerController().createNewAgent(
                            agentName,
                            "es.upm.emse.absd.team" + unitNumber + ".tribe.UnitController", // full class name
                            new Object[]{unitName}
                    );
                case '2' -> getContainerController().createNewAgent(
                            agentName,
                            "es.upm.emse.absd.team" + unitNumber + ".agents.tribe.UnitController", // full class name
                            new Object[]{unitName}
                    );
                default -> throw new IllegalStateException("Unexpected value: " + unitNumber);
            };

            controller.start();
            log.info(LOG_PREFIX + "Spawned UnitController agent for unit " + unitName);
        } catch (Exception e) {
            log.severe(LOG_PREFIX + "Failed to create UnitController for unit " + unitName + ": " + e.getMessage());
        }
    }

    private void sendAllocateUnitToUnitController(String unitName, AID unitAID, Coordinate baseLocation) {
        AID unitControllerAID = new AID("UnitController_" + unitName, AID.ISLOCALNAME);

        AllocateUnit allocateUnit = new AllocateUnit();
        allocateUnit.setInitialPosition(baseLocation);

        ACLMessage msg = new ACLMessage(ACLMessage.INFORM);
        msg.addReceiver(unitControllerAID);
        msg.setConversationId(Utils.ALLOCATE_UNIT_INFORM);
        msg.setLanguage(codec.getName());
        msg.setOntology(ontologyWOA.getName());

        try {
            getContentManager().fillContent(msg, new Action(unitControllerAID, allocateUnit));
            send(msg);
            log.info(LOG_PREFIX + "Informed UnitController_" + unitName + " about unit allocation.");
        } catch (Exception e) {
            log.severe(LOG_PREFIX + "Failed to send allocation message to UnitController_" + unitName + ": " + e.getMessage());
        }
    }

    private void searchMapManager() {
        AID[] mapManagers = Utils.searchDF(this, Utils.MAP_MANAGER);

        if (mapManagers != null && mapManagers.length > 0) {
            mapManagerAID = mapManagers[0];
            log.info(LOG_PREFIX + "Found MapManager: " + mapManagerAID.getLocalName());
        } else {
            log.severe(LOG_PREFIX + "No MapManager found.");
        }
    }
    private void searchBuildingManager() {
        AID[] buildingManagers = Utils.searchDF(this, Utils.BUILDING_MANAGER);

        if (buildingManagers != null && buildingManagers.length > 0) {
            buildingManagerAID = buildingManagers[0];
            log.info(LOG_PREFIX + "Found BuildingManager: " + buildingManagerAID.getLocalName());
        } else {
            log.severe(LOG_PREFIX + "No BuildingManager found.");
        }
    }
    private void searchTribeAccountant() {
        AID[] tribeAccountants = Utils.searchDF(this, Utils.TRIBE_ACCOUNTANT);

        if (tribeAccountants != null && tribeAccountants.length > 0) {
            tribeAccountantAID = tribeAccountants[0];
            log.info(LOG_PREFIX + "Found BuildingManager: " + tribeAccountantAID.getLocalName());
        } else {
            log.severe(LOG_PREFIX + "No BuildingManager found.");
        }
    }

    private void informMapManagerNewUnitCreated(AID unitAID, Coordinate baseLocation) {
        ACLMessage informMsg = new ACLMessage(ACLMessage.INFORM);
        informMsg.addReceiver(mapManagerAID);
        informMsg.setConversationId("inform-mapManager-newUnit");

        try {
            // You can define a wrapper class or use an array/object array to send both pieces
            Object[] content = new Object[] { unitAID, baseLocation };
            informMsg.setContentObject(content);
            send(informMsg);
            log.info(LOG_PREFIX + "Informed MapManager about new Unit " + unitAID.getLocalName());
        } catch (IOException e) {
            log.severe(LOG_PREFIX + "Failed to inform MapManager of new unit: " + e.getMessage());
        }
    }





    private void informTribeAccountantNewUnitCreated(String tribeName, AssignNewUnit assignNewUnit) {
        AID[] unitManagers = Utils.searchDF(this, Utils.TRIBE_ACCOUNTANT);

        if (unitManagers != null && unitManagers.length > 0) {
            AID tribeAccountant = unitManagers[0];

            ACLMessage informMsg = new ACLMessage(ACLMessage.INFORM);
            informMsg.addReceiver(tribeAccountant);
            informMsg.setLanguage(codec.getName());
            informMsg.setOntology(ontologyWOA.getName());
            informMsg.setConversationId(Utils.ASSIGN_NEW_UNIT_INFORM);


            try {
                getContentManager().fillContent(informMsg, new Action(tribeAccountant, assignNewUnit));
                send(informMsg);
                log.info(LOG_PREFIX + "Inform TribeAccountant about new Unit " + assignNewUnit.getUnitID().getLocalName());
            } catch (Exception e) {
                log.severe(LOG_PREFIX + "Failed to inform TribeAccountant of new unit: " + e.getMessage());
            }
        }
    }

    private void registerInYellowPages() {
        if (Utils.register(this, Utils.UNIT_MANAGER)) {
            log.info(LOG_PREFIX + "service registered in Yellow Pages.");
        } else {
            log.severe(LOG_PREFIX + "Failed to register service in Yellow Pages.");
        }
    }

    private void requestInitialLocation(String tribeName, AID tribeControllerAID) {
        AID[] mapManagers = Utils.searchDF(this, Utils.MAP_MANAGER);

        if (mapManagers.length > 0) {
            AID mapManager = mapManagers[0];

            RequestUnitDimensions dimensionRequest = new RequestUnitDimensions();
            dimensionRequest.setTribeName(tribeName);

            ACLMessage request = new ACLMessage(ACLMessage.REQUEST);
            request.addReceiver(mapManager);
            request.setOntology(ontologyTeam2.getName());
            request.setLanguage(codec.getName());
            request.setConversationId("request-initial-dimensions");

            try {
                getContentManager().fillContent(request,new Action(mapManager, dimensionRequest));
                send(request);
                log.info(LOG_PREFIX + "Requested initial location for tribe: " + tribeName);
            } catch (Codec.CodecException | OntologyException e) {
                e.printStackTrace();
            }
        }
    }



}