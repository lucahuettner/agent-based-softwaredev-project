package es.upm.emse.absd.team2.agents.tribe;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.actions.AllocateUnit;
import es.upm.emse.absd.ontology.actions.ChangePhase;
import es.upm.emse.absd.ontology.actions.Move;
import es.upm.emse.absd.ontology.concepts.Direction;
import es.upm.emse.absd.team2.agents.tribe.behaviours.MoveBehaviour;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.basic.Action;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.domain.FIPANames;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.proto.SubscriptionInitiator;
import lombok.extern.java.Log;

@Log
public class UnitController extends Agent {
    private String LOG_PREFIX;
    private final Codec codec = new SLCodec();
    private final Ontology ontologyWOA = OntologyWOA.getInstance();
    private String tribeName = "Unknown";
    private AID unitManager;

    @Override
    protected void setup() {
        LOG_PREFIX = Utils.ANSI_ORANGE + this.getLocalName() + ": ";

        Object[] args = getArguments();
        if (args != null && args.length > 0 && args[0] instanceof String) {
            tribeName = (String) args[0];
        }

        getContentManager().registerLanguage(new SLCodec());
        getContentManager().registerOntology(OntologyWOA.getInstance());

        registerInYellowPages(tribeName);
        unitManager = searchUnitManager();

        addBehaviour(new HandleAllocationMessages());

        AID phaManager = sendPhaseChangeRequest();
        addBehaviour(new ReceivePhaseChangeResponse(phaManager));

        log.info(LOG_PREFIX + "UnitController for tribe " + tribeName + " is ready.");
        sendMoveRequest(1);
    }


    private void registerInYellowPages(String tribeName) {
        String serviceName = "UnitController_" + tribeName;
        if (Utils.register(this, serviceName)) {
            log.info(LOG_PREFIX + "Service registered in Yellow Pages as: " + serviceName);
        } else {
            log.severe(LOG_PREFIX + "Failed to register service in Yellow Pages.");
        }
    }

    private AID searchUnitManager() {
        AID[] managers = Utils.searchDF(this, Utils.UNIT_MANAGER);
        if (managers != null && managers.length > 0) {
            log.info(LOG_PREFIX + "Unit Manager found: " + managers[0].getLocalName());
            return managers[0];
        } else {
            log.severe(LOG_PREFIX + "No Unit Manager found.");
            return null;
        }
    }

    private AID sendPhaseChangeRequest() {
        AID[] phaseManagers = Utils.searchDF(this, Utils.PHASE_MANAGER);

        if (phaseManagers != null && phaseManagers.length > 0) {
            log.info(LOG_PREFIX + "PhaseManager found.");
            AID phaManager = phaseManagers[0];

            ChangePhase changephase = new ChangePhase();

            ACLMessage subscribe = new ACLMessage(ACLMessage.SUBSCRIBE);
            subscribe.addReceiver(phaManager);
            subscribe.setLanguage(codec.getName());
            subscribe.setOntology(ontologyWOA.getName());
            subscribe.setProtocol(FIPANames.InteractionProtocol.FIPA_SUBSCRIBE);

            addBehaviour(new SubscriptionInitiator(this, subscribe) {
                protected void handleInform(ACLMessage inform) {
                    System.out.println("[" + getLocalName() + "] Received notification: " + inform.getContent());
                }

                protected void handleRefuse(ACLMessage refuse) {
                    System.out.println("Subscription refused by " + refuse.getSender().getLocalName());
                }

                protected void handleFailure(ACLMessage failure) {
                    System.out.println("Subscription failed: " + failure.getSender().getLocalName());
                }
            });

            try {
                getContentManager().fillContent(subscribe, new Action(phaManager, changephase));
                send(subscribe);
                log.info(LOG_PREFIX+ tribeName + " sent phase change request.");
            } catch (Exception e) {
                e.printStackTrace();
            }
            return phaManager;
        } else {
            log.severe(LOG_PREFIX + "UnitController did not find the phase manager.");
        }
        return null;
    }

    private void sendMoveRequest(int direction) {
        try {
            //Build the Move action
            Move move = new Move();
            Direction dir = new Direction();
            dir.setDir(direction);
            move.setDest(dir);

            //Create the REQUEST message
            ACLMessage request = new ACLMessage(ACLMessage.REQUEST);
            request.addReceiver(unitManager); // stored AID of UnitManager
            request.setOntology(ontologyWOA.getName());
            request.setLanguage(codec.getName());
            request.setConversationId("move-" + System.currentTimeMillis()); // unique conversation ID
            getContentManager().fillContent(request, new Action(unitManager, move));

            //Add behavior to send the request and handle the response
            addBehaviour(new MoveBehaviour(this, request, LOG_PREFIX));

        } catch (Exception e) {
            log.severe(LOG_PREFIX + "Failed to send move request: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private class ReceivePhaseChangeResponse extends CyclicBehaviour {
        AID phaManager;

        public ReceivePhaseChangeResponse(AID phaManager) {
            this.phaManager = phaManager;
        }

        @Override
        public void action() {
            MessageTemplate template = MessageTemplate.and(
                    MessageTemplate.MatchOntology(ontologyWOA.getName()),
                    MessageTemplate.MatchSender(phaManager)
            );

            ACLMessage reply = receive(template);

            if (reply != null) {
                int perf = reply.getPerformative();
                switch (perf) {
                    case ACLMessage.AGREE:
                        log.info(LOG_PREFIX + "Phase change agreed by " + reply.getSender().getLocalName());
                        break;
                    case ACLMessage.REFUSE:
                        log.warning(LOG_PREFIX + "Phase change refused: " + reply.getContent());
                        doDelete();
                        break;
                    case ACLMessage.NOT_UNDERSTOOD:
                        log.warning(LOG_PREFIX + "Phase change not understood by " + reply.getSender().getLocalName());
                        doDelete();
                        break;
                    case ACLMessage.INFORM:
                        log.info(LOG_PREFIX + "Phase change successful: " + reply.getContent());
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

    private class HandleAllocationMessages extends CyclicBehaviour {
        @Override
        public void action() {
            MessageTemplate mt = MessageTemplate.and(
                    MessageTemplate.MatchPerformative(ACLMessage.INFORM),
                    MessageTemplate.MatchConversationId("allocate-unit")
            );

            ACLMessage msg = myAgent.receive(mt);

            if (msg != null) {
                try {
                    Action action = (Action) getContentManager().extractContent(msg);
                    if (action.getAction() instanceof AllocateUnit) {
                        AllocateUnit allocation = (AllocateUnit) action.getAction();

                        log.info(LOG_PREFIX + "Received allocation for new unit at location: (" +
                                allocation.getInitialPosition().getXValue() + "," +
                                allocation.getInitialPosition().getYValue() + ")");
                        // You can now store or act on this position

                    }
                } catch (Exception e) {
                    log.severe(LOG_PREFIX + "Failed to parse allocation message: " + e.getMessage());
                    e.printStackTrace();
                }
            } else {
                block();
            }
        }
    }
}

