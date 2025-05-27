package es.upm.emse.absd.team2.agents.platform;

import es.upm.emse.absd.UIHelper;
import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.actions.AssignNewUnit;
import es.upm.emse.absd.ontology.actions.InformInitialResources;
import es.upm.emse.absd.ontology.concepts.*;
import es.upm.emse.absd.team2.Team2Utils;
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

    private Map<Integer, TribeResources> tribeResourcesMap = new HashMap<>();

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

        registerInYellowPages();
        getContentManager().registerLanguage(codec);
        getContentManager().registerOntology(ontologyWOA);
        getContentManager().registerOntology(ontologyTeam2);

        addBehaviour(new HandleRegisterInformBehaviour());
        addBehaviour(new HandleUnitCreationInformBehaviour());
        addBehaviour(new HandleResourceExtractionInformBehaviour());
        addBehaviour(new HandleConstructionInformBehaviour());

    }

    private void registerInYellowPages() {
        // Register the service
        if (Utils.register(this, TRIBE_ACCOUNTANT)) {
            log.info("Tribe Accountant service registered in Yellow Pages.");
        } else {
            log.severe("Failed to register Tribe Accountant service in Yellow Pages.");
        }
    }

    private void createTribeRecord(int tribeNumber) {
        TribeResources resources = new TribeResources(initialGold, initialWood, initialStone, initialStorage);
        tribeResourcesMap.put(tribeNumber, resources);
        log.info(LOG_PREFIX + "created Tribe Record for " + tribeNumber);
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
                        log.info(LOG_PREFIX + "received tribe registration: " + tribeAID.getLocalName());
                        createTribeRecord(extractTribeNumber(tribeAID.getLocalName()));
                        sendResourcesToTribeController(tribeAID);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            } else {
                block();
            }
        }
    }

    private void sendResourcesToTribeController(AID tribeControllerAID) {
        log.info("Preparing to send resources to " + tribeControllerAID.getLocalName() + "...");

        ACLMessage msg = new ACLMessage(ACLMessage.INFORM);
        msg.addReceiver(tribeControllerAID);  // Use the AID passed as a parameter
        msg.setLanguage(codec.getName());
        msg.setOntology(OntologyWOA.ONTOLOGY_NAME);  // Use ontologyWOA constant
        msg.setConversationId(Utils.INITIAL_RESOURCES_INFORM);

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
            log.info("Sent initial resources to " + tribeControllerAID.getLocalName());
        } catch (Codec.CodecException | OntologyException e) {
            log.severe("Failed to encode message: " + e.getMessage());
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
                        log.info(LOG_PREFIX + "received tribe registration: " + unitId.getLocalName());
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

                        if (resources != null) {

                            // Update resources based on the building type
                            if (inform.getBuildingType().equals(Building.BuildingTypes.STORE)) {
                                //TODO(Luca): Use actual storage capacity from config
                                resources.setStorageCapacity(resources.getStorageCapacity() + 50);
                                resources.setStoreBuildingsCount(resources.getStoreBuildingsCount() + 1);
                            } else if (inform.getBuildingType().equals(Building.BuildingTypes.TOWN_HALL)) {
                                resources.setTownHallBuildingsCount(resources.getTownHallBuildingsCount() + 1);
                            } else {
                                log.warning(LOG_PREFIX + "Unknown building type: " + inform.getBuildingType());
                            }

                            log.info(LOG_PREFIX + "Updated resources for " + tribeName +
                                    ": Storage Capacity now " + resources.getStorageCapacity());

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

                                int playerId = Integer.parseInt(tribeName.replaceAll("[^0-9]", ""));
                                AID agentAID = msg.getSender();
                                int agentId = (agentAID != null) ? MapManager.getOrAssignUnitId(agentAID) : -1;
                                    String resourceName = type.toLowerCase(); // ensure it's "wood", "gold", etc.

                                UIHelper.notifyResourceGain(playerId, agentId, resourceName, amount);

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


}
