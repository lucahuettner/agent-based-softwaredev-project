package es.upm.emse.absd.team2.agents.platform;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.actions.AssignNewUnit;
import es.upm.emse.absd.ontology.concepts.Coordinate;
import es.upm.emse.absd.team2.ontology.OntologyTeam2;
import es.upm.emse.absd.team2.ontology.actions.RequestUnitDimensions;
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
import lombok.extern.java.Log;

import java.util.HashMap;
import java.util.Map;
import static es.upm.emse.absd.Utils.ANSI_YELLOW;

@Log
public class UnitManager extends Agent {
    private final Codec codec = new SLCodec();
    private final Ontology ontology = OntologyWOA.getInstance();

    private static final String LOG_PREFIX = Utils.ANSI_YELLOW + "UnitManager: ";

    // Store pending tribes until location received
    private final Map<String, AID> pendingTribes = new HashMap<>();

    private final Ontology ontologyTeam2 = OntologyTeam2.getInstance();

    @Override
    protected void setup() {
        registerInYellowPages();

        getContentManager().registerLanguage(codec);
        getContentManager().registerOntology(ontology);
        getContentManager().registerOntology(ontologyTeam2);

        //TODO merge both behaviors
        addBehaviour(new UnitManagerBehaviour());

        // Wait for new tribe registration message
        addBehaviour(new CyclicBehaviour() {
            @Override
            public void action() {
                MessageTemplate mt = MessageTemplate.and(
                        MessageTemplate.MatchOntology(OntologyTeam2.getInstance().getName()),
                        MessageTemplate.MatchConversationId("provide-for-unit-manager-registration")
                );
                ACLMessage msg = blockingReceive(mt);
                if (msg != null) {
                    // Extract information from the message (Tribe name and Controller AID)
                    if (msg.getContent().contains("TribeName")) {
                        String content = msg.getContent();
                        String[] parts = content.split(",");
                        String tribeName = parts[0].split(":")[1].trim();  // Extract tribe name
                        String tribeControllerAIDName = parts[1].split(":")[1].trim();
                        AID tribeControllerAID = new AID(tribeControllerAIDName, AID.ISLOCALNAME);

                        log.info(LOG_PREFIX + "Received tribe info: " + tribeName + " from " + tribeControllerAID.getLocalName());

                        // Now, ask the Map Manager for an initial location
                        requestInitialLocation(tribeName, tribeControllerAID);

                        // TODO implement receiving of Map Manager position allocation msg
                        // --> ACLMessage allocatedPositionMsg = blockingReceive(mt);

                    } else if (msg.getContent().startsWith("InitialLocation")) {
                        // Handle the response from MapManager
                        Coordinate initialLocation = parseCoordinates(msg.getContent());
                        log.info(LOG_PREFIX + "Received initial location: " + initialLocation);

                        // Create unit for the tribe
                        //createUnitForTribe(tribeName, tribeControllerAID, initialLocation);
                    }
                }
            }
        });
    }
    private class UnitManagerBehaviour extends CyclicBehaviour {
        @Override
        public void action() {
            ACLMessage msg = receive();
            if (msg == null) {
                block();
                return;
            }

            try {
                if (msg.getPerformative() == ACLMessage.INFORM && msg.getContent() != null) {
                    if (msg.getContent().contains("TribeName")) {
                        // Handle tribe info from RegistrationManager
                        handleTribeInfo(msg);
                    } else if (msg.getContent().startsWith("InitialLocation")) {
                        // Handle initial location from MapManager
                        handleInitialLocation(msg);
                    }
                }
            } catch (Exception e) {
                log.severe(LOG_PREFIX + "Error handling message: " + e.getMessage());
                e.printStackTrace();
            }
        }

        private void handleTribeInfo(ACLMessage msg) {
            String content = msg.getContent();
            String[] parts = content.split(",");
            String tribeName = parts[0].split(":")[1].trim();
            String tribeControllerName = parts[1].split(":")[1].trim();
            AID tribeControllerAID = new AID(tribeControllerName, AID.ISLOCALNAME);

            pendingTribes.put(tribeName, tribeControllerAID);
            log.info(LOG_PREFIX + "Received new tribe: " + tribeName);

            // Ask MapManager for initial location
            ACLMessage request = new ACLMessage(ACLMessage.REQUEST);
            request.addReceiver(new AID("MapManager", AID.ISLOCALNAME));
            request.setLanguage(codec.getName());
            request.setOntology(ontology.getName());
            request.setConversationId("request-initial-location");

            request.setContent("RequestInitialLocation: " + tribeName); // simple string message
            send(request);
            log.info(LOG_PREFIX + "Requested initial location for: " + tribeName);
        }

