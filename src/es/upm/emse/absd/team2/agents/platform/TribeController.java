package es.upm.emse.absd.team2.agents.platform;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.actions.InformInitialResources;
import es.upm.emse.absd.ontology.actions.Register;
import es.upm.emse.absd.ontology.concepts.Gold;
import es.upm.emse.absd.ontology.concepts.Stone;
import es.upm.emse.absd.ontology.concepts.StorageCapacity;
import es.upm.emse.absd.ontology.concepts.Wood;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.OntologyException;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.OneShotBehaviour;
import lombok.extern.java.Log;
import jade.lang.acl.ACLMessage;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.MessageTemplate;

import static es.upm.emse.absd.Utils.ANSI_GREEN;

//I don't understand why the Agent is marked as red?

@Log
public class TribeController extends Agent {

    @Override
    protected void setup() {
        log.info(getLocalName() + " started.");

        SLCodec codec = new SLCodec();
        getContentManager().registerLanguage(codec);
        getContentManager().registerOntology(OntologyWOA.getInstance());

        //send Registration Request to RegistrationManager
        Register registerAction = new Register(Utils.TRIBE_2);


        ACLMessage request = new ACLMessage(ACLMessage.REQUEST);
        request.addReceiver(new AID("RegistrationManager", AID.ISLOCALNAME));
        request.setOntology(OntologyWOA.getInstance().getName());

        //quickfix
        getContentManager().registerLanguage(new SLCodec());
        request.setLanguage(new SLCodec().getName());

        request.addReplyTo(getAID());

        try {
            getContentManager().fillContent(request, registerAction);
            send(request);
            log.info("Tribe Controller sent request to RegistrationManager");
        } catch (OntologyException e) {
            throw new RuntimeException(e);
        } catch (Codec.CodecException e) {
            throw new RuntimeException(e);
        }

        // Add behaviour to receive initial resources
        addBehaviour(new ReceiveResourcesBehaviour());
        //Add behaviour to receive notification about end of registration/match
        addBehaviour(EoR);
        addBehaviour(EoM);

        addBehaviour(new ReceiveRegistrationResponse(request.getConversationId()));
        //Tribe Registration Process finished
    }

    private class ReceiveResourcesBehaviour extends CyclicBehaviour {
        @Override
        public void action() {
            // Listen for messages with the INFORM performative
            MessageTemplate mt = MessageTemplate.and(
                    MessageTemplate.MatchPerformative(ACLMessage.INFORM),
                    MessageTemplate.MatchOntology(OntologyWOA.ONTOLOGY_NAME)// Match the ontology set in the accountant
            );
            ACLMessage msg = blockingReceive(mt);

            if (msg != null) {
                try {
                    // Extract the content using the ContentManager
                    jade.content.onto.basic.Action act = (jade.content.onto.basic.Action) getContentManager().extractContent(msg);
                    InformInitialResources informAction = (InformInitialResources) act.getAction();


                    // Extract data from the InformInitialResources action
                    Wood wood = informAction.getWood();
                    Gold gold = informAction.getGold();
                    Stone stone = informAction.getStone();
                    StorageCapacity storage = informAction.getStorageCapacity();

                    // Access the resource amounts from the concepts
                    float goldAmount = gold.getAmountG();
                    float woodAmount = wood.getAmountW();
                    float stoneAmount = stone.getAmountS();
                    float storageSize = storage.getSize();

                    // Log the received resources
                    log.info("Received initial resources: Gold=" + goldAmount + ", Wood=" + woodAmount +
                            ", Stone=" + stoneAmount + ", Storage=" + storageSize);

                } catch (OntologyException | Codec.CodecException e) {
                    log.severe("Failed to extract content from message: " + e.getMessage());
                }

            }
        }
    }


    private class ReceiveRegistrationResponse extends CyclicBehaviour {

        private String requestId;
        public ReceiveRegistrationResponse(String requestId) {
            this.requestId = requestId;
        }

        @Override
        public void action() {

            ACLMessage response = blockingReceive();
            // Process response
            if (response.getPerformative() == ACLMessage.AGREE || response.getPerformative() == ACLMessage.REFUSE) {
                log.info("SUCCESS: " + response.getContent());
            }
            else if (response.getPerformative() == ACLMessage.NOT_UNDERSTOOD) {
                log.severe("TRIBE RECEIVED MSG FROM CONTROLLER: " + response.getContent());
            }
            else {
                log.warning(response.getContent());
            }

        }
    }

    CyclicBehaviour EoR = new CyclicBehaviour() {
        public void action() {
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
}
