package es.upm.emse.absd.team2.agents.platform;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.actions.AssignNewUnit;
import es.upm.emse.absd.ontology.actions.InformInitialResources;
import es.upm.emse.absd.ontology.concepts.Gold;
import es.upm.emse.absd.ontology.concepts.Stone;
import es.upm.emse.absd.ontology.concepts.StorageCapacity;
import es.upm.emse.absd.ontology.concepts.Wood;
import es.upm.emse.absd.team2.ontology.OntologyTeam2;
import es.upm.emse.absd.team2.ontology.actions.InformRegistration;
import jade.content.ContentElement;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.OntologyException;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.core.behaviours.OneShotBehaviour;
import jade.lang.acl.MessageTemplate;
import lombok.extern.java.Log;
import jade.content.onto.basic.Action;
import java.util.HashMap;
import java.util.Map;

import jade.core.AID;
import jade.lang.acl.ACLMessage;

import static es.upm.emse.absd.Utils.*;

@Log
public class TribeAccountant extends Agent {
    private static final String LOG_PREFIX = ANSI_PURPLE + "TribeAccountant: ";

    private final Codec codec = new SLCodec();
    private final Ontology ontologyWOA = OntologyWOA.getInstance();
    private final Ontology ontologyTeam2 = OntologyTeam2.getInstance();


    private float initialStorage;
    private float initialStone;
    private float initialGold;
    private float initialWood;

    private Map<String, TribeResources> tribeResourcesMap = new HashMap<>();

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

    }

    private void registerInYellowPages() {
        // Register the service
        if (Utils.register(this, TRIBE_ACCOUNTANT)) {
            log.info("Tribe Accountant service registered in Yellow Pages.");
        } else {
            log.severe("Failed to register Tribe Accountant service in Yellow Pages.");
        }
    }

    private void createTribeRecord(String tribeName) {
        TribeResources resources = new TribeResources(initialGold, initialWood, initialStone, initialStorage);
        tribeResourcesMap.put(tribeName, resources);
        log.info(LOG_PREFIX + "created Tribe Record for " + tribeName);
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
                        createTribeRecord(tribeAID.getLocalName());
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

    CyclicBehaviour EoM = new CyclicBehaviour() {
        public void action() {
            MessageTemplate mtm = MessageTemplate.and(
                    MessageTemplate.MatchPerformative(ACLMessage.SUBSCRIBE),
                    MessageTemplate.MatchSender(new AID("RegistrationManager", AID.ISLOCALNAME))  // Match the ontologyWOA set in the accountant
            );
            ACLMessage msg = blockingReceive(mtm);
            if (msg != null) {
                log.info(LOG_PREFIX + this.getAgent().getLocalName() + " received end of match notification");
            }
        }
    };

    private void sendResourcesToTribeController(AID tribeControllerAID) {
        log.info("Preparing to send resources to " + tribeControllerAID.getLocalName() + "...");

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
                    MessageTemplate.MatchConversationId("inform-tribeAccountant-newUnit")
            );

            ACLMessage msg = receive(mt);

            if (msg != null) {
                try {
                    ContentElement ce = getContentManager().extractContent(msg);
                    if (ce instanceof Action act &&
                            act.getAction() instanceof AssignNewUnit assignNewUnit) {

                        AID unitId = assignNewUnit.getUnitID();
                        String tribe = assignNewUnit.getUnitID().getLocalName().split("_")[0];

                        //TODO check if this how and where number of units of a tribe shall be stored
                        tribeResourcesMap.get(tribe).getUnits().add(unitId);
                        log.info(LOG_PREFIX + "received tribe registration: " + unitId.getLocalName());
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
    }
}
