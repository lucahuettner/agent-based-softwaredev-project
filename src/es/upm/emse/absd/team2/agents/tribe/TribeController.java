package es.upm.emse.absd.team2.agents.tribe;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.actions.DistributeMap;
import es.upm.emse.absd.ontology.actions.InformInitialResources;
import es.upm.emse.absd.ontology.actions.InformNewBuilding;
import es.upm.emse.absd.ontology.actions.Register;
import es.upm.emse.absd.ontology.concepts.*;
import es.upm.emse.absd.team2.helpers.PhaseSubscriptionHelper;
import jade.content.ContentElement;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.OntologyException;
import jade.content.onto.basic.Action;
import jade.core.AID;
import jade.core.Agent;
import lombok.extern.java.Log;
import jade.lang.acl.ACLMessage;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.MessageTemplate;

import static es.upm.emse.absd.Utils.*;

@Log
public class TribeController extends Agent {
    private static final String LOG_PREFIX = ANSI_ORANGE + "TribeController: ";

    private final Codec codec = new SLCodec();
    private final Ontology ontologyWOA = OntologyWOA.getInstance();

    private String tribeName;
    private int currentPhase = 0;
    private Coordinate position;

    AID tribeAccountant;

    @Override
    protected void setup() {
        tribeName = this.getLocalName();
        log.info(LOG_PREFIX+ tribeName + " started.");

        getContentManager().registerLanguage(codec);
        getContentManager().registerOntology(ontologyWOA);

        PhaseSubscriptionHelper.subscribeToPhaseManager(
                this,
                ontologyWOA,
                codec,
                LOG_PREFIX,
                this::onPhaseChanged
        );

        // Register itself at the RegistrationManager
        AID regManager = sendRegisterRequest();
        addBehaviour(new ReceiveRegistrationResponse(regManager));

        AID[] accountants = searchDF(this, TRIBE_ACCOUNTANT);
        if (accountants != null && accountants.length > 0) {
            tribeAccountant = accountants[0];
            log.info(LOG_PREFIX + "TribeAccountant found: " + tribeAccountant.getLocalName());
        } else {
            log.warning(LOG_PREFIX + "No TribeAccountant found in Yellow Pages.");
        }

        addBehaviour(new ReceiveResourcesBehaviour());
        addBehaviour(new ReceiveNewCellInformation());
        addBehaviour(new ReceiveMapDimensionInform());
        addBehaviour(new HandleNewBuildingInformBehaviour());



    }

