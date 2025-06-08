package es.upm.emse.absd.team2.agents.platform;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.concepts.Coordinate;
import es.upm.emse.absd.team2.Team2Utils;
import es.upm.emse.absd.team2.helpers.PhaseSubscriptionHelper;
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
import jade.core.behaviours.WakerBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import lombok.Data;
import lombok.extern.java.Log;
import es.upm.emse.absd.team2.agents.platform.behaviours.resourcemanager.ResourceExtractionReport;

import java.io.IOException;
import java.util.*;

import static es.upm.emse.absd.Utils.*;


/**
 * Responsible for handling Resource Exploitation Process <p>
 * Asks {@link MapManager} for content of a cell, based on that, decides if conditions for exploitation are met <p>
 * After Exploitation: INFORM to {@link TribeAccountant}, {@link MapManager} and {@link UnitManager}
 */
@Log
public class ResourceManager extends Agent {
    private static final String LOG_PREFIX = ANSI_MAGENTA + "ResourceManager: "; //TODO change color

    private final Codec codec = new SLCodec();
    private final Ontology ontologyWOA = OntologyWOA.getInstance();
    private final Ontology ontologyTeam2 = OntologyTeam2.getInstance();
    private long matchPhaseEndTime = Long.MAX_VALUE;
    private int currentPhase = 0;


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

