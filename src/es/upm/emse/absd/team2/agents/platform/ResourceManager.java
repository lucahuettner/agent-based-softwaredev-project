package es.upm.emse.absd.team2.agents.platform;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.actions.AllocateUnit;
import es.upm.emse.absd.ontology.concepts.Cell;
import es.upm.emse.absd.ontology.concepts.Coordinate;
import es.upm.emse.absd.team2.ontology.OntologyTeam2;
import es.upm.emse.absd.team2.ontology.actions.ResourceRequest;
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
import lombok.Data;
import lombok.Getter;
import lombok.extern.java.Log;

import java.util.*;

import static es.upm.emse.absd.Utils.*;


/**
 * Responsible for handling Resource Exploitation Process <p>
 * Asks {@link MapManager} for content of a cell, based on that, decides if conditions for exploitation are met <p>
 * After Exploitation: INFORM to {@link TribeAccountant}, {@link MapManager} and {@link UnitManager}
 */
@Log
public class ResourceManager extends Agent {
    private static final String LOG_PREFIX = ANSI_MAGENTA + "RegistrationManager: "; //TODO change color

    private final Codec codec = new SLCodec();
    private final Ontology ontologyWOA = OntologyWOA.getInstance();
    private final Ontology ontologyTeam2 = OntologyTeam2.getInstance();

    /**
     * for every cell that is called to be extracted at some point, this stores its initial resource Amount and
     * units that extracted it
     */
    private Map<Coordinate, ReservedResourceBundle> reservedResources = new HashMap<>();

    @Override
    protected void setup() {
        getContentManager().registerLanguage(codec);
        getContentManager().registerOntology(ontologyWOA);
        getContentManager().registerOntology(ontologyTeam2);

        registerInYellowPages();

        addBehaviour(new HandleResourceRequest());
    }

    private void registerInYellowPages() {
        if (Utils.register(this, RESOURCE_MANAGER)) {
            log.info("Resource Manager service registered in Yellow Pages.");
        } else {
            log.severe("Failed to register Resource Manager service in Yellow Pages.");
        }
    }

    private class HandleResourceRequest extends CyclicBehaviour {

        MessageTemplate mt = MessageTemplate.and(
                MessageTemplate.MatchConversationId("forward-resource-request-to-rm"),
                MessageTemplate.and(
                        MessageTemplate.MatchPerformative(ACLMessage.INFORM),
                        MessageTemplate.MatchOntology(ontologyTeam2.getName())
        ));

        @Override
        public void action() {

            ACLMessage msg = receive(mt);

            if (msg != null) {
                    try {
                        ContentElement content = getContentManager().extractContent(msg);

                        if (content instanceof Action action && action.getAction() instanceof ResourceRequest request) {
                            Coordinate coordinate = request.getPosition();

                            //TODO 2.2.7
                            var resourceInformation = reservedResources.getOrDefault(coordinate, askMapManagerForResourceAmount(coordinate));

                            if (resourceInformation != null && resourceInformation.getResourceType().isEmpty()) {
                                //Empty Cell
                            }
                            else if (resourceInformation.getResourceType().equals("Ore") || resourceInformation.getResourceType().equals("Wood")) {
                                if (resourceInformation.getReserved().size() >= resourceInformation.getInitialAmount()) {
                                    // every resource already reserved for a unit
                                }
                                else {
                                    //reserve resource for unit
                                    //begin timer and start resource extraction process (?)

                                    //TODO 2.2.8 inform UnitManager

                                    //TODO 2.2.9 inform TribeAccountant
                                }
                            }
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
            }

        }
    }

    // TODO 2.2.7
    // Ask MapManager about what type of resource (if any) and initial Amount
    private ReservedResourceBundle askMapManagerForResourceAmount(Coordinate coordinate) {
        try {
            ACLMessage request = new ACLMessage(ACLMessage.REQUEST);
            request.addReceiver(new AID("MapManager", AID.ISLOCALNAME));
            request.setConversationId("request-cell-content");
            request.setReplyWith("req" + System.currentTimeMillis());
            request.setContentObject(coordinate); // Simple Java object
            log.info(LOG_PREFIX + "Sending request to MapManager for cell content at: " + coordinate);

            send(request);

            MessageTemplate mt = MessageTemplate.and(
                    MessageTemplate.MatchConversationId("request-cell-content"),
                    MessageTemplate.MatchInReplyTo(request.getReplyWith())
            );

            ACLMessage reply = blockingReceive(mt, 2000); // 2-second timeout

            if (reply != null && reply.getPerformative() == ACLMessage.INFORM) {
                Object[] content = (Object[]) reply.getContentObject();
                int amount = (Integer) content[0];
                String type = (String) content[1];

                log.info(LOG_PREFIX + "Received response from MapManager: amount=" + amount + ", type=" + type);

                ReservedResourceBundle result = new ReservedResourceBundle(amount, type);
                reservedResources.put(coordinate, result);
                return result;
            } else {
                log.warning(LOG_PREFIX + "No valid response from MapManager for cell: " + coordinate);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return new ReservedResourceBundle(0, ""); // Assume empty cell as fallback
    }


    @Data
    private class ReservedResourceBundle {
        private int initialAmount;
        /**
         * TODO change ResourceType to ENUM, also in {@link es.upm.emse.absd.team2.HexGrid.Hex}
         */
        private String resourceType;
        private Set<AID> reserved;

        public ReservedResourceBundle(int initialAmount, String resourceType) {
            this.initialAmount = initialAmount;
            this.resourceType = allocateResource(resourceType);
            reserved = new HashSet<>();
        }

        private String allocateResource(String resourceType) {
            if (resourceType.equals("Ore") || resourceType.equals("Wood") || resourceType.isEmpty()) {
                return resourceType;
            }
            else {
                throw new IllegalArgumentException("ResourceType " + resourceType + " not supported.");
            }
        }

    }

}
