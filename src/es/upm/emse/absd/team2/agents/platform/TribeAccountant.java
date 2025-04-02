package es.upm.emse.absd.team2.agents.platform;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.actions.InformInitialResources;
import es.upm.emse.absd.ontology.concepts.Gold;
import es.upm.emse.absd.ontology.concepts.Stone;
import es.upm.emse.absd.ontology.concepts.StorageCapacity;
import es.upm.emse.absd.ontology.concepts.Wood;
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

import javax.swing.*;

import static es.upm.emse.absd.Utils.ANSI_CYAN;
import static es.upm.emse.absd.Utils.ANSI_GREEN;

@Log
public class TribeAccountant extends Agent {

    private final Codec codec = new SLCodec();
    private final Ontology ontology = OntologyWOA.getInstance();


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

        log.info(ANSI_CYAN + "initialStorage: " + initialStorage);
        log.info(ANSI_CYAN + "initialStone: " + initialStone);
        log.info(ANSI_CYAN + "initialGold: " + initialGold);
        log.info(ANSI_CYAN + "initialWood: " + initialWood);

        registerInYellowPages();
        getContentManager().registerLanguage(codec);
        getContentManager().registerOntology(ontology);

        addBehaviour(new OneShotBehaviour() {
            @Override
            public void action() {
                sendResourcesToTribeController("TribeController");
            }
        });
    }

    private void registerInYellowPages() {
        // Register the service
        if (Utils.register(this, "TribeAccountantService")) {
            log.info("Tribe Accountant service registered in Yellow Pages.");
        } else {
            log.severe("Failed to register Tribe Accountant service in Yellow Pages.");
        }
    }

    private void createTribeRecord(String tribeName) {
        TribeResources resources = new TribeResources(initialGold, initialWood, initialStone, initialStorage);
        tribeResourcesMap.put(tribeName, resources);

        CyclicBehaviour EoM = new CyclicBehaviour() {
            public void action() {
                MessageTemplate mtm = MessageTemplate.and(
                        MessageTemplate.MatchPerformative(ACLMessage.SUBSCRIBE),
                        MessageTemplate.MatchSender(new AID("RegistrationManager", AID.ISLOCALNAME))  // Match the ontology set in the accountant
                );
                ACLMessage msg = blockingReceive(mtm);
                if (msg != null) {
                    log.info(ANSI_GREEN + this.getAgent().getLocalName() + " received end of match notification");
                }
            }
        };
    }

    private void sendResourcesToTribeController(String tribeName) {
        log.info("Preparing to send resources to " + tribeName + "...");

        ACLMessage msg = new ACLMessage(ACLMessage.INFORM);
        AID tribeControllerAID = new AID(tribeName, AID.ISLOCALNAME);
        msg.addReceiver(tribeControllerAID);
        msg.setLanguage(codec.getName());
        msg.setOntology(OntologyWOA.INFORM_INITIAL_PHASE);  // Use ontology constant

        // Create ontology objects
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
            Action informActionWrapper = new Action(tribeControllerAID, informAction);
            getContentManager().fillContent(msg, informActionWrapper);  // Wrap with the correct action instance

            send(msg);
            log.info("Sent initial resources to " + tribeName);
        } catch (Codec.CodecException | OntologyException e) {
            log.severe("Failed to encode message: " + e.getMessage());
        }

    }

}
