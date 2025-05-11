package es.upm.emse.absd.team2.agents.platform.behaviours.unitmanager;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.actions.CollectResource;
import es.upm.emse.absd.ontology.actions.Move;
import es.upm.emse.absd.ontology.concepts.Coordinate;
import es.upm.emse.absd.team2.agents.platform.UnitManager;
import es.upm.emse.absd.team2.ontology.actions.ResourceRequest;
import jade.content.ContentElement;
import jade.content.lang.Codec;
import jade.content.onto.Ontology;
import jade.content.onto.basic.Action;
import jade.core.AID;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.proto.AchieveREResponder;
import lombok.extern.java.Log;

@Log
public class HandleResourceRequestFromController extends AchieveREResponder {

    private final UnitManager unitManager;
    private final String LOG_PREFIX;
    private final Codec codec;
    private final Ontology ontology;
    private final Ontology ontology2;

    public HandleResourceRequestFromController(UnitManager unitManager, MessageTemplate mt,
                                               String logPrefix,
                                               Codec codec,
                                               Ontology ontology,
                                               Ontology ontology2) {
        super(unitManager, mt);
        LOG_PREFIX = logPrefix;
        this.unitManager = unitManager;
        this.codec = codec;
        this.ontology = ontology;
        this.ontology2 = ontology2;
    }

    @Override
    protected ACLMessage handleRequest(ACLMessage request) {
        ACLMessage responseToUnitController = new ACLMessage();
        try {
            responseToUnitController.addReceiver(request.getSender());

            if (unitManager.isUnitBlocked(request.getSender())) {
                //TODO add unit name to log
                log.info(LOG_PREFIX + "Unit cannot exploit resource because it is blocked");
                return createReply(responseToUnitController, ACLMessage.REFUSE);
            }
            else {
                unitManager.blockUnit(request.getSender());

                // Exploit resource
                Action action = (Action) unitManager.getContentManager().extractContent(request);

                if (action.getAction() instanceof CollectResource) {
                    CollectResource allocation = (CollectResource) action.getAction();

                    ResourceRequest resourceRequest = new ResourceRequest();

                    //TODO fetch current position of unit
                    Coordinate coord = new Coordinate();
                    coord.setXValue(1);
                    coord.setYValue(1);
                    resourceRequest.setPosition(coord);
                    resourceRequest.setUnit(request.getSender());


                    exploitFromResourceManager(resourceRequest);
                }
                return createReply(responseToUnitController, ACLMessage.AGREE);
            }

        } catch (Exception e) {
            e.printStackTrace();
            return createReply(request, ACLMessage.NOT_UNDERSTOOD);
        }
    }

    private void exploitFromResourceManager(ResourceRequest resourceRequest) {
        AID[] resourceManagers = Utils.searchDF(unitManager, Utils.RESOURCE_MANAGER);
        if (resourceManagers != null && resourceManagers.length > 0) {
            AID resourceManager = resourceManagers[0];

            ACLMessage msg = new ACLMessage(ACLMessage.INFORM);

            msg.addReceiver(resourceManager);
            msg.setLanguage(codec.getName());
            msg.setOntology(ontology2.getName());
            msg.setConversationId("forward-resource-request-to-rm");

            try {
                unitManager.getContentManager().fillContent(msg, new Action(resourceManager, resourceRequest));
                unitManager.send(msg);
                log.info(LOG_PREFIX + "Request Resource Collection");

                //wait for reply of resource manager
                unitManager.addBehaviour(new HandleResourceManagerReply());
            } catch (Exception e) {
                log.severe(LOG_PREFIX + "Failed to collection request message to UnitManager" + ": " + e.getMessage());
            }
        }
    }


    private ACLMessage createReply (ACLMessage request, int performative) {
        ACLMessage reply = request.createReply();
        reply.setPerformative(performative);
        return reply;
    }

    @Override
    protected ACLMessage prepareResultNotification(ACLMessage request, ACLMessage response) {
        //TODO
        return null;
    }

    private class HandleResourceManagerReply extends CyclicBehaviour {
        @Override
        public void action() {
            //TODO handle reply of resource Manager

            //TODO send resources back to unit controller
        }
    }
}
