package es.upm.emse.absd.team2.agents.platform;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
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

import static es.upm.emse.absd.Utils.ANSI_YELLOW;

@Log
public class UnitManager extends Agent {
    private static final String LOG_PREFIX = ANSI_YELLOW + "UnitManager: ";

    private final Codec codec = new SLCodec();
    private final Ontology ontology = OntologyWOA.getInstance();
    private final Ontology ontologyTeam2 = OntologyTeam2.getInstance();

    @Override
    protected void setup() {
        registerInYellowPages();

        getContentManager().registerLanguage(codec);
        getContentManager().registerOntology(ontology);
        getContentManager().registerOntology(ontologyTeam2);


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



//    private void createUnitForTribe(Coordinate initialLocation) {
//        // Create the unit and assign it to the tribe (this logic should be implemented here)
//        // For example, creating a new unit object and setting its properties like position.
//
//        // Now, inform the tribe about the assigned unit and its position
//        ACLMessage assignUnitMessage = new ACLMessage(ACLMessage.INFORM);
//        assignUnitMessage.addReceiver(tribeControllerAID);
//
//        // Create AssignNewUnit action and fill it with the unit's AID
//        AssignNewUnit assignNewUnit = new AssignNewUnit();
//        // You would create an AID for the unit here. Assuming it's based on tribeName for simplicity.
//        String unitName = "UnitFor" + tribeName + "_" + System.currentTimeMillis(); // Ensure unique unit names
//        assignNewUnit.setUnitID(new AID(unitName, AID.ISLOCALNAME));
//
//        try {
//            // Create Action with the unitID and fill the ACLMessage
//            Action action = new Action(tribeControllerAID, assignNewUnit);
//            getContentManager().fillContent(assignUnitMessage, action); // Encode the action into the message
//            send(assignUnitMessage); // Send the message to the tribe controller
//
//            log.info("Assigned new unit with ID " + unitName + " to tribe: " + tribeName);
//        } catch (Codec.CodecException | OntologyException e) {
//            log.severe("Failed to assign unit to tribe: " + tribeName + ", Error: " + e.getMessage());
//        }
//
//    }
}