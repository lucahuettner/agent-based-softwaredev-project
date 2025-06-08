package es.upm.emse.absd.team2.agents.platform;

import es.upm.emse.absd.UIHelper;
import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.actions.AssignNewUnit;
import es.upm.emse.absd.ontology.actions.InformInitialResources;
import es.upm.emse.absd.ontology.actions.InformTribeResources;
import es.upm.emse.absd.ontology.concepts.*;
import es.upm.emse.absd.team2.Team2Utils;
import es.upm.emse.absd.team2.agents.platform.behaviours.TribeAccountant.HandleResourceInformationBehaviour;
import es.upm.emse.absd.team2.agents.platform.behaviours.resourcemanager.ResourceExtractionReport;
import es.upm.emse.absd.team2.ontology.OntologyTeam2;
import es.upm.emse.absd.team2.ontology.actions.InformConstructionComplete;
import es.upm.emse.absd.team2.ontology.actions.InformRegistration;
import jade.content.ContentElement;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.OntologyException;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.MessageTemplate;
import jade.lang.acl.UnreadableException;
import lombok.Getter;
import lombok.extern.java.Log;
import jade.content.onto.basic.Action;
import java.util.HashMap;
import java.util.Map;

import jade.core.AID;
import jade.lang.acl.ACLMessage;

import static es.upm.emse.absd.Utils.*;
import static es.upm.emse.absd.team2.Team2Utils.extractTribeNumber;

@Log
public class TribeAccountant extends Agent {
    @Getter
    private static final String LOG_PREFIX = ANSI_PURPLE + "TribeAccountant: ";

    @Getter
    private final Codec codec = new SLCodec();
    private final Ontology ontologyWOA = OntologyWOA.getInstance();
    @Getter
    private final Ontology ontologyTeam2 = OntologyTeam2.getInstance();

    private float initialStorage;
    private float initialStone;
    private float initialGold;
    private float initialWood;
    private int costTownhallWood;
    private int costTownhallGold;
    private int costTownhallStone;

    private int costStoreWood;
    private int costStoreGold;
    private int costStoreStone;

    private int costUnitGold;

    // Map tribeNumber to TribeResources object
    @Getter
    private Map<Integer, TribeResources> tribeResourcesMap = new HashMap<>();
    //Map tribeNumber to AID of the tribe controller
    private Map<Integer, AID> tribeAIDMap = new HashMap<>();

    @Override
    protected void setup() {
        initialStorage = Float.parseFloat(Utils.getConfigProperty("initial_storage"));
        initialStone = Float.parseFloat(Utils.getConfigProperty("initial_stone"));
        initialGold = Float.parseFloat(Utils.getConfigProperty("initial_gold"));
        initialWood = Float.parseFloat(Utils.getConfigProperty("initial_wood"));

        log.info(LOG_PREFIX + "initialStorage: " + initialStorage);
        log.info(LOG_PREFIX + "initialStone: " + initialStone);
        log.info(LOG_PREFIX + "initialGold: " + initialGold);
        log.info(LOG_PREFIX + "initialWood: " + initialWood);

        costTownhallWood = Integer.parseInt(Utils.getConfigProperty("cost_townhall_wood"));
        costTownhallGold = Integer.parseInt(Utils.getConfigProperty("cost_townhall_gold"));
        costTownhallStone = Integer.parseInt(Utils.getConfigProperty("cost_townhall_stone"));

        costStoreWood = Integer.parseInt(Utils.getConfigProperty("cost_store_wood"));
        costStoreGold = Integer.parseInt(Utils.getConfigProperty("cost_store_gold"));
        costStoreStone = Integer.parseInt(Utils.getConfigProperty("cost_store_stone"));

        costUnitGold = Integer.parseInt(Utils.getConfigProperty("cost_unit_gold"));

        registerInYellowPages();
        getContentManager().registerLanguage(codec);
        getContentManager().registerOntology(ontologyWOA);
        getContentManager().registerOntology(ontologyTeam2);

        addBehaviour(new HandleRegisterInformBehaviour());
        addBehaviour(new HandleUnitCreationInformBehaviour());
        addBehaviour(new HandleResourceExtractionInformBehaviour());
        addBehaviour(new HandleResourceCheckRequestBehaviour());
        addBehaviour(new HandleFreezeOrReleaseBehaviour());
        addBehaviour(new HandleFreezeUnitResourcesBehaviour());
        addBehaviour(new HandleConfirmUnitPaymentBehaviour());
        addBehaviour(new HandleConstructionInformBehaviour());
        addBehaviour(new HandleResourceInformationBehaviour(this));
    }