    @Override
    protected void takeDown() {
        super.takeDown();
        log.info(LOG_PREFIX + tribeName + " is leaving the system.");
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

    private AID sendRegisterRequest() {
        AID[] registrationManagers = searchDF(this, REGISTRATION_MANAGER);

        if (registrationManagers != null && registrationManagers.length > 0) {
            log.info(LOG_PREFIX + "RegistrationManager found.");
            AID regManager = registrationManagers[0];

            Register register = new Register();

            ACLMessage msg = new ACLMessage(ACLMessage.REQUEST);
            msg.addReceiver(regManager);
            msg.setLanguage(codec.getName());
            msg.setOntology(ontologyWOA.getName());

            try {
                getContentManager().fillContent(msg, new Action(regManager, register));
                send(msg);
                log.info(LOG_PREFIX+ tribeName + " sent register request.");
            } catch (Exception e) {
                e.printStackTrace();
            }
            return regManager;
        } else {
            log.severe(LOG_PREFIX + "Tribe Controller did not find any registration manager.");
        }
        return null;
    }


    private class ReceiveRegistrationResponse extends CyclicBehaviour {
        AID regManager = null;

        public ReceiveRegistrationResponse(AID regManager) {
            this.regManager = regManager;
        }

        @Override
        public void action() {
            MessageTemplate template = MessageTemplate.and(
                    MessageTemplate.MatchOntology(ontologyWOA.getName()),
                    MessageTemplate.MatchSender(regManager)
            );

            ACLMessage reply = receive(template);

            if (reply != null) {
                int perf = reply.getPerformative();
                switch (perf) {
                    case ACLMessage.AGREE:
                        log.info(LOG_PREFIX + "Registration agreed by " + reply.getSender().getLocalName());
                        break;
                    case ACLMessage.REFUSE:
                        log.warning(LOG_PREFIX + "Registration refused: " + reply.getContent());
                        doDelete();
                        break;
                    case ACLMessage.FAILURE:
                        log.warning(LOG_PREFIX + "Registration failed: " + reply.getContent());
                        doDelete();
                        break;
                    case ACLMessage.NOT_UNDERSTOOD:
                        log.warning(LOG_PREFIX + "Registration not understood by " + reply.getSender().getLocalName());
                        doDelete();
                        break;
                    case ACLMessage.INFORM:
                        log.info(LOG_PREFIX + "Registration successful: " + reply.getContent());
                        break;
                    default:
                        log.info(LOG_PREFIX + "Received unexpected response: " + reply);
                        doDelete();
                        break;
                }
            } else {
                block();
            }
        }
    }

    private class ReceiveResourcesBehaviour extends CyclicBehaviour {
        @Override
        public void action() {
            if (tribeAccountant == null) {
                log.warning(LOG_PREFIX + "TribeAccountant not yet set. Blocking...");
                block();
                return;
            }

            MessageTemplate mt = MessageTemplate.and(
                    MessageTemplate.and(
                            MessageTemplate.MatchPerformative(ACLMessage.INFORM),
                            MessageTemplate.MatchOntology(ontologyWOA.getName())
                    ),
                    MessageTemplate.and(
                            MessageTemplate.MatchSender(tribeAccountant),
                            MessageTemplate.MatchConversationId(INITIAL_RESOURCES_INFORM)
                    )
            );

            ACLMessage msg = myAgent.receive(mt);  // Nicht blockierend

            if (msg != null) {
                try {
                    Action act = (Action) getContentManager().extractContent(msg);
                    InformInitialResources informAction = (InformInitialResources) act.getAction();

                    Wood wood = informAction.getWood();
                    Gold gold = informAction.getGold();
                    Stone stone = informAction.getStone();
                    StorageCapacity storage = informAction.getStorageCapacity();

                    log.info(LOG_PREFIX + "Received initial resources: Gold=" + gold.getAmountG() +
                            ", Wood=" + wood.getAmountW() +
                            ", Stone=" + stone.getAmountS() +
                            ", Storage=" + storage.getSize());

                } catch (OntologyException | Codec.CodecException e) {
                    log.severe(LOG_PREFIX + "Failed to extract content: " + e.getMessage());
                }
            } else {
                block();  // Warten auf nächste passende Nachricht
            }
        }
    }
    private class ReceiveNewCellInformation extends CyclicBehaviour {
        @Override
        public void action() {
            MessageTemplate mt = MessageTemplate.and(
                    MessageTemplate.MatchConversationId("inform-new-cell-visibility"),
                    MessageTemplate.MatchPerformative(ACLMessage.INFORM)
            );

            ACLMessage msg = receive(mt);
            if (msg != null) {
                try {
                    Object[] content = (Object[]) msg.getContentObject();
                    Coordinate coord = (Coordinate) content[0];
                    String resource = (String) content[1];
                    int amount = (Integer) content[2];
                    int gold = (Integer) content[3];

                    log.info(LOG_PREFIX + "New cell discovered at (" + coord.getXValue() + ", " + coord.getYValue() +
                            ") -> Resource: " + resource + ", Amount: " + amount + ", Gold: " + gold + "%");

                    // You may also update a GUI or internal map structure here
                } catch (Exception e) {
                    log.severe(LOG_PREFIX + "Failed to process new cell info: " + e.getMessage());
                }
            } else {
                block();
            }
        }
    }

    private class ReceiveMapDimensionInform extends CyclicBehaviour {
        MessageTemplate mt = MessageTemplate.and(
                MessageTemplate.MatchConversationId(DISTRIBUTE_MAP_INFORM),
                MessageTemplate.MatchPerformative(ACLMessage.INFORM)
        );

        @Override
        public void action() {
            ACLMessage msg = receive(mt);
            if (msg != null) {
                try {
                    ContentElement ce = getContentManager().extractContent(msg);
                    if (ce instanceof Action action && action.getAction() instanceof DistributeMap dm) {
                        Coordinate coord = dm.getMapSize();
                        int mapWidth = coord.getXValue();
                        int mapHeight = coord.getYValue();
                        log.info("Received map dimensions: " + mapWidth + "x" + mapHeight);
                    }
                } catch (Exception e) {
                    log.severe("Error processing map dimensions: " + e.getMessage());
                }
            } else {
                block();
            }
        }
    }

    private class HandleNewBuildingInformBehaviour extends CyclicBehaviour {
        @Override
        public void action() {
            MessageTemplate mt = MessageTemplate.and(
                    MessageTemplate.MatchConversationId("inform-new-building"),
                    MessageTemplate.MatchPerformative(ACLMessage.INFORM)
            );

            ACLMessage msg = receive(mt);

            if (msg != null) {
                try {
                    ContentElement ce = getContentManager().extractContent(msg);
                    if (ce instanceof Action act &&
                            act.getAction() instanceof InformNewBuilding informNewBuilding) {

                        Building building = informNewBuilding.getBuilding();
                        Cell cell = informNewBuilding.getCell();

                        String buildingType = building.getType();
                        Coordinate position = cell.getCoord();

                        log.info(LOG_PREFIX + "New building constructed: " + buildingType +
                                " at (" + position.getXValue() + ", " + position.getYValue() + ")");
                    }
                } catch (Exception e) {
                    log.severe(LOG_PREFIX + "Failed to process new building inform: " + e.getMessage());
                    e.printStackTrace();
                }
            } else {
                block();
            }
        }
    }

}