        PhaseSubscriptionHelper.subscribeToPhaseManager(
                this,
                ontologyWOA,
                codec,
                LOG_PREFIX,
                phase -> {
                    currentPhase = phase;
                    if (phase == 1) {
                        // Match phase begins
                        int matchDuration = Integer.parseInt(Utils.getConfigProperty("duration_match"));
                        matchPhaseEndTime = System.currentTimeMillis() + Team2Utils.convertToMs(matchDuration);
                        log.info(LOG_PREFIX + "Match phase started");
                        addBehaviour(new HandleResourceRequest());
                    } else if (phase == 2) {
                        // Match phase ends
                        matchPhaseEndTime = 0;
                        log.info(LOG_PREFIX + "Match phase ended.");
                    }
                }
        );


    }

    private void registerInYellowPages() {
        if (Utils.register(this, RESOURCE_MANAGER)) {
            log.info("Resource Manager service registered in Yellow Pages.");
        } else {
            log.severe("Failed to register Resource Manager service in Yellow Pages.");
        }
    }

    private class HandleResourceRequest extends CyclicBehaviour {

        private int getExtractionDuration(String resourceType) {
            if (resourceType.equals("Ore") || resourceType.equals("Gold")) {
                return Integer.parseInt(Utils.getConfigProperty("duration_extraction_ore"));
            } else if (resourceType.equals("Forest")) {
                return Integer.parseInt(Utils.getConfigProperty("duration_extraction_wood"));
            } else {
                // No extraction needed for ground or empty cells
                return 0;
            }
        }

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
                log.info(LOG_PREFIX + "Received resource response from " + msg.getSender().getLocalName());
                try {
                    ContentElement content = getContentManager().extractContent(msg);
                    AID unitManager = msg.getSender();


                    if (content instanceof Action action && action.getAction() instanceof ResourceRequest request) {
                        Coordinate coordinate = request.getPosition();

                        // Fetch resource info, either from map manager or cached info
                        var resourceInformation = reservedResources.getOrDefault(coordinate, askMapManagerForResourceAmount(coordinate));

                        if (resourceInformation != null && resourceInformation.getResourceType().equals("Ground")) {
                            // Empty Cell (no resource)
                            log.info(LOG_PREFIX + "Cell at " + coordinate + " has no resource.");
                            //TODO(Leon?): It should send a message back here
                        } else if (resourceInformation != null &&
                                (resourceInformation.getResourceType().equals("Ore") || resourceInformation.getResourceType().equals("Forest"))) {

                            // Check if resources are already reserved
                            if (resourceInformation.getReservedAmount() + 10 > resourceInformation.getInitialAmount()) {
                                log.warning(LOG_PREFIX + "Not enough resource available to reserve 10 units at " + coordinate);
                                return;
                            }
                            else {
                                // Reserve resource for unit
                                AID requestingUnit = request.getUnit();

                                if (requestingUnit == null) {
                                    log.severe(LOG_PREFIX + "No unit specified in resource request.");
                                    return;
                                }

                                resourceInformation.getReserved().add(requestingUnit);
                                resourceInformation.setReservedAmount(resourceInformation.getReservedAmount() + 10);


                                // Determine extraction duration
                                int extractionDurationGameHours = getExtractionDuration(resourceInformation.getResourceType());

                                if (extractionDurationGameHours == 0) {
                                    log.info(LOG_PREFIX + "No extractable resource found (plain ground). Skipping extraction.");
                                    return;
                                }

                                int extractionDurationMs = Team2Utils.convertToMs(extractionDurationGameHours);

                                myAgent.addBehaviour(new WakerBehaviour(myAgent, extractionDurationMs) {
                                    protected void onWake() {
                                        long now = System.currentTimeMillis();

                                        if (now > matchPhaseEndTime) {
                                            log.warning(LOG_PREFIX + "Extraction failed, match phase ended before completion.");
                                            resourceInformation.getReserved().remove(requestingUnit);

                                            ACLMessage refuse = new ACLMessage(ACLMessage.REFUSE);
                                            refuse.addReceiver(unitManager);
                                            refuse.setLanguage(codec.getName());
                                            refuse.setOntology(ontologyTeam2.getName());
                                            refuse.setConversationId("forward-resource-request-to-rm");

                                            send(refuse);



                                        } else {
                                            int goldExtracted = 0;
                                            int stoneExtracted = 10;

                                            if (resourceInformation.getResourceType().equals("Ore")) {
                                                goldExtracted = (int) Math.round(10 * resourceInformation.getGoldPercentage() / 100.0);
                                                stoneExtracted = 10 - goldExtracted;
                                                log.info(LOG_PREFIX + "Extraction of 10 Ore successful and yielded " + stoneExtracted + " Stone and " + goldExtracted + " Gold.");
                                            } else {
                                                log.info(LOG_PREFIX + "Extraction of 10 Wood successful.");
                                            }

                                            resourceInformation.setInitialAmount(resourceInformation.getInitialAmount() - 10);
                                            resourceInformation.setReservedAmount(resourceInformation.getReservedAmount() - 10);

                                            resourceInformation.getReserved().remove(requestingUnit);

                                            ACLMessage response = new ACLMessage(ACLMessage.INFORM);
                                            response.addReceiver(unitManager);
                                            response.setLanguage(codec.getName());
                                            response.setOntology(ontologyTeam2.getName());
                                            response.setConversationId("forward-resource-request-to-rm");

                                            send(response);

                                            // Extract tribe name from unit AID
                                            String[] parts = requestingUnit.getLocalName().split("_");
                                            String tribeName = parts.length >= 3 ? parts[1] : "UnknownTribe";


                                            AID[] accountantAgents = Utils.searchDF(myAgent, Utils.TRIBE_ACCOUNTANT);


                                            if (accountantAgents.length > 0) {
                                                ACLMessage accountantMsg = new ACLMessage(ACLMessage.INFORM);
                                                accountantMsg.addReceiver(accountantAgents[0]);  // or broadcast to all if needed
                                                accountantMsg.setConversationId("inform-resource-extraction");

                                                Map<String, Integer> extractedResources = new HashMap<>();

                                                if (resourceInformation.getResourceType().equals("Ore")) {
                                                    if (stoneExtracted > 0)
                                                        extractedResources.put("Stone", stoneExtracted);
                                                    if (goldExtracted > 0)
                                                        extractedResources.put("Gold", goldExtracted);
                                                } else {
                                                    String actualType = resourceInformation.getResourceType().equals("Forest") ? "Wood" : resourceInformation.getResourceType();
                                                    extractedResources.put(actualType, 10);

                                                }

                                                try {
                                                    accountantMsg.setContentObject(new ResourceExtractionReport(tribeName, extractedResources));
                                                    send(accountantMsg);
                                                    log.info(LOG_PREFIX + "Informed TribeAccountant about extraction: " + extractedResources + " by " + tribeName);
                                                } catch (IOException e) {
                                                    log.severe(LOG_PREFIX + "Failed to send resource extraction report: " + e.getMessage());
                                                }
                                            } else {
                                                log.severe(LOG_PREFIX + "No TribeAccountant agent found in DF.");
                                            }

                                            // TODO: Inform TribeAccountant and UnitManager here
                                            //Inform Map manager of depletion of a cell
                                            if (resourceInformation.getInitialAmount() <= 0) {
                                                try {
                                                    ACLMessage depletionMsg = new ACLMessage(ACLMessage.INFORM);
                                                    depletionMsg.addReceiver(new AID("MapManager", AID.ISLOCALNAME));
                                                    depletionMsg.setConversationId("resource-depleted");
                                                    depletionMsg.setLanguage(codec.getName());
                                                    depletionMsg.setOntology(ontologyTeam2.getName());

                                                    // Just send the coordinate of the depleted cell
                                                    getContentManager().fillContent(depletionMsg, new Action(getAID(), coordinate));
                                                    send(depletionMsg);

                                                    log.info(LOG_PREFIX + "Informed MapManager that resource at " + coordinate + " is depleted.");
                                                } catch (Exception e) {
                                                    log.severe(LOG_PREFIX + "Failed to inform MapManager about resource depletion: " + e.getMessage());
                                                    e.printStackTrace();
                                                }
                                            }

                                        }
                                    }
                                });
                            }
                        }
                        else if (resourceInformation != null && resourceInformation.getResourceType().equals("Ground")) {
                            //TODO (Tom) is FAILURE correct here?
                            ACLMessage refuse = new ACLMessage(ACLMessage.FAILURE);
                            refuse.addReceiver(unitManager);
                            refuse.setLanguage(codec.getName());
                            refuse.setOntology(ontologyTeam2.getName());
                            refuse.setConversationId("forward-resource-request-to-rm");

                            send(refuse);
                        }
                    }
                } catch (Exception e) {
                    log.severe(LOG_PREFIX + "Error processing resource request: " + e.getMessage());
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
                int goldPercentage = (content.length > 2) ? (Integer) content[2] : 0;


                log.info(LOG_PREFIX + "Received response from MapManager: amount=" + amount + ", type=" + type);

                ReservedResourceBundle result = new ReservedResourceBundle(amount, type, goldPercentage);

                reservedResources.put(coordinate, result);
                return result;
            } else {
                log.warning(LOG_PREFIX + "No valid response from MapManager for cell: " + coordinate);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return new ReservedResourceBundle(0, "", 0); // Assume empty cell as fallback
    }


    @Data
    private class ReservedResourceBundle {
        private int initialAmount;
        private int reservedAmount = 0; // tracks total reserved quantity

        /**
         * TODO change ResourceType to ENUM, also in {@link es.upm.emse.absd.team2.HexGrid.Hex}
         */
        private String resourceType;
        private int goldPercentage = 0;
        private Set<AID> reserved;


        public ReservedResourceBundle(int initialAmount, String resourceType, int goldPercentage) {
            this.initialAmount = initialAmount;
            this.resourceType = allocateResource(resourceType);
            this.goldPercentage = goldPercentage;
            reserved = new HashSet<>();
        }

        private String allocateResource(String resourceType) {
            //TODO is Ground correct here?
            if (resourceType.equals("Ore") || resourceType.equals("Forest") || resourceType.equals("Ground") || resourceType.isEmpty()) {
                return resourceType;
            }
            else {
                throw new IllegalArgumentException("ResourceType " + resourceType + " not supported.");
            }
        }

    }
    public int getCurrentPhase() {
        return currentPhase;
    }
}
