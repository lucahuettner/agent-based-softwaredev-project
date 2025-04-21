package es.upm.emse.absd.team2.agents.tribe;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.actions.ChangePhase;
import es.upm.emse.absd.ontology.actions.InformInitialResources;
import es.upm.emse.absd.ontology.actions.Register;
import es.upm.emse.absd.ontology.concepts.Gold;
import es.upm.emse.absd.ontology.concepts.Stone;
import es.upm.emse.absd.ontology.concepts.StorageCapacity;
import es.upm.emse.absd.ontology.concepts.Wood;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.OntologyException;
import jade.content.onto.basic.Action;
import jade.core.AID;
import jade.core.Agent;
import jade.domain.FIPANames;
import jade.proto.SubscriptionInitiator;
import lombok.extern.java.Log;
import jade.lang.acl.ACLMessage;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.MessageTemplate;
import jade.core.behaviours.*;

import static es.upm.emse.absd.Utils.*;

@Log
public class TribeController extends Agent {
    private static final String LOG_PREFIX = ANSI_PURPLE + "TribeController: ";

    private final Codec codec = new SLCodec();
    private final Ontology ontology = OntologyWOA.getInstance();

    private String tribeName;

    AID tribeAccountant;

    @Override
    protected void setup() {
        tribeName = this.getLocalName();
        log.info(LOG_PREFIX+ tribeName + " started.");

        getContentManager().registerLanguage(codec);
        getContentManager().registerOntology(ontology);

        // Register itself at the RegistrationManager
        AID regManager = sendRegisterRequest();
        addBehaviour(new ReceiveRegistrationResponse(regManager));

        AID[] accountants = Utils.searchDF(this, "TribeAccountant");
        if (accountants != null && accountants.length > 0) {
            tribeAccountant = accountants[0];
            log.info(LOG_PREFIX + "TribeAccountant found: " + tribeAccountant.getLocalName());
        } else {
            log.warning(LOG_PREFIX + "No TribeAccountant found in Yellow Pages.");
        }

        addBehaviour(new ReceiveResourcesBehaviour());

        /*TODO: Currently this behaviours catch any inform, doesn't matter from which sender. This breaks the Registration
        TODO: Need to fix it by either filtering only for the right informs somehow or only starting after
        */
        //Add behaviour to receive notification about end of registration/match
        //addBehaviour(EoR);
        //addBehaviour(EoM);
        AID phaManager = sendPhaseChangeRequest();
        addBehaviour(new ReceivePhaseChangeResponse(phaManager));
    }

    @Override
    protected void takeDown() {
        super.takeDown();
        log.info(LOG_PREFIX+ tribeName + " is leaving the system.");
    }

    private AID sendRegisterRequest() {
        AID[] registrationManagers = Utils.searchDF(this, "RegistrationManager");

        if (registrationManagers != null && registrationManagers.length > 0) {
            log.info(LOG_PREFIX + "RegistrationManager found.");
            AID regManager = registrationManagers[0];

            Register register = new Register();

            ACLMessage msg = new ACLMessage(ACLMessage.REQUEST);
            msg.addReceiver(regManager);
            msg.setLanguage(codec.getName());
            msg.setOntology(ontology.getName());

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
                    MessageTemplate.MatchOntology(ontology.getName()),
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

    // Phase Change

    private AID sendPhaseChangeRequest() {
        AID[] phaseManagers = Utils.searchDF(this, "PhaseManager");

        if (phaseManagers != null && phaseManagers.length > 0) {
            log.info(LOG_PREFIX + "PhaseManager found.");
            AID phaManager = phaseManagers[0];

            ChangePhase changephase = new ChangePhase();

            ACLMessage subscribe = new ACLMessage(ACLMessage.SUBSCRIBE);
            subscribe.addReceiver(phaManager);
            subscribe.setLanguage(codec.getName());
            subscribe.setOntology(ontology.getName());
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
            log.severe(LOG_PREFIX + "Tribe Controller did not find the phase manager.");
        }
        return null;
    }

    private class ReceivePhaseChangeResponse extends CyclicBehaviour {
        AID phaManager = null;

        public ReceivePhaseChangeResponse(AID phaManager) {
            this.phaManager = phaManager;
        }

        @Override
        public void action() {
            MessageTemplate template = MessageTemplate.and(
                    MessageTemplate.MatchOntology(ontology.getName()),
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
                            MessageTemplate.MatchOntology(ontology.getName())
                    ),
                    MessageTemplate.MatchSender(tribeAccountant)
            );

            ACLMessage msg = blockingReceive(mt);  // This will block until the message arrives

            if (msg != null) {
                try {
                    jade.content.onto.basic.Action act = (jade.content.onto.basic.Action) getContentManager().extractContent(msg);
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
            }
        }
    }

/*    CyclicBehaviour EoR = new CyclicBehaviour() {
        public void action() {
            // TODO: Needs fixing, currently catches all Informs also those of other behaviours
            MessageTemplate mtr = MessageTemplate.and(
                    MessageTemplate.MatchPerformative(ACLMessage.INFORM),
                    MessageTemplate.MatchContent("End of registration phase")  // Match the ontology set in the accountant
            );
            ACLMessage msg = blockingReceive(mtr);
            if (msg !=null) {
                log.info(ANSI_GREEN + this.getAgent().getLocalName() + " received end of registration notification");
//            } else {
//                block(); // Bloque le comportement jusqu'à l'arrivée d'un nouveau message m
                }
        }
    };

    CyclicBehaviour EoM = new CyclicBehaviour() {
        public void action() {
            // TODO: Needs fixing, currently catches all Informs also those of other behaviours
            MessageTemplate mtm = MessageTemplate.and(
                    MessageTemplate.MatchPerformative(ACLMessage.INFORM),
                    MessageTemplate.MatchContent("End of match phase")  // Match the ontology set in the accountant
            );
            ACLMessage msg = blockingReceive(mtm);
            if (msg != null) {
                log.info(ANSI_GREEN + this.getAgent().getLocalName() + " received end of match notification");
            }
        }
    };
*/
}
