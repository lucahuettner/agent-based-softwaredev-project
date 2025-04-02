package es.upm.emse.absd.team2.agents.platform;

import es.upm.emse.absd.Utils;
import jade.core.Agent;
import lombok.extern.java.Log;

import java.util.HashMap;
import java.util.Map;

import jade.core.AID;
import jade.lang.acl.ACLMessage;

import static es.upm.emse.absd.Utils.ANSI_CYAN;

@Log
public class TribeAccountant extends Agent {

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
        sendResourcesToTribeController("TribeController");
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

    }

    private void sendResourcesToTribeController(String tribeName) {
        log.info("Sending message to " + tribeName + "...");
        ACLMessage msg = new ACLMessage(ACLMessage.INFORM);
        AID tribeControllerAID = new AID("TribeController", AID.ISLOCALNAME);
        msg.addReceiver(tribeControllerAID);  // Send to the tribe controller

        // Include the storage capacity in the same message as other resources
        msg.setContent(tribeName + ";" + initialGold + ";" + initialWood + ";" + initialStone + ";" + initialStorage);
        msg.setOntology("InformInitialResources");  // Use the InformInitialResources ontology
        send(msg);  // Send the message
        log.info("Sent initial resources to " + tribeName + ": Gold=" + initialGold + ", Wood=" + initialWood + ", Stone=" + initialStone + ", Storage=" + initialStorage);
    }

}
