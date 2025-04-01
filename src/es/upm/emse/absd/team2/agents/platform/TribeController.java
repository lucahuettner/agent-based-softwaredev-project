package es.upm.emse.absd.team2.agents.platform;

import jade.core.Agent;
import lombok.extern.java.Log;
import jade.lang.acl.ACLMessage;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.MessageTemplate;

//I don't understand why the Agent is marked as red?

@Log
public class TribeController extends Agent {

    @Override
    protected void setup() {
        log.info(getLocalName() + " started.");

        // Add behaviour to receive initial resources
        addBehaviour(new ReceiveResourcesBehaviour());
        //Add behaviour to receive notification about end of registration/match
        addBehaviour(EoR);
        addBehaviour(EoM);
    }

    private class ReceiveResourcesBehaviour extends CyclicBehaviour {
        @Override
        public void action() {
            // Listen for messages with the INFORM performative
            MessageTemplate mt = MessageTemplate.and(
                    MessageTemplate.MatchPerformative(ACLMessage.INFORM),
                    MessageTemplate.MatchOntology("InformInitialResources")  // Match the ontology set in the accountant
            );
            ACLMessage msg = receive(mt);

            if (msg != null) {
                // Extract data from the message
                String[] content = msg.getContent().split(";");
                float gold = Float.parseFloat(content[1]);
                float wood = Float.parseFloat(content[2]);
                float stone = Float.parseFloat(content[3]);
                float storage = Float.parseFloat(content[4]);

                log.info("Received initial resources: Gold=" + gold + ", Wood=" + wood + ", Stone=" + stone + ", Storage=" + storage);
            }
            else {
                block(); // Wait until a message is received
            }

        }
    }

    CyclicBehaviour EoR = new CyclicBehaviour() {
        public void action() {
            ACLMessage msg = blockingReceive();
            if (msg.getContent().equals("End of registration phase")) {
                log.info(this.getAgent().getLocalName() + " received end of registration notification");
            } else {
                block(); // Bloque le comportement jusqu'à l'arrivée d'un nouveau message
            }
        }
    };

    CyclicBehaviour EoM = new CyclicBehaviour() {
        public void action() {
            ACLMessage msg = blockingReceive();
            if (msg.getContent().equals("End of match phase")) {
                log.info(this.getAgent().getLocalName() + " received end of match notification");
            } else {
                block(); // Bloque le comportement jusqu'à l'arrivée d'un nouveau message
            }
        }
    };
}