        private void handleInitialLocation(ACLMessage msg) {
            // Format: "InitialLocation: x,y"
            String content = msg.getContent().split(":")[1].trim();
            String[] coords = content.split(",");
            int x = Integer.parseInt(coords[0].trim());
            int y = Integer.parseInt(coords[1].trim());

            Coordinate coordinate = new Coordinate();
            coordinate.setXValue(x);
            coordinate.setYValue(y);

            // Extract tribe name from conversation ID
            String tribeName = msg.getConversationId().replace("allocate-location-", "");
            AID tribeControllerAID = pendingTribes.get(tribeName);

            if (tribeControllerAID != null) {
                log.info(LOG_PREFIX + "Received location for tribe: " + tribeName + " -> (" + x + "," + y + ")");
                createUnits(tribeName, tribeControllerAID, coordinate);
                pendingTribes.remove(tribeName); // Done with this tribe
            } else {
                log.warning(LOG_PREFIX + "No matching tribe found for initial location");
            }
        }

        private void createUnits(String tribeName, AID tribeControllerAID, Coordinate baseLocation) {
            for (int i = 1; i <= 3; i++) {
                String unitName = tribeName + "_unit" + i;
                AID unitAID = new AID(unitName, AID.ISLOCALNAME);

                AssignNewUnit assignNewUnit = new AssignNewUnit();
                assignNewUnit.setUnitID(unitAID);

                ACLMessage informMsg = new ACLMessage(ACLMessage.INFORM);
                informMsg.addReceiver(tribeControllerAID);
                informMsg.setLanguage(codec.getName());
                informMsg.setOntology(ontology.getName());

                try {
                    getContentManager().fillContent(informMsg, new Action(tribeControllerAID, assignNewUnit));
                    send(informMsg);
                    log.info(LOG_PREFIX + "Created and assigned unit " + unitName + " to tribe " + tribeName);
                } catch (Exception e) {
                    log.severe(LOG_PREFIX + "Failed to inform tribe of new unit: " + e.getMessage());
                }
            }
        }
    }


    private void registerInYellowPages() {
        if (Utils.register(this, "UnitManager")) {
            log.info(LOG_PREFIX + "service registered in Yellow Pages.");
        } else {
            log.severe(LOG_PREFIX + "Failed to register service in Yellow Pages.");
        }
    }

    private void requestInitialLocation(String tribeName, AID tribeControllerAID) {
        AID[] mapManagers = Utils.searchDF(this, "MapManager");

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
//            AllocateUnit allocate = new AllocateUnit();
//            allocate.setInitialPosition(new Coordinate());

                getContentManager().fillContent(request,new Action(mapManager, dimensionRequest));
                send(request);
                log.info(LOG_PREFIX + "Requested initial location for tribe: " + tribeName);
            } catch (Codec.CodecException | OntologyException e) {
                e.printStackTrace();
            }
        }


    }

    private void createUnits(String tribeName, AID tribeControllerAID, Coordinate baseLocation) {
        for (int i = 1; i <= 3; i++) {
            String unitName = tribeName + "_unit" + i;
            AID unitAID = new AID(unitName, AID.ISLOCALNAME);

            AssignNewUnit assignNewUnit = new AssignNewUnit();
            assignNewUnit.setUnitID(unitAID);

            ACLMessage informMsg = new ACLMessage(ACLMessage.INFORM);
            informMsg.addReceiver(tribeControllerAID);
            informMsg.setLanguage(codec.getName());
            informMsg.setOntology(ontology.getName());

            try {
                getContentManager().fillContent(informMsg, new Action(tribeControllerAID, assignNewUnit));
                send(informMsg);
                log.info(LOG_PREFIX + "Created and assigned unit " + unitName + " to tribe " + tribeName);
            } catch (Exception e) {
                log.severe(LOG_PREFIX + "Failed to inform tribe of new unit: " + e.getMessage());
            }
        }
    }

    private Coordinate parseCoordinates(String content) {
        // Assuming the content has coordinates in the format "InitialLocation: xValue,yValue"
        String[] parts = content.split(":")[1].trim().split(",");
        int xValue = Integer.parseInt(parts[0].trim()); // Parse x value
        int yValue = Integer.parseInt(parts[1].trim()); // Parse y value

        // Create the Coordinate object and use the setter methods
        Coordinate coordinate = new Coordinate();
        coordinate.setXValue(xValue);
        coordinate.setYValue(yValue);

        return coordinate; // Return the Coordinate object
    }

}