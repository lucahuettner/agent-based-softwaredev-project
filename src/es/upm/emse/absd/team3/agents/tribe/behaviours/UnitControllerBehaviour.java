package es.upm.emse.absd.team3.agents.tribe.behaviours;

import static es.upm.emse.absd.Utils.*;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.actions.Move;
import es.upm.emse.absd.ontology.concepts.Direction;

import jade.content.lang.Codec;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.ACLMessage;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.basic.Action;
import jade.content.onto.Ontology;
import jade.lang.acl.MessageTemplate;

import java.util.Random;
import lombok.extern.java.Log;

@Log
public class UnitControllerBehaviour extends CyclicBehaviour {

    private final AID unitManager;
    private final Codec codec = new SLCodec();
    private final Ontology ontology = OntologyWOA.getInstance();
    private final Random random = new Random();
    private Direction currentLocation;

    private boolean isBusy = false;

    public UnitControllerBehaviour(Agent agent) {
        super(agent);

        AID[] unitManagers;
        do { // wait for unit manager
            unitManagers = searchDF(agent, UNIT_MANAGER);
        } while (unitManagers == null || unitManagers.length < 1);
        unitManager = unitManagers[0];

        agent.getContentManager().registerLanguage(codec);
        agent.getContentManager().registerOntology(ontology);
    }

    public void action() {
        if (!isBusy) {
            try {
                // Decide on a direction
                Direction direction = new Direction();
                direction.setDir(random.nextInt(6) + 1); // [1,6]

                // Create Move action
                Move move = new Move();
                move.setDest(direction);

                Action act = new Action();
                act.setActor(unitManager);
                act.setAction(move);

                ACLMessage msg = newMsg(myAgent, ACLMessage.REQUEST);
                msg.addReceiver(unitManager);
                msg.setLanguage(codec.getName());
                msg.setOntology(ontology.getName());

                myAgent.getContentManager().fillContent(msg, act);
                myAgent.send(msg);

                isBusy = true;

                log.info(myAgent.getLocalName() + " requested move in direction " + direction.getDir());

            } catch (Exception e) {
                log.severe("Failed to send move request: " + e.getMessage());
            }
        } else {
            // Wait for a response from UnitManager
            MessageTemplate template = MessageTemplate.and(
                    MessageTemplate.MatchOntology(ontology.getName()),
                    MessageTemplate.MatchInReplyTo(null) // optionally track replies with CID
            );

            ACLMessage reply = myAgent.receive(template);
            if (reply != null) {
                switch (reply.getPerformative()) {
                    case ACLMessage.AGREE:
                        log.info(myAgent.getLocalName() + " received AGREE to move.");
                        break;
                    case ACLMessage.REFUSE:
                        log.warning(myAgent.getLocalName() + " move refused.");
                        isBusy = false;
                        break;
                    case ACLMessage.INFORM:
                        log.info(myAgent.getLocalName() + " received INFORM about completed move.");
                        isBusy = false;
                        break;
                    default:
                        log.warning("Unexpected response: " + reply);
                }

            } else {
                block(); // No message yet — don't busy-wait
            }
        }
    }

}