    private void registerInYellowPages() {
        // Register the service
        if (Utils.register(this, TRIBE_ACCOUNTANT)) {
            log.info("Tribe Accountant service registered in Yellow Pages.");
        } else {
            log.severe("Failed to register Tribe Accountant service in Yellow Pages.");
        }
    }

    private boolean hasEnoughResources(TribeResources resources, Map<String, Integer> cost) {
        return resources.getGold() >= cost.getOrDefault("gold", 0)
                && resources.getWood() >= cost.getOrDefault("wood", 0)
                && resources.getStone() >= cost.getOrDefault("stone", 0);
    }

    private void createTribeRecord(int tribeNumber) {
        TribeResources resources = new TribeResources(initialGold, initialWood, initialStone, initialStorage);
        tribeResourcesMap.put(tribeNumber, resources);
        log.info(LOG_PREFIX + "created Tribe Record for " + tribeNumber);
    }

    private void informTribeControllerResourceChanged(int tribeNumber) {
        ACLMessage msg = new ACLMessage(ACLMessage.INFORM);
        AID tribeControllerAID = tribeAIDMap.get(tribeNumber);
        msg.addReceiver(tribeControllerAID);
        msg.setLanguage(codec.getName());
        msg.setOntology(OntologyWOA.ONTOLOGY_NAME);

        Gold currentGold = new Gold();
        currentGold.setAmountG(tribeResourcesMap.get(tribeNumber).getGold());
        Wood currentWood = new Wood();
        currentWood.setAmountW(tribeResourcesMap.get(tribeNumber).getWood());
        Stone currentStone = new Stone();
        currentStone.setAmountS(tribeResourcesMap.get(tribeNumber).getStone());
        StorageCapacity storage = new StorageCapacity();
        storage.setSize(tribeResourcesMap.get(tribeNumber).getStorageCapacity());

        InformTribeResources informTribeResources = new InformTribeResources();
        informTribeResources.setGold(currentGold);
        informTribeResources.setWood(currentWood);
        informTribeResources.setStone(currentStone);
        informTribeResources.setStorageCapacity(storage);

        try {
            // Create an action to inform the tribe controller about resource changes
            Action action = new Action(tribeControllerAID, informTribeResources);
            getContentManager().fillContent(msg, action);
            send(msg);
            log.info(LOG_PREFIX + "informed tribe controller about resource changes: " + tribeControllerAID.getLocalName());
        } catch (Codec.CodecException | OntologyException e) {
            log.severe(LOG_PREFIX + "Failed to inform tribe controller about resource change: " + e.getMessage());
        }
    }

    private class HandleRegisterInformBehaviour extends CyclicBehaviour {
        @Override
        public void action() {
            MessageTemplate mt = MessageTemplate.and(
                    MessageTemplate.MatchOntology(ontologyTeam2.getName()),
                    MessageTemplate.MatchConversationId("inform-accountant-registration")
            );

            ACLMessage msg = receive(mt);
            if (msg != null) {
                try {
                    ContentElement ce = getContentManager().extractContent(msg);
                    if (ce instanceof Action act &&
                            act.getAction() instanceof InformRegistration info) {

                        AID tribeAID = info.getTribeAID();
                        int tribeNumber = extractTribeNumber(tribeAID.getLocalName());
                        log.info(LOG_PREFIX + "received tribe registration: " + tribeAID.getLocalName());

                        createTribeRecord(tribeNumber);
                        tribeAIDMap.put(tribeNumber, tribeAID);
                        sendInitialResourcesToTribeController(tribeAID);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            } else {
                block();
            }
        }
    }

    private void sendInitialResourcesToTribeController(AID tribeControllerAID) {

        ACLMessage msg = new ACLMessage(ACLMessage.INFORM);
        msg.addReceiver(tribeControllerAID);  // Use the AID passed as a parameter
        msg.setLanguage(codec.getName());
        msg.setOntology(OntologyWOA.ONTOLOGY_NAME);  // Use ontologyWOA constant

        // Create ontologyWOA objects
        Gold gold = new Gold();
        gold.setAmountG(initialGold);

        Wood wood = new Wood();
        wood.setAmountW(initialWood);

        Stone stone = new Stone();
        stone.setAmountS(initialStone);

        StorageCapacity storage = new StorageCapacity();
        storage.setSize(initialStorage);

        // Wrap in InformInitialResources action
        InformInitialResources informAction = new InformInitialResources();
        informAction.setGold(gold);
        informAction.setWood(wood);
        informAction.setStone(stone);
        informAction.setStorageCapacity(storage);

        try {
            // Fill the content using the Action object (don't instantiate Action directly)
            Action actionWrapper = new Action(tribeControllerAID, informAction);
            getContentManager().fillContent(msg, actionWrapper);  // Wrap with the correct action instance

            send(msg);
            log.info(LOG_PREFIX + "Sent initial resources to " + tribeControllerAID.getLocalName());
        } catch (Codec.CodecException | OntologyException e) {
            log.severe(LOG_PREFIX + "Failed to encode message: " + e.getMessage());
        }
    }

    private class HandleUnitCreationInformBehaviour extends CyclicBehaviour {
        @Override
        public void action() {
            MessageTemplate mt = MessageTemplate.and(
                    MessageTemplate.MatchOntology(ontologyWOA.getName()),
                    MessageTemplate.MatchConversationId(Utils.ASSIGN_NEW_UNIT_INFORM)
            );

            ACLMessage msg = receive(mt);

            if (msg != null) {
                try {
                    ContentElement ce = getContentManager().extractContent(msg);
                    if (ce instanceof Action act &&
                            act.getAction() instanceof AssignNewUnit assignNewUnit) {

                        AID unitId = assignNewUnit.getUnitID();
                        String tribe = assignNewUnit.getUnitID().getLocalName().split("_")[1];
                        int tribeNumber = extractTribeNumber(tribe);

                        //TODO check if this how and where number of units of a tribe shall be stored
                        tribeResourcesMap.get(tribeNumber).getUnits().add(unitId);
                        log.info(LOG_PREFIX + "received unit creation: " + unitId.getLocalName());
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
    }

    private class HandleConstructionInformBehaviour extends CyclicBehaviour {
        @Override
        public void action() {
            MessageTemplate mt = MessageTemplate.and(
                    MessageTemplate.and(
                            MessageTemplate.MatchOntology(ontologyTeam2.getName()),
                            MessageTemplate.MatchConversationId(Team2Utils.INFORM_CONSTRUCTION_COMPLETE)
                    ),
                    MessageTemplate.MatchPerformative(ACLMessage.INFORM)
            );

            ACLMessage msg = receive(mt);
            if (msg != null) {
                try {
                    ContentElement ce = getContentManager().extractContent(msg);
                    if (ce instanceof Action act &&
                            act.getAction() instanceof InformConstructionComplete inform) {

                        String tribeName = "Tribe" + inform.getTribeNumber() + "Controller";
                        TribeResources resources = tribeResourcesMap.get(inform.getTribeNumber());
                        float store_storage_size = Float.parseFloat(Utils.getConfigProperty("storage_capability"));

                        if (resources != null) {

                            // Update resources based on the building type
                            if (inform.getBuildingType().equals(Building.BuildingTypes.STORE)) {
                                resources.setStorageCapacity(resources.getStorageCapacity() + store_storage_size);
                                resources.setStoreBuildingsCount(resources.getStoreBuildingsCount() + 1);
                                log.info(LOG_PREFIX + "Updated resources for " + tribeName +
                                        ": Storage Capacity now " + resources.getStorageCapacity());
                            } else if (inform.getBuildingType().equals(Building.BuildingTypes.TOWN_HALL)) {
                                resources.setTownHallBuildingsCount(resources.getTownHallBuildingsCount() + 1);
                                log.info(LOG_PREFIX + "Updated resources for " + tribeName +
                                        ": Town Hall Buildings Count now " + resources.getTownHallBuildingsCount());
                            } else {
                                log.warning(LOG_PREFIX + "Unknown building type: " + inform.getBuildingType());
                            }

                        } else {
                            log.info(LOG_PREFIX + tribeResourcesMap);
                            log.warning(LOG_PREFIX + "Tribe not found: " + tribeName);
                        }
                    }
                } catch (Exception e) {
                    log.severe(LOG_PREFIX + "Failed to process construction inform: " + e.getMessage());
                }
            } else {
                block();
            }
        }
    }

    private class HandleResourceExtractionInformBehaviour extends CyclicBehaviour {
        @Override
        public void action() {
            MessageTemplate mt = MessageTemplate.MatchConversationId("inform-resource-extraction");
            ACLMessage msg = receive(mt);

            if (msg != null) {
                try {
                    Object obj = msg.getContentObject();
                    if (obj instanceof ResourceExtractionReport report) {
                        String tribeName = report.getTribeName();
                        Map<String, Integer> extracted = report.getExtractedResources();

                        TribeResources resources = tribeResourcesMap.get(extractTribeNumber(tribeName));

                        if (resources != null) {
                            for (Map.Entry<String, Integer> entry : extracted.entrySet()) {
                                String type = entry.getKey();
                                int amount = entry.getValue();

                                switch (type) {
                                    case "Gold" -> resources.setGold(resources.getGold() + amount);
                                    case "Stone" -> resources.setStone(resources.getStone() + amount);
                                    case "Wood" -> resources.setWood(resources.getWood() + amount);
                                    default -> log.warning(LOG_PREFIX + "Unknown resource type: " + type);
                                }

                                log.info(LOG_PREFIX + "Updated resources for " + tribeName +
                                        ": +" + amount + " " + type);

                                int tribeNumber = extractTribeNumber(tribeName);
                                AID agentAID = msg.getSender();
                                int unitId = (agentAID != null) ? MapManager.getOrAssignUnitId(agentAID) : -1;
                                if (unitId == -1) {
                                    log.warning(LOG_PREFIX + "Failed to get agent ID for unit: " + agentAID.getLocalName());
                                    continue;
                                }
                                String resourceName = type.toLowerCase(); // ensure it's "wood", "gold", etc.

                                UIHelper.notifyResourceGain(tribeNumber, unitId, resourceName, amount);

                            }
                        } else {
                            log.warning(LOG_PREFIX + "Tribe not found: " + tribeName);
                        }
                    }
                } catch (UnreadableException e) {
                    log.severe(LOG_PREFIX + "Failed to read resource extraction message: " + e.getMessage());
                }
            } else {
                block();
            }
        }
    }

    private class HandleResourceCheckRequestBehaviour extends CyclicBehaviour {
        @Override
        public void action() {
            MessageTemplate mt = MessageTemplate.MatchConversationId("check-resources-simple");
            ACLMessage msg = receive(mt);

            if (msg != null) {
                try {
                    String content = msg.getContent(); // "unitID=UnitController_Tribe2Controller_unit2;wood=100;gold=50;stone=75"
                    Map<String, String> params = parseContent(content);

                    String unitID = params.get("unitID");
                    int requiredWood = Integer.parseInt(params.get("wood"));
                    int requiredGold = Integer.parseInt(params.get("gold"));
                    int requiredStone = Integer.parseInt(params.get("stone"));

                    // Extract tribe from unit ID: "UnitController_Tribe2Controller_unit2" -> "Tribe2Controller"
                    String[] parts = unitID.split("_");
                    if (parts.length < 2) {
                        log.warning(LOG_PREFIX + "Invalid unitID format: " + unitID);
                        return;
                    }
                    String tribeName = parts[1];
                    int tribeNumber = extractTribeNumber(tribeName);
                    TribeResources resources = tribeResourcesMap.get(tribeNumber);

                    if (resources == null) {
                        log.warning(LOG_PREFIX + "No resources found for tribe: " + tribeName);
                        return;
                    }

                    boolean enough = resources.getWood() >= requiredWood &&
                            resources.getGold() >= requiredGold &&
                            resources.getStone() >= requiredStone;

                    ACLMessage reply = msg.createReply();
                    reply.setPerformative(ACLMessage.INFORM);
                    reply.setContent(enough ? "OK" : "NOT_ENOUGH");

                    send(reply);

                    log.info(LOG_PREFIX + "Resource check for unit " + unitID + ": " + (enough ? "OK" : "NOT_ENOUGH"));

                } catch (Exception e) {
                    log.severe(LOG_PREFIX + "Failed to handle resource check: " + e.getMessage());
                    e.printStackTrace();
                }
            } else {
                block();
            }
        }

        private Map<String, String> parseContent(String content) {
            Map<String, String> map = new HashMap<>();
            String[] parts = content.split(";");
            for (String part : parts) {
                String[] keyValue = part.split("=");
                if (keyValue.length == 2) {
                    map.put(keyValue[0], keyValue[1]);
                }
            }
            return map;
        }
    }

    private Map<String, Integer> getBuildingCost(String buildingType) {
        Map<String, Integer> cost = new HashMap<>();

        switch (buildingType) {
            case Building.BuildingTypes.TOWN_HALL:
                cost.put("wood", costTownhallWood);
                cost.put("gold", costTownhallGold);
                cost.put("stone", costTownhallStone);
                break;
            case Building.BuildingTypes.STORE:
                cost.put("wood", costStoreWood);
                cost.put("gold", costStoreGold);
                cost.put("stone", costStoreStone);
                break;
            default:
                log.warning(LOG_PREFIX + "Unknown building type: " + buildingType);
                break;
        }

        return cost;
    }


    private class HandleFreezeOrReleaseBehaviour extends CyclicBehaviour {
        @Override
        public void action() {
            MessageTemplate mt = MessageTemplate.or(
                    MessageTemplate.MatchConversationId("freeze-resources"),
                    MessageTemplate.MatchConversationId("release-resources")
            );

            ACLMessage msg = receive(mt);

            if (msg != null) {
                try {
                    String[] parts = msg.getContent().split(":"); // Format: "Tribe2Controller:HOUSE"
                    if (parts.length != 2) {
                        log.warning(LOG_PREFIX + "FreezeOrRelease: Invalid message content: " + msg.getContent());
                        return;
                    }

                    String tribe = parts[0];
                    String buildingType = parts[1];
                    int tribeNumber = extractTribeNumber(tribe);
                    TribeResources resources = tribeResourcesMap.get(tribeNumber);

                    if (resources == null) {
                        log.warning(LOG_PREFIX + "No resources found for tribe: " + tribe);
                        return;
                    }

                    Map<String, Integer> cost = getBuildingCost(buildingType);
                    if (cost == null) {
                        log.warning(LOG_PREFIX + "No cost defined for building: " + buildingType);
                        return;
                    }

                    synchronized (resources) {
                        if (msg.getConversationId().equals("freeze-resources")) {
                            // SECOND CHECK — ensure enough resources are available before deducting
                            if (hasEnoughResources(resources, cost)) {
                                resources.setGold(resources.getGold() - cost.getOrDefault("gold", 0));
                                resources.setWood(resources.getWood() - cost.getOrDefault("wood", 0));
                                resources.setStone(resources.getStone() - cost.getOrDefault("stone", 0));

                                log.info(LOG_PREFIX + "Resources deducted for construction of " + buildingType + " by " + tribe);

                                informTribeControllerResourceChanged(tribeNumber);
                            } else {
                                log.warning(LOG_PREFIX + "Not enough resources for " + buildingType + " by " + tribe);
                                // Optionally send a failure message back to requester
                                ACLMessage reply = msg.createReply();
                                reply.setPerformative(ACLMessage.FAILURE);
                                reply.setContent("INSUFFICIENT_RESOURCES");
                                myAgent.send(reply);
                            }
                        } else {
                            // Refund
                            resources.setGold(resources.getGold() + cost.getOrDefault("gold", 0));
                            resources.setWood(resources.getWood() + cost.getOrDefault("wood", 0));
                            resources.setStone(resources.getStone() + cost.getOrDefault("stone", 0));

                            log.info(LOG_PREFIX + "Resources refunded for failed construction of " + buildingType + " by " + tribe);

                            informTribeControllerResourceChanged(tribeNumber);
                        }
                    }

                } catch (Exception e) {
                    log.severe(LOG_PREFIX + "Error in HandleFreezeOrReleaseBehaviour: " + e.getMessage());
                    e.printStackTrace();
                }
            } else {
                block();
            }
        }
    }


    private Map<String, Integer> getUnitCost() {
        Map<String, Integer> cost = new HashMap<>();
        cost.put("gold", costUnitGold);
        return cost;
    }

    public boolean enoughResourcesForUnitCreation(TribeResources resources) {
        return (resources.gold >= costUnitGold);
    }

    private class HandleFreezeUnitResourcesBehaviour extends CyclicBehaviour {
        @Override
        public void action() {
            MessageTemplate mt = MessageTemplate.or(MessageTemplate.MatchConversationId("freeze-unit-resources"),
                    MessageTemplate.MatchConversationId("release-unit-resources"));

            ACLMessage msg = receive(mt);

            if (msg != null) {
                try {
                    String[] parts = msg.getContent().split(":"); // Format: "Tribe2Controller"
                    if (parts.length != 2) {
                        log.warning(LOG_PREFIX + "FreezeUnitResources: Invalid message content: " + msg.getContent());
                        return;
                    }

                    String tribe = parts[0];
                    int tribeNumber = extractTribeNumber(tribe);
                    TribeResources resources = tribeResourcesMap.get(tribeNumber);

                    if (resources == null) {
                        log.warning(LOG_PREFIX + "No resources found for tribe: " + tribe);
                        return;
                    }

                    Map<String, Integer> cost = getUnitCost();
                    if (cost == null) {
                        log.warning(LOG_PREFIX + "No cost defined for unit creation");
                        return;
                    }

                    synchronized (resources) {
                        if (msg.getConversationId().equals("freeze-resources")) {
                            if (hasEnoughResources(resources, cost)) {
                                resources.setGold(resources.getGold() - cost.getOrDefault("gold", 0));
                                resources.setWood(resources.getWood() - cost.getOrDefault("wood", 0));
                                resources.setStone(resources.getStone() - cost.getOrDefault("stone", 0));

                                log.info(LOG_PREFIX + "Resources deducted for unit creation by " + tribe);
                                informTribeControllerResourceChanged(tribeNumber);

                                ACLMessage reply = msg.createReply();
                                reply.setPerformative(ACLMessage.AGREE);
                                reply.setConversationId("freeze-unit-resources-reply");
                                reply.setContent("SUFFICIENT RESOURCES");
                                send(reply);
                            } else {
                                log.warning(LOG_PREFIX + "Not enough resources for unit creation by " + tribe);
                                ACLMessage reply = msg.createReply();
                                reply.setConversationId("freeze-unit-resources-reply");
                                reply.setPerformative(ACLMessage.FAILURE);
                                reply.setContent("INSUFFICIENT_RESOURCES");
                                send(reply);
                                log.info(LOG_PREFIX + "Resources deducted for unit creation by " + tribe);
                            }
                        }
                        // if match phase is over and creation is not finished --> refund
                        else if (msg.getConversationId().equals("release-unit-resources")) {
                            resources.setGold(resources.getGold() + cost.getOrDefault("gold", 0));
                            resources.setWood(resources.getWood() + cost.getOrDefault("wood", 0));
                            resources.setStone(resources.getStone() + cost.getOrDefault("stone", 0));

                            log.info(LOG_PREFIX + "Resources refunded for failed unit creation by " + tribe);
                        }
                    }

                } catch (Exception e) {
                    log.severe(LOG_PREFIX + "Error in HandleFreezeUnitResourcesBehaviour");
                }
            } else {
                block();
            }
        }
    }

    private class HandleConfirmUnitPaymentBehaviour extends CyclicBehaviour {
        @Override
        public void action() {
            MessageTemplate mt = MessageTemplate.MatchConversationId("confirm-unit-payment");
            ACLMessage msg = receive(mt);

            if (msg != null) {
                try {
                    String[] parts = msg.getContent().split(":"); // Format: "Tribe2Controller:UnitController_Tribe2Controller_unit2"
                    if (parts.length != 2) {
                        log.warning(LOG_PREFIX + "ConfirmUnitPayment: Invalid message content: " + msg.getContent());
                        return;
                    }

                    String tribe = parts[0];
                    String unitID = parts[1];
                    int tribeNumber = extractTribeNumber(tribe);
                    TribeResources resources = tribeResourcesMap.get(tribeNumber);

                    if (resources == null) {
                        log.warning(LOG_PREFIX + "No resources found for tribe: " + tribe);
                        return;
                    }

                    // Log the finalization of the payment
                    log.info(LOG_PREFIX + "Finalized payment for unit: " + unitID + " by tribe: " + tribe);

                } catch (Exception e) {
                    log.severe(LOG_PREFIX + "Error in HandleConfirmUnitPaymentBehaviour: " + e.getMessage());
                    e.printStackTrace();
                }
            } else {
                block();
            }
        }
    }

}
